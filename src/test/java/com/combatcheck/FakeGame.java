/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.specialcounter.SpecialCounterUpdate;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * The game for the tests of a fight, a tick at a time: what RuneLite's client answers, and the events it posts in the order
 * it posts them, on RuneLite's own event bus. The plugin on it is the real one, started as RuneLite starts it, with
 * RuneLite's own settings, items and party; only the client is made up. Every level is 99. Items have the bonuses the OSRS
 * Wiki gives them (fight_items.tsv).
 */
final class FakeGame
{
	private static final Map<String, Integer> IDS = new HashMap<>();
	private static final Map<Integer, String> NAMES = new HashMap<>();
	private static final Map<Integer, ItemStats> STATS = new HashMap<>();
	static final StyleData DATA;
	static final int WORLD = 302;

	static
	{
		try
		{
			DATA = new StyleData();
			for (String line : StyleData.resource("fight_items.tsv").split("\n"))
			{
				String[] c = line.split("\t");
				if (line.startsWith("#") || c.length < 18)
				{
					continue;
				}
				int[] n = new int[18];
				for (int i = 0; i < 18; i++)
				{
					n[i] = i == 1 || i == 12 ? 0 : Integer.parseInt(c[i]);
				}
				IDS.putIfAbsent(c[1].toLowerCase(Locale.ROOT), n[0]);
				NAMES.put(n[0], c[1]);
				STATS.put(n[0], new ItemStats(true, 1, 0, ItemEquipmentStats.builder().slot(n[2]).isTwoHanded(n[3] == 1).aspeed(n[4])
					.astab(n[5]).aslash(n[6]).acrush(n[7]).amagic(n[8]).arange(n[9]).str(n[10]).rstr(n[11])
					.mdmg(Float.parseFloat(c[12])).dstab(n[13]).dslash(n[14]).dcrush(n[15]).dmagic(n[16]).drange(n[17]).build()));
			}
		}
		catch (Exception e)
		{
			throw new AssertionError(e);
		}
	}

	static final String[] MELEE = {"Torva full helm", "Torva platebody", "Torva platelegs", "Amulet of rancour", "Ferocious gloves",
		"Primordial boots", "Infernal cape", "Ultor ring"};
	static final String[] RANGED = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)", "Necklace of anguish",
		"Zaryte vambraces", "Pegasian boots", "Ava's assembler", "Venator ring"};
	static final String[] MAGIC = {"Ancestral hat", "Ancestral robe top", "Ancestral robe bottom", "Occult necklace",
		"Tormented bracelet", "Eternal boots", "Imbued zamorak cape", "Magus ring"};

	// what a proxy answers

	private interface Answer
	{
		Object to(String method, Object[] args);
	}

	/** Left to the default of the method's type. */
	private static final Object NONE = new Object();

	private static <T> T fake(Class<T> type, Answer answers)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
		{
			String name = method.getName();
			if (name.equals("equals"))
			{
				return proxy == args[0];
			}
			if (name.equals("hashCode"))
			{
				return System.identityHashCode(proxy);
			}
			if (name.equals("toString"))
			{
				return type.getSimpleName();
			}
			Object a = answers.to(name, args);
			Class<?> back = method.getReturnType();
			return a != NONE ? a : back == int.class ? (Object) 0 : back == boolean.class ? (Object) false
				: back == long.class ? (Object) 0L : back == short.class ? (Object) (short) 0 : null;
		}));
	}

	static Field field(Class<?> type, String name) throws ReflectiveOperationException
	{
		Field f = type.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	/** An object of RuneLite's with nothing in it but what is set after. */
	static <T> T empty(Class<T> type) throws ReflectiveOperationException
	{
		Class<?> unsafe = Class.forName("sun.misc.Unsafe");
		return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field(unsafe, "theUnsafe").get(null), type));
	}

	/** RuneLite's own object, built by its own constructor with what is known here and null for the rest. */
	private static <T> T build(Class<T> type, Object... parts) throws ReflectiveOperationException
	{
		Constructor<?> c = Arrays.stream(type.getDeclaredConstructors())
			.max((a, b) -> a.getParameterCount() - b.getParameterCount()).get();
		c.setAccessible(true);
		Object[] args = new Object[c.getParameterCount()];
		for (int i = 0; i < args.length; i++)
		{
			for (Object part : parts)
			{
				args[i] = c.getParameterTypes()[i].isInstance(part) || part instanceof Long && c.getParameterTypes()[i] == long.class
					? part : args[i];
			}
		}
		return type.cast(c.newInstance(args));
	}

	private static final class Around<T> implements IndexedObjectSet<T>
	{
		private final Collection<T> all;
		private final java.util.function.IntFunction<T> byIndex;

		private Around(Collection<T> all, java.util.function.IntFunction<T> byIndex)
		{
			this.all = all;
			this.byIndex = byIndex;
		}

		@Override
		public T byIndex(int index)
		{
			return byIndex.apply(index);
		}

		@Override
		public Iterator<T> iterator()
		{
			return new ArrayList<>(all).iterator();
		}
	}

	/** A monster in the scene, or out of it. */
	final class Mob
	{
		int id;
		String name;
		int index;
		int combatLevel = 500;
		int size = 1;
		int x = FakeGame.this.x + 1;
		int y = FakeGame.this.y;
		/** The bar over it, -1 while it shows none. */
		int ratio = -1;
		int scale = -1;
		boolean dead;
		boolean follower;
		String[] actions = {null, "Attack", null, null, null};
		int animation = -1;
		int height = 200;
		int[] overheadArchives;
		short[] overheadSprites;
		Actor facing;
		final NPC npc = fake(NPC.class, this::answer);

		private Object answer(String m, Object[] a)
		{
			switch (m)
			{
				case "getId":
					return id;
				case "getIndex":
					return index;
				case "getName":
					return name;
				case "getCombatLevel":
					return combatLevel;
				case "getHealthRatio":
					return ratio;
				case "getHealthScale":
					return scale;
				case "isDead":
					return dead;
				case "getAnimation":
					return animation;
				case "getLogicalHeight":
					return height;
				case "getInteracting":
					return facing;
				case "getOverheadArchiveIds":
					return overheadArchives;
				case "getOverheadSpriteIds":
					return overheadSprites;
				case "getWorldView":
					return view;
				case "getWorldLocation":
					return new WorldPoint(x, y, 0);
				case "getWorldArea":
					return new WorldArea(x, y, size, size, 0);
				case "getLocalLocation":
					return new LocalPoint((x - baseX) * 128 + 64 * size, (y - baseY) * 128 + 64 * size, WorldView.TOPLEVEL);
				case "getComposition":
				case "getTransformedComposition":
					return composition(id, name);
				default:
					return NONE;
			}
		}

		private NPCComposition composition(int id, String name)
		{
			return fake(NPCComposition.class, (m, a) -> m.equals("getId") ? id : m.equals("getName") ? name
				: m.equals("isFollower") ? follower : m.equals("getActions") ? actions : m.equals("getSize") ? size
				: m.equals("getCombatLevel") ? combatLevel : NONE);
		}

		Mob at(int x, int y)
		{
			this.x = x;
			this.y = y;
			return this;
		}

		/** The bar over it at this share of its health, as the game draws it (of 30). */
		Mob health(double share)
		{
			scale = 30;
			ratio = share <= 0 ? 0 : 1 + (int) ((scale - 1) * share);
			return this;
		}

		/** A prayer over its head, by its place in RuneLite's HeadIcon. */
		Mob prays(net.runelite.api.HeadIcon icon)
		{
			overheadArchives = icon == null ? null : new int[]{net.runelite.api.gameval.SpriteID.HEADICONS_PRAYER};
			overheadSprites = icon == null ? null : new short[]{(short) icon.ordinal()};
			return this;
		}

		/** "Def 88 | BGS x1 | Maul x2": the Defence drawn above it; null for none. */
		String defence()
		{
			for (CombatCheckPlugin.Above a : plugin.above())
			{
				if (a.npc == npc)
				{
					StringBuilder out = new StringBuilder(a.line.head == null ? "" : a.line.head);
					for (DefenceLine.Row row : a.line.rows)
					{
						out.append(out.length() == 0 ? "" : " | ").append(row.text);
					}
					return out.toString();
				}
			}
			return null;
		}
	}

	/** Another player. */
	final class Someone
	{
		final int id;
		int x = 3204;
		int y = 3204;
		int weapon;
		int animation = -1;
		Actor facing;
		final Player player;

		private Someone(int id)
		{
			this.id = id;
			player = fake(Player.class, (m, a) -> m.equals("getInteracting") ? facing : m.equals("getId") ? id
				: m.equals("getAnimation") ? animation : m.equals("getWorldLocation") ? new WorldPoint(x, y, 0)
				: m.equals("getName") ? "Player " + id
				: m.equals("getPlayerComposition") ? fake(PlayerComposition.class, (n, b) ->
					n.equals("getEquipmentId") && b[0] == KitType.WEAPON ? weapon : NONE) : NONE);
		}
	}

	final EventBus bus = new EventBus(e ->
	{
		throw new AssertionError(e);
	});
	final Map<Integer, Integer> varbits = new HashMap<>();
	final Map<Integer, Integer> varps = new HashMap<>();
	final Set<Prayer> prayers = EnumSet.noneOf(Prayer.class);
	final Map<Skill, Integer> boosts = new EnumMap<>(Skill.class);
	/** The levels that are not 99, before a boost. */
	final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	final int[] worn = new int[14];
	/** The items in the inventory. */
	int[] inventory = {};
	Set<WorldType> worldTypes = EnumSet.of(WorldType.MEMBERS);
	final Map<Integer, String> ownNames = new HashMap<>();
	final Map<Integer, ItemStats> stats = new HashMap<>(STATS);
	final List<Mob> mobs = new ArrayList<>();
	final List<Someone> players = new ArrayList<>();
	/** The combat level the game gives each NPC id, 500 when a test does not say. */
	final Map<Integer, Integer> combatLevels = new HashMap<>();
	GameState state = GameState.LOGGED_IN;
	Actor target;
	int x = 3204;
	int y = 3205;
	int baseX = 3200;
	int baseY = 3200;
	int tick = 1000;
	int cycle = 30000;
	int hitpoints = 99;
	private int hitpointsXp = 13_034_431;
	private int nextIndex = 1;

	int myAnimation = -1;
	/** The player is in an instance, as in the fight with Yama. */
	boolean instance;

	final Player me = fake(Player.class, (m, a) -> m.equals("getInteracting") ? target : m.equals("getId") ? 1
		: m.equals("getWorldLocation") ? new WorldPoint(x, y, 0) : m.equals("getLocalLocation") ? here()
		: m.equals("getAnimation") ? myAnimation : m.equals("getName") ? "Me" : NONE);
	final WorldView view = fake(WorldView.class, this::view);
	final Client client = fake(Client.class, this::client);
	final ClientThread clientThread = new ClientThread();
	final ConfigManager config;
	final ItemManager items;
	final PluginManager plugins;
	final PartyService party;
	private final Map<Class<?>, Object> injected = new HashMap<>();
	final CombatCheckPlugin plugin = new CombatCheckPlugin();
	/** What a test does before and at the end of every tick, the ones inside {@link #special} too. */
	Runnable beforeTick;
	Runnable afterTick;

	/** The game with the plugin on, and nothing else. */
	FakeGame()
	{
		this(true);
	}

	FakeGame(boolean started)
	{
		try
		{
			field(ClientThread.class, "client").set(clientThread, client);
			ScheduledExecutorService never = fake(ScheduledExecutorService.class, (m, a) -> NONE);
			config = build(ConfigManager.class, "test", never, bus, client, new com.google.gson.Gson());
			Class<?> data = Class.forName("net.runelite.client.config.ConfigData");
			Constructor<?> file = data.getDeclaredConstructor(File.class);
			file.setAccessible(true);
			field(ConfigManager.class, "configProfile").set(config, file.newInstance(new File("build/no-such-profile")));
			field(ConfigManager.class, "rsProfileConfigProfile").set(config, file.newInstance(new File("build/no-such-account")));
			field(ConfigManager.class, "rsProfileKey").set(config, "rsprofile.test");
			items = empty(ItemManager.class);
			field(ItemManager.class, "client").set(items, client);
			field(ItemManager.class, "itemStats").set(items, stats);
			plugins = empty(PluginManager.class);
			field(PluginManager.class, "plugins").set(plugins, new CopyOnWriteArrayList<Plugin>());
			field(PluginManager.class, "activePlugins").set(plugins, new ArrayList<Plugin>());
			party = empty(PartyService.class);
			field(PartyService.class, "members").set(party, new ArrayList<PartyMember>());
			for (Object part : new Object[]{client, clientThread, config, items, plugins, party, bus, new SkillIconManager()})
			{
				injected.put(part instanceof Client ? Client.class : part.getClass(), part);
			}
			OverlayManager overlays = build(OverlayManager.class, config, client);
			injected.put(OverlayManager.class, overlays);
			ownAccount();
			if (started)
			{
				start(plugin, CombatCheckConfig.class);
			}
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	/** Injects a plugin's fields, writes its default settings and turns it on, as RuneLite does. */
	void start(Plugin plugin, Class<? extends Config> settings)
	{
		try
		{
			inject(plugin, settings);
			// the table of the build, asked of nobody
			set("updateData", false);
			Method up = plugin.getClass().getDeclaredMethod("startUp");
			up.setAccessible(true);
			up.invoke(plugin);
			later();
			bus.register(plugin);
			turnOn(plugin);
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	void inject(Plugin plugin, Class<? extends Config> settings) throws ReflectiveOperationException
	{
		Config made = config.getConfig(settings);
		config.setDefaultConfiguration(made, false);
		for (Field f : plugin.getClass().getDeclaredFields())
		{
			if (f.isAnnotationPresent(Inject.class))
			{
				f.setAccessible(true);
				f.set(plugin, f.getType() == settings ? made : given(f.getType(), plugin, made, settings));
			}
		}
	}

	/** What RuneLite would hand a plugin for this type: its own part, or one it makes by the constructor marked for it. */
	private Object given(Class<?> type, Plugin plugin, Config made, Class<?> settings) throws ReflectiveOperationException
	{
		for (Constructor<?> c : injected.containsKey(type) ? new Constructor<?>[0] : type.getDeclaredConstructors())
		{
			if (c.isAnnotationPresent(Inject.class))
			{
				Object[] with = new Object[c.getParameterCount()];
				for (int i = 0; i < with.length; i++)
				{
					Class<?> t = c.getParameterTypes()[i];
					with[i] = t == plugin.getClass() ? plugin : t == settings ? made : injected.get(t);
				}
				c.setAccessible(true);
				return c.newInstance(with);
			}
		}
		return injected.get(type);
	}

	/** In RuneLite's list of plugins, and on. */
	@SuppressWarnings("unchecked")
	void turnOn(Plugin plugin)
	{
		try
		{
			((List<Plugin>) field(PluginManager.class, "plugins").get(plugins)).add(plugin);
			((List<Plugin>) field(PluginManager.class, "activePlugins").get(plugins)).add(plugin);
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	/** Changes a setting of this plugin, as the panel does. */
	FakeGame set(String key, Object value)
	{
		config.setConfiguration("combatcheck", key, value);
		return this;
	}

	// the client

	private LocalPoint here()
	{
		return new LocalPoint((x - baseX) * 128 + 64, (y - baseY) * 128 + 64, WorldView.TOPLEVEL);
	}

	private Object view(String m, Object[] a)
	{
		switch (m)
		{
			case "npcs":
				List<NPC> all = new ArrayList<>();
				mobs.forEach(mob -> all.add(mob.npc));
				return new Around<>(all, i -> mobs.stream().filter(mob -> mob.index == i).map(mob -> mob.npc).findFirst().orElse(null));
			case "players":
				List<Player> here = new ArrayList<>(Collections.singleton(me));
				players.forEach(p -> here.add(p.player));
				return new Around<>(here, i -> null);
			case "worldEntities":
				return new Around<>(Collections.emptyList(), i -> null);
			case "getBaseX":
				return baseX;
			case "getBaseY":
				return baseY;
			case "getSizeX":
			case "getSizeY":
				return 104;
			case "getId":
				return WorldView.TOPLEVEL;
			case "isTopLevel":
				return true;
			case "isInstance":
				return instance;
			case "getInstanceTemplateChunks":
				return template();
			case "contains":
				return true;
			case "getTileHeights":
				return HEIGHTS;
			case "getTileSettings":
				return SETTINGS;
			case "getScene":
				return fake(net.runelite.api.Scene.class, (n, b) -> n.equals("getExtendedTileSettings") ? WIDE_SETTINGS : NONE);
			default:
				return NONE;
		}
	}

	/** The map an instance is made of: here the place itself. */
	private int[][][] template()
	{
		int[][][] chunks = new int[4][13][13];
		for (int plane = 0; plane < 4; plane++)
		{
			for (int i = 0; i < 13; i++)
			{
				for (int j = 0; j < 13; j++)
				{
					chunks[plane][i][j] = plane << 24 | baseX / 8 + i << 14 | baseY / 8 + j << 3;
				}
			}
		}
		return chunks;
	}

	private static final int[][][] HEIGHTS = new int[4][105][105];
	private static final byte[][][] SETTINGS = new byte[4][105][105];
	private static final byte[][][] WIDE_SETTINGS = new byte[4][184][184];

	private Object client(String method, Object[] a)
	{
		switch (method)
		{
			case "getGameState":
				return state;
			case "getLocalPlayer":
				return me;
			case "isClientThread":
				return true;
			case "getWorld":
				return WORLD;
			case "getWorldType":
				return worldTypes;
			case "getTickCount":
				return tick;
			case "getGameCycle":
				return cycle;
			case "getVarbitValue":
				return varbits.getOrDefault(a[0], 0);
			case "getVarpValue":
				return varps.getOrDefault((Integer) a[0], 0);
			case "getBoostedSkillLevel":
				return a[0] == Skill.HITPOINTS ? hitpoints : levels.getOrDefault(a[0], 99) + boosts.getOrDefault(a[0], 0);
			case "getRealSkillLevel":
				return levels.getOrDefault(a[0], 99);
			case "getSkillExperience":
				return a[0] == Skill.HITPOINTS ? hitpointsXp : 13_034_431;
			case "isPrayerActive":
				return prayers.contains(a[0]);
			case "getItemContainer":
				return a[0].equals(InventoryID.WORN) ? container(worn) : a[0].equals(InventoryID.INV) ? container(inventory) : null;
			case "getItemDefinition":
				return item((Integer) a[0]);
			case "getTopLevelWorldView":
			case "getWorldView":
				return view;
			case "getEnum":
				return fake(EnumComposition.class, (m, b) -> m.equals("getIntValue") ? -1 : NONE);
			case "getNpcDefinition":
				return fake(NPCComposition.class, (m, b) -> m.equals("getCombatLevel") ? combatLevels.getOrDefault(a[0], 500)
					: m.equals("getId") ? a[0] : NONE);
			case "getDBRowsByValue":
				return Collections.singletonList(1);
			case "getDBTableField":
				return new Object[]{null};
			default:
				return NONE;
		}
	}

	private static ItemContainer container(int[] ids)
	{
		Item[] held = Arrays.stream(ids).mapToObj(i -> new Item(i == 0 ? -1 : i, 1)).toArray(Item[]::new);
		return fake(ItemContainer.class, (m, a) -> m.equals("getItems") ? held
			: m.equals("getItem") ? held[(Integer) a[0]].getId() < 0 ? null : held[(Integer) a[0]] : NONE);
	}

	private ItemComposition item(int id)
	{
		return fake(ItemComposition.class, (m, a) -> m.equals("getName") ? name(id) : m.equals("getId") ? id
			: m.equals("getNote") || m.equals("getLinkedNoteId") || m.equals("getPlaceholderTemplateId") ? -1
			: m.equals("getIntValue") ? a[0].equals(ParamID.QUIVER_AMMO_AVAILABLE) && name(id).contains("Dizana") ? 1 : 0 : NONE);
	}

	private String name(int id)
	{
		return ownNames.getOrDefault(id, NAMES.getOrDefault(id, "null"));
	}

	/** The names of these items (ids with a comma between two). */
	static String name(String ids)
	{
		StringBuilder names = new StringBuilder();
		for (String id : ids.split(","))
		{
			names.append(NAMES.get(Integer.parseInt(id))).append(';');
		}
		return names.toString();
	}

	static int id(String item)
	{
		Integer id = IDS.get(item.toLowerCase(Locale.ROOT));
		if (id == null)
		{
			throw new AssertionError("not in fight_items.tsv: " + item);
		}
		return id;
	}

	// what the player does

	/** Puts these on, each in its slot; a two-handed weapon takes the shield off. */
	FakeGame wear(String... names)
	{
		for (String name : names)
		{
			wear(id(name));
		}
		return this;
	}

	FakeGame wear(int id)
	{
		ItemEquipmentStats e = stats.get(id).getEquipment();
		worn[e.getSlot()] = id;
		if (e.getSlot() == 3 && e.isTwoHanded())
		{
			worn[5] = 0;
		}
		return this;
	}

	FakeGame bare()
	{
		Arrays.fill(worn, 0);
		return this;
	}

	/** Dressed for melee as the wiki's calculator was asked: the first set, a defender, a super combat potion and Piety. */
	FakeGame melee(String... also)
	{
		return bare().wear(MELEE).wear("Avernic defender").wear(also).boost(19, 0, 0).pray(Prayer.PIETY).style(0);
	}

	/** The same for ranged, on Rapid: a ranging potion and Rigour. */
	FakeGame ranged(String... also)
	{
		return bare().wear(RANGED).wear(also).boost(0, 13, 0).pray(Prayer.RIGOUR).stance("Rapid");
	}

	/** The same for magic: 13 levels more and Augury. */
	FakeGame magic(String... also)
	{
		return bare().wear(MAGIC).wear(also).boost(0, 0, 13).pray(Prayer.AUGURY).style(0);
	}

	private FakeGame boost(int melee, int ranged, int magic)
	{
		boosts.put(Skill.ATTACK, melee);
		boosts.put(Skill.STRENGTH, melee);
		boosts.put(Skill.RANGED, ranged);
		boosts.put(Skill.MAGIC, magic);
		return this;
	}

	/** The style of the weapon in hand by its place in the Combat Options. */
	FakeGame style(int place)
	{
		varps.put(VarPlayerID.COM_MODE, place);
		return this;
	}

	/** The style of the weapon in hand by its stance: "Rapid", "Longrange". */
	FakeGame stance(String stance)
	{
		List<StyleData.Style> styles = DATA.styles(worn[3]);
		for (int i = 0; i < styles.size(); i++)
		{
			if (stance.equals(styles.get(i).stance))
			{
				return style(i);
			}
		}
		throw new AssertionError("no " + stance);
	}

	FakeGame autocast(int spell, boolean defensive)
	{
		varbits.put(VarbitID.AUTOCAST_SPELL, spell);
		varbits.put(VarbitID.AUTOCAST_DEFMODE, defensive ? 1 : 0);
		return style(4);
	}

	FakeGame pray(Prayer... on)
	{
		prayers.clear();
		prayers.addAll(Arrays.asList(on));
		return this;
	}

	FakeGame attack(Mob mob)
	{
		target = mob == null ? null : mob.npc;
		return this;
	}

	/** The player targets, follows or trades with another. */
	FakeGame face(Someone who)
	{
		target = who.player;
		return this;
	}

	/** The monster asked for, after what the player does: {@code figure(g.stance("Rapid").mob(boss))}. */
	Mob mob(Mob mob)
	{
		return mob;
	}

	/** The energy goes down, and the player keeps facing the monster. */
	void special()
	{
		energy(varps.get(VarPlayerID.SA_ENERGY) - 250);
	}

	void energy(int now)
	{
		varps.put(VarPlayerID.SA_ENERGY, now);
		VarbitChanged e = new VarbitChanged();
		e.setVarpId(VarPlayerID.SA_ENERGY);
		e.setVarbitId(-1);
		e.setValue(now);
		bus.post(e);
	}

	/** A special attack with this weapon that deals these hits on the tick it lands; the ticks go by until then. */
	void special(String weapon, Mob on, int... hits)
	{
		special(id(weapon), on, hits);
	}

	void special(int weapon, Mob on, int... hits)
	{
		int before = worn[3];
		if (stats.containsKey(weapon))
		{
			wear(weapon);
		}
		else
		{
			// one that RuneLite has no bonuses of
			worn[3] = weapon;
		}
		attack(on);
		if (CombatCheckPlugin.specialWeapon(worn[3]) == SpecialWeapon.ELDER_MAUL && hits[0] > 0)
		{
			hitpointsXp();
		}
		int energy = varps.get(VarPlayerID.SA_ENERGY);
		energy(Math.max(energy, 250));
		special();
		int distance = new WorldArea(on.x, on.y, on.size, on.size, 0).distanceTo(new WorldPoint(x, y, 0));
		int delay = CombatCheckPlugin.specialWeapon(worn[3]).getHitDelay(distance);
		for (int i = 0; i < delay; i++)
		{
			tick();
		}
		for (int hit : hits)
		{
			hit(on, hit, true);
		}
		tick();
		worn[3] = before == 0 ? worn[3] : before;
	}

	private void hitpointsXp()
	{
		hitpointsXp += 100;
		bus.post(new StatChanged(Skill.HITPOINTS, hitpointsXp, 99, hitpoints));
	}

	// what the game does

	/** A monster of the table comes into the scene. */
	Mob spawn(int id)
	{
		Mob mob = make(id);
		come(mob);
		return mob;
	}

	/** The same, before it is in the scene. */
	Mob make(int id)
	{
		StyleData.Monster row = DATA.monster(id);
		Mob mob = new Mob();
		mob.id = id;
		mob.name = row == null ? "Monster " + id : row.name;
		mob.size = row == null ? 1 : Math.max(1, row.size);
		mob.index = nextIndex++;
		return mob;
	}

	void come(Mob mob)
	{
		mobs.add(mob);
		bus.post(new NpcSpawned(mob.npc));
	}

	/** One that left the scene alive comes back into it: another object of the client's, with the index it had. */
	Mob comesBack(Mob gone)
	{
		Mob mob = make(gone.id);
		mob.index = gone.index;
		come(mob);
		return mob;
	}

	/** Out of the scene, dead or not. */
	void leave(Mob mob)
	{
		mobs.remove(mob);
		bus.post(new NpcDespawned(mob.npc));
	}

	/** It dies, and its body goes. */
	void die(Mob mob)
	{
		mob.dead = true;
		mob.ratio = 0;
		mob.scale = 30;
		tick();
		leave(mob);
	}

	/** Another form of the same monster. */
	void change(Mob mob, int id)
	{
		NPCComposition old = mob.composition(mob.id, mob.name);
		StyleData.Monster row = DATA.monster(id);
		mob.id = id;
		mob.name = row == null ? mob.name : row.name;
		bus.post(new NpcChanged(mob.npc, old));
	}

	void hit(Mob on, int amount, boolean mine)
	{
		hitsplat(on, amount, mine, mine ? amount == 0 ? HitsplatID.BLOCK_ME : HitsplatID.DAMAGE_ME
			: amount == 0 ? HitsplatID.BLOCK_OTHER : HitsplatID.DAMAGE_OTHER);
	}

	/** It burns: the hitsplat of all the burns on it, one every four ticks. */
	void burns(Mob it, int stacks)
	{
		hitsplat(it, stacks, false, HitsplatID.BURN);
	}

	private void hitsplat(Mob on, int amount, boolean mine, int type)
	{
		HitsplatApplied e = new HitsplatApplied();
		e.setActor(on.npc);
		e.setHitsplat(fake(Hitsplat.class, (m, a) -> m.equals("getHitsplatType") ? type : m.equals("getAmount") ? amount
			: m.equals("isMine") ? mine : m.equals("isOthers") ? !mine : NONE));
		bus.post(e);
	}

	void say(Mob mob, String text)
	{
		bus.post(new OverheadTextChanged(mob.npc, text));
	}

	void animate(Mob mob, int animation)
	{
		mob.animation = animation;
		animated(mob.npc);
	}

	void animate(Someone other, int animation)
	{
		other.animation = animation;
		animated(other.player);
	}

	/** The player moves to attack: what they hold does not matter here. */
	void swing()
	{
		myAnimation = 1658;
		animated(me);
		myAnimation = -1;
		animated(me);
	}

	private void animated(Actor actor)
	{
		AnimationChanged e = new AnimationChanged();
		e.setActor(actor);
		bus.post(e);
	}

	void message(ChatMessageType type, String text)
	{
		ChatMessage e = new ChatMessage();
		e.setType(type);
		e.setMessage(text);
		e.setName("");
		bus.post(e);
	}

	/** The boss health display: this monster's, or none. */
	void display(Mob mob, int health, int most)
	{
		varps.put(VarPlayerID.HPBAR_HUD_NPC, mob == null ? 0 : mob.id);
		varbits.put(VarbitID.HPBAR_HUD_HP, health);
		varbits.put(VarbitID.HPBAR_HUD_BASEHP, most);
	}

	/** Every member of the party but the player themself. */
	private final Set<Long> members = new HashSet<>();

	/** The player's party, with these other members. */
	@SuppressWarnings("unchecked")
	void party(long... others)
	{
		try
		{
			List<PartyMember> all = (List<PartyMember>) field(PartyService.class, "members").get(party);
			all.clear();
			members.clear();
			long own = 1;
			field(PartyService.class, "memberId").set(party, own);
			all.add(build(PartyMember.class, own));
			for (long other : others)
			{
				all.add(build(PartyMember.class, other));
				members.add(other);
			}
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	/** A party member's special attack, as RuneLite's Special Attack Counter sends it: the member's player id is their own. */
	void partySpecial(long member, Mob on, SpecialWeapon weapon, int hit)
	{
		SpecialCounterUpdate e = new SpecialCounterUpdate(on.index, weapon, hit, WORLD, (int) member);
		e.setMemberId(member);
		bus.post(e);
	}

	Someone player(int id)
	{
		Someone other = new Someone(id);
		players.add(other);
		return other;
	}

	void gameState(GameState now)
	{
		state = now;
		GameStateChanged e = new GameStateChanged();
		e.setGameState(now);
		bus.post(e);
	}

	/** The player logs out and in again, with nothing on and no monster around: nothing of before is left. */
	void anotherLogin()
	{
		for (Mob mob : new ArrayList<>(mobs))
		{
			leave(mob);
		}
		gameState(GameState.LOGIN_SCREEN);
		tick();
		players.clear();
		x = 3204;
		y = 3205;
		baseX = 3200;
		baseY = 3200;
		prayers.clear();
		boosts.clear();
		varbits.clear();
		varps.clear();
		ownAccount();
		bare();
		attack(null);
		gameState(GameState.LOGGED_IN);
		energy(1000);
		tick();
	}

	// the raids, as the game says them

	private static final int[] TOB_PARTY = {VarbitID.TOB_CLIENT_P0, VarbitID.TOB_CLIENT_P1, VarbitID.TOB_CLIENT_P2,
		VarbitID.TOB_CLIENT_P3, VarbitID.TOB_CLIENT_P4};
	private static final int[] TOA_PARTY = {VarbitID.TOA_CLIENT_P0, VarbitID.TOA_CLIENT_P1, VarbitID.TOA_CLIENT_P2,
		VarbitID.TOA_CLIENT_P3, VarbitID.TOA_CLIENT_P4, VarbitID.TOA_CLIENT_P5, VarbitID.TOA_CLIENT_P6, VarbitID.TOA_CLIENT_P7};
	private static final int[] ARCHIVE_PARTY = {VarbitID.TFA_CLIENT_P0, VarbitID.TFA_CLIENT_P1, VarbitID.TFA_CLIENT_P2,
		VarbitID.TFA_CLIENT_P3, VarbitID.TFA_CLIENT_P4, VarbitID.TFA_CLIENT_P5, VarbitID.TFA_CLIENT_P6, VarbitID.TFA_CLIENT_P7};
	/** Akkha's room. */
	private static final int TOA_REGION = 14676;

	FakeGame cox(int party, boolean challengeMode)
	{
		varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1);
		varbits.put(VarbitID.RAIDS_CLIENT_PARTYSIZE_SCALED, party);
		varbits.put(VarbitID.RAIDS_CHALLENGE_MODE, challengeMode ? 1 : 0);
		return this;
	}

	FakeGame tob(int party)
	{
		return members(TOB_PARTY, party);
	}

	FakeGame archive(int team)
	{
		return members(ARCHIVE_PARTY, team);
	}

	/** In a room of the Tombs of Amascut, every path at this level. */
	FakeGame toa(int party, int raidLevel, int path)
	{
		baseX = (TOA_REGION >> 8) * 64;
		baseY = (TOA_REGION & 255) * 64;
		x = baseX + 4;
		y = baseY + 5;
		varbits.put(VarbitID.TOA_CLIENT_RAID_LEVEL, raidLevel);
		for (int which : new int[]{VarbitID.TOA_CLIENT_CRONDIS_LEVEL, VarbitID.TOA_CLIENT_SCABARAS_LEVEL,
			VarbitID.TOA_CLIENT_HET_LEVEL, VarbitID.TOA_CLIENT_APMEKEN_LEVEL})
		{
			varbits.put(which, path);
		}
		return members(TOA_PARTY, party);
	}

	private FakeGame members(int[] places, int members)
	{
		for (int i = 0; i < places.length; i++)
		{
			varbits.put(places[i], i < members ? 1 : 0);
		}
		return this;
	}

	/** The setup of an account in the tests: a hard Kandarin diary, as the calculator's, and all the energy. */
	private void ownAccount()
	{
		varbits.put(VarbitID.KANDARIN_DIARY_HARD_COMPLETE, 1);
		varps.put(VarPlayerID.SA_ENERGY, 1000);
	}

	/** The end of a game tick in RuneLite's order (its Hooks.tick): the event, the count goes up, what was left for later. */
	void tick()
	{
		if (beforeTick != null)
		{
			beforeTick.run();
		}
		bus.post(new GameTick());
		tick++;
		later();
		cycle += 30;
		frame();
		if (afterTick != null)
		{
			afterTick.run();
		}
	}

	void ticks(int n)
	{
		for (int i = 0; i < n; i++)
		{
			tick();
		}
	}

	/** What waits for the client's thread. */
	void later()
	{
		try
		{
			Method run = ClientThread.class.getDeclaredMethod("invoke");
			run.setAccessible(true);
			run.invoke(clientThread);
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	/** A frame between two ticks. */
	void frame()
	{
		bus.post(new ClientTick());
	}

	/** The hits a second the figures give what is held on a monster, by its best style; NaN for no figure. */
	double figure(Mob mob)
	{
		return second(SetCalc.perTick(loadout(), part("stats", SetCalc.Player.class), target(mob), false));
	}

	/** The same by the style the weapon is on. */
	double styled(Mob mob)
	{
		StyleData.Style style = DATA.styles(worn[3]).get(varps.getOrDefault(VarPlayerID.COM_MODE, 0));
		return second(SetCalc.styleFigure(loadout(), part("stats", SetCalc.Player.class), target(mob), style));
	}

	private static double second(double perTick)
	{
		return perTick < 0 ? Double.NaN : perTick / 0.6;
	}

	/** What is held and worn, as the plugin hands it to the formulas. */
	SetCalc.Loadout loadout()
	{
		SwitchSet.Piece[] on = part("pieces", SwitchSet.Piece[].class, ItemContainer.class, container(worn));
		return part("loadout", SetCalc.Loadout.class, SwitchSet.Piece[].class, on, int.class, worn[3]);
	}

	/** The row the plugin takes a monster for now. */
	StyleData.Monster row(Mob mob)
	{
		return part("tableMonster", StyleData.Monster.class, NPC.class, mob.npc);
	}

	/** The monster attacked, as the plugin hands it to the formulas now. */
	SetCalc.Target target(Mob mob)
	{
		StyleData.Monster row = row(mob);
		if (row == null)
		{
			throw new AssertionError("no row: " + mob.id);
		}
		return part("target", SetCalc.Target.class, StyleData.Monster.class, row);
	}

	/** What a private method of the plugin answers; {@code with}: the type of each argument and the argument. */
	<T> T part(String method, Class<T> type, Object... with)
	{
		try
		{
			Class<?>[] types = new Class<?>[with.length / 2];
			Object[] args = new Object[types.length];
			for (int i = 0; i < types.length; i++)
			{
				types[i] = (Class<?>) with[2 * i];
				args[i] = with[2 * i + 1];
			}
			Method m = CombatCheckPlugin.class.getDeclaredMethod(method, types);
			m.setAccessible(true);
			return type.cast(m.invoke(plugin, args));
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}
}
