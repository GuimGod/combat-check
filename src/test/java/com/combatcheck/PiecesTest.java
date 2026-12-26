/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/**
 * The pieces of a gear switch as the plugin lists them, from the game (faked here) to what the notice shows: what is worn
 * and carried goes by the items' names, with the OSRS Wiki's bonuses (pieces_items.tsv).
 */
public class PiecesTest
{
	private static final Map<String, Integer> IDS = new HashMap<>();
	private static final Map<Integer, String> NAMES = new HashMap<>();
	private static final Map<Integer, ItemStats> STATS = new HashMap<>();
	static final StyleData DATA;

	static
	{
		try (BufferedReader r = new BufferedReader(new InputStreamReader(
			PiecesTest.class.getResourceAsStream("pieces_items.tsv"), StandardCharsets.UTF_8)))
		{
			DATA = new StyleData();
			for (String line; (line = r.readLine()) != null; )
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
				IDS.put(c[1], n[0]);
				NAMES.put(n[0], c[1]);
				STATS.put(n[0], new ItemStats(true, 1, 0, ItemEquipmentStats.builder().slot(n[2]).isTwoHanded(n[3] == 1).aspeed(n[4])
					.astab(n[5]).aslash(n[6]).acrush(n[7]).amagic(n[8]).arange(n[9]).str(n[10]).rstr(n[11])
					.mdmg(Float.parseFloat(c[12])).dstab(n[13]).dslash(n[14]).dcrush(n[15]).dmagic(n[16]).drange(n[17]).build()));
			}
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	static final String[] MELEE = {"Torva full helm", "Torva platebody", "Torva platelegs", "Amulet of rancour",
		"Ferocious gloves", "Primordial boots", "Infernal cape", "Ultor ring"};
	static final String[] RANGED = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)", "Necklace of anguish",
		"Zaryte vambraces", "Pegasian boots", "Ava's assembler"};
	static final String[] MAGIC = {"Ancestral hat", "Ancestral robe top", "Ancestral robe bottom", "Occult necklace",
		"Tormented bracelet", "Eternal boots", "Imbued Zamorak cape"};
	static final String[] TORVA = {"Torva full helm", "Torva platebody", "Torva platelegs"};
	static final String[] MASORI = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)"};
	static final String[] ANCESTRAL = {"Ancestral hat", "Ancestral robe top", "Ancestral robe bottom"};
	static final String[] RANGED_VOID = {"Void ranger helm", "Elite void top", "Elite void robe", "Void knight gloves"};
	static final String[] BLOOD_MOON = {"Blood Moon helm", "Blood Moon chestplate", "Blood Moon tassets"};
	static final List<String> NOTHING = Collections.emptyList();

	static final int GRAARDOR = 2215;
	static final int VORKATH = 8061;
	static final int ABYSSAL_DEMON = 415;

	/** Spells, by their number on autocast. */
	private static final int FIRE_BOLT = 8;
	private static final int FIRE_BLAST = 12;
	private static final int WIND_WAVE = 13;
	private static final int FIRE_WAVE = 16;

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
			Object a = answers.to(name, args);
			Class<?> back = method.getReturnType();
			return a != NONE ? a : back == int.class ? (Object) 0 : back == boolean.class ? (Object) false
				: back == long.class ? (Object) 0L : back == short.class ? (Object) (short) 0 : null;
		}));
	}

	private static Field field(Class<?> type, String name) throws ReflectiveOperationException
	{
		Field f = type.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	/** An object of RuneLite's with nothing in it but what is set after. */
	private static <T> T empty(Class<T> type) throws ReflectiveOperationException
	{
		Class<?> unsafe = Class.forName("sun.misc.Unsafe");
		return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field(unsafe, "theUnsafe").get(null), type));
	}

	/** The creatures of the scene. */
	private static final class Around<T> implements IndexedObjectSet<T>
	{
		private final List<T> all;

		Around(List<T> all)
		{
			this.all = all;
		}

		@Override
		public T byIndex(int index)
		{
			return all.get(index);
		}

		@Override
		public Iterator<T> iterator()
		{
			return all.iterator();
		}
	}

	/** The game a tick at a time, with the plugin reading it. Every level is 99 and boosted by {@link #boost}. */
	static final class Game
	{
		final CombatCheckPlugin plugin = new CombatCheckPlugin();
		final Map<Integer, Integer> varbits = new HashMap<>();
		final Map<Integer, Integer> varps = new HashMap<>();
		final Set<Prayer> prayers = EnumSet.noneOf(Prayer.class);
		/** Items of the test's own: no stats is one RuneLite does not know; a note has the item it is a note of. */
		final Map<Integer, String> ownNames = new HashMap<>();
		final Map<Integer, ItemStats> stats = new HashMap<>(STATS);
		final Map<Integer, Integer> notes = new HashMap<>();
		final int[] worn = new int[SwitchSet.SLOTS];
		final List<Integer> carried = new ArrayList<>();
		final List<NPC> npcs = new ArrayList<>();
		private final Map<NPC, int[]> forms = new IdentityHashMap<>();
		String task;
		Actor target;
		/** The bar above the monster attacked, in hundredths; below 0 while it shows none. */
		int bar = -1;
		int tick = 1000;
		/** What a potion adds to every level now, and to these alone. */
		int boost;
		final Map<Skill, Integer> boosts = new EnumMap<>(Skill.class);
		int hitpoints = 99;
		boolean onlyInCombat = true;
		boolean takeOffPieces = true;
		boolean missingPieces = true;
		boolean weaponNotice;
		boolean byTimeToKill;
		boolean showDefence;
		boolean searingPages;

		final Player me = fake(Player.class, (m, a) -> m.equals("getInteracting") ? target
			: m.equals("getWorldLocation") ? new WorldPoint(3200, 3200, 0) : NONE);
		final WorldView view = fake(WorldView.class, (m, a) -> m.equals("npcs") ? new Around<>(npcs)
			: m.equals("players") ? new Around<>(Collections.<Player>emptyList()) : NONE);
		final Client client = fake(Client.class, this::client);

		Game()
		{
			try
			{
				ItemManager items = empty(ItemManager.class);
				field(ItemManager.class, "client").set(items, client);
				field(ItemManager.class, "itemStats").set(items, stats);
				set("client", client);
				set("itemManager", items);
				// with no account's profile: nothing is kept in it nor read from it
				set("configManager", empty(ConfigManager.class));
				set("data", DATA);
				set("config", new CombatCheckConfig()
				{
					@Override
					public boolean onlyInCombat()
					{
						return onlyInCombat;
					}

					@Override
					public boolean missingPieces()
					{
						return missingPieces;
					}

					@Override
					public boolean takeOffPieces()
					{
						return takeOffPieces;
					}

					@Override
					public boolean weaponNotice()
					{
						return weaponNotice;
					}

					@Override
					public WeaponComparison weaponComparison()
					{
						return byTimeToKill ? WeaponComparison.TIME_TO_KILL : WeaponComparison.DAMAGE_PER_SECOND;
					}

					@Override
					public boolean showDefence()
					{
						return showDefence;
					}

					@Override
					public boolean showDefenceAbove()
					{
						return showDefence;
					}

					@Override
					public boolean boltReminder()
					{
						return false;
					}

					@Override
					public boolean searingPages()
					{
						return searingPages;
					}
				});
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		private void set(String field, Object to) throws ReflectiveOperationException
		{
			field(CombatCheckPlugin.class, field).set(plugin, to);
		}

		private Object client(String method, Object[] a)
		{
			switch (method)
			{
				case "getGameState":
					return GameState.LOGGED_IN;
				case "getLocalPlayer":
					return me;
				case "getTickCount":
					return tick;
				case "getVarbitValue":
					return varbits.getOrDefault((Integer) a[0], 0);
				case "getVarpValue":
					return varps.getOrDefault((Integer) a[0], 0);
				case "getBoostedSkillLevel":
					return a[0] == Skill.HITPOINTS ? hitpoints : 99 + boosts.getOrDefault(a[0], boost);
				case "getRealSkillLevel":
					return 99;
				case "isPrayerActive":
					return prayers.contains(a[0]);
				case "getItemContainer":
					return a[0].equals(InventoryID.WORN) ? container(worn) : a[0].equals(InventoryID.INV)
						? container(carried.stream().mapToInt(i -> i).toArray()) : null;
				case "getItemDefinition":
					return item((Integer) a[0]);
				case "getTopLevelWorldView":
					return view;
				case "getEnum":
					return fake(EnumComposition.class, (m, b) -> m.equals("getIntValue") ? -1 : NONE);
				case "getNpcDefinition":
					return fake(NPCComposition.class, (m, b) -> m.equals("getCombatLevel") ? 500 : NONE);
				case "getDBRowsByValue":
					return Collections.singletonList(1);
				case "getDBTableField":
					return new Object[]{task};
				default:
					return NONE;
			}
		}

		private static ItemContainer container(int[] ids)
		{
			Item[] items = Arrays.stream(ids).mapToObj(i -> new Item(i == 0 ? -1 : i, 1)).toArray(Item[]::new);
			return fake(ItemContainer.class, (m, a) -> m.equals("getItems") ? items
				: m.equals("getItem") ? (Integer) a[0] < items.length ? items[(Integer) a[0]] : null : NONE);
		}

		private ItemComposition item(int id)
		{
			boolean note = notes.containsKey(id);
			return fake(ItemComposition.class, (m, a) ->
			{
				switch (m)
				{
					case "getName":
						return name(id);
					case "getId":
						return id;
					case "getNote":
						return note ? 799 : -1;
					case "getLinkedNoteId":
						return note ? notes.get(id) : -1;
					case "getPlaceholderTemplateId":
						return -1;
					case "getIntValue":
						return a[0].equals(ParamID.QUIVER_AMMO_AVAILABLE) && name(id).contains("Dizana") ? 1 : 0;
					default:
						return NONE;
				}
			});
		}

		String name(int id)
		{
			return notes.containsKey(id) ? name(notes.get(id)) : ownNames.containsKey(id) ? ownNames.get(id)
				: NAMES.getOrDefault(id, "null");
		}

		static int id(String name)
		{
			Integer id = IDS.get(name);
			if (id == null)
			{
				throw new IllegalArgumentException("not in pieces_items.tsv: " + name);
			}
			return id;
		}

		private static int slot(String name)
		{
			return STATS.get(id(name)).getEquipment().getSlot();
		}

		/** Puts these on, each in its slot, from nowhere. */
		Game wear(String... names)
		{
			for (String name : names)
			{
				worn[slot(name)] = id(name);
			}
			return this;
		}

		Game bare(String... names)
		{
			for (String name : names)
			{
				worn[slot(name)] = 0;
			}
			return this;
		}

		Game carry(String... names)
		{
			for (String name : names)
			{
				carried.add(id(name));
			}
			return this;
		}

		/** An item in notes, carried. */
		Game carryNoted(int note, String name)
		{
			notes.put(note, id(name));
			carried.add(note);
			return this;
		}

		/** An item with the bonuses of another, carried. */
		Game carryLike(int id, String name, String like)
		{
			ownNames.put(id, name);
			stats.put(id, STATS.get(id(like)));
			carried.add(id);
			return this;
		}

		/** Another item, with these bonuses or, when null, none that RuneLite knows; worn, or carried. */
		Game add(int id, String name, ItemEquipmentStats bonuses, boolean on)
		{
			ownNames.put(id, name);
			stats.put(id, bonuses == null ? null : new ItemStats(true, 1, 0, bonuses));
			if (on)
			{
				worn[bonuses.getSlot()] = id;
			}
			else
			{
				carried.add(id);
			}
			return this;
		}

		/** Puts on an item carried; what was in its slot goes to the inventory. */
		Game equip(String name)
		{
			int id = id(name);
			int slot = slot(name);
			carried.set(carried.indexOf(id), worn[slot]);
			worn[slot] = id;
			if (slot == SwitchSet.WEAPON && STATS.get(id).getEquipment().isTwoHanded() && worn[SwitchSet.SHIELD] != 0)
			{
				carried.add(worn[SwitchSet.SHIELD]);
				worn[SwitchSet.SHIELD] = 0;
			}
			carried.removeIf(i -> i == 0);
			return this;
		}

		/** An item RuneLite has no data for, worn. */
		Game wearUnknown(int id, String name, int slot)
		{
			ownNames.put(id, name);
			worn[slot] = id;
			return this;
		}

		/** The weapons of the bank, last seen open. */
		Game bank(String... weapons)
		{
			try
			{
				((BankHint.Memory) field(CombatCheckPlugin.class, "bank").get(plugin))
					.bank(Arrays.stream(weapons).map(Game::id).collect(Collectors.toList()));
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** The line of the bank's weapon as last worked out: the same one while it is not worked out again. */
		BankHint.Result bankLine()
		{
			try
			{
				return ((BankHint.Memory) field(CombatCheckPlugin.class, "bank").get(plugin)).last();
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** A special attack counted on the monster attacked. */
		void special(SpecialWeapon weapon, int hit)
		{
			try
			{
				NPC npc = (NPC) target;
				((DrainTracker) field(CombatCheckPlugin.class, "drains").get(plugin)).add(npc.getIndex(), npc, weapon, hit,
					"Tekton".equals(npc.getName()), tick);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** The first line drawn above the only monster around. */
		String above()
		{
			try
			{
				Method now = CombatCheckPlugin.class.getDeclaredMethod("aboveNow");
				now.setAccessible(true);
				return ((CombatCheckPlugin.Above) ((List<?>) now.invoke(plugin)).get(0)).line.head;
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** The style of the weapon in hand, by its position. */
		Game style(int position)
		{
			varps.put(VarPlayerID.COM_MODE, position);
			return this;
		}

		Game task(String name)
		{
			task = name;
			varps.put(VarPlayerID.SLAYER_COUNT, 50);
			// each task has an id of its own
			varps.put(VarPlayerID.SLAYER_TARGET, 1000 + (name.hashCode() & 0xffff));
			varbits.put(VarbitID.SLAYER_MASTER, 5);
			return this;
		}

		Game attack(int id, String name)
		{
			return attack(id, name, "Attack", false);
		}

		Game attack(int id, String name, String option, boolean follower)
		{
			npcs.clear();
			target = near(id, name, option, follower, 1);
			return this;
		}

		/** Another monster right behind the one attacked, in an area where a weapon can hit both. */
		Game behind(int id, String name)
		{
			varbits.put(VarbitID.MULTIWAY_INDICATOR, 1);
			near(id, name, "Attack", false, 2);
			return this;
		}

		private NPC near(int id, String name, String option, boolean follower, int tiles)
		{
			int[] form = {id};
			NPC npc = fake(NPC.class, (m, a) -> m.equals("getId") ? form[0] : m.equals("getName") ? name
				: m.equals("getIndex") ? 6 + tiles : m.equals("getWorldArea") ? new WorldArea(3200 + tiles, 3200, 1, 1, 0)
				: m.equals("getHealthRatio") ? bar : m.equals("getHealthScale") ? bar < 0 ? -1 : 100
				: m.equals("getAnimation") ? -1 : m.equals("getTransformedComposition")
				? fake(NPCComposition.class, (n, b) -> n.equals("isFollower") ? follower
				: n.equals("getActions") ? new String[]{null, option} : NONE) : NONE);
			npcs.add(npc);
			forms.put(npc, form);
			return npc;
		}

		/** The monster attacked, the same NPC, changes into another of its forms. */
		Game turns(int id)
		{
			forms.get((NPC) target)[0] = id;
			return this;
		}

		/** The game's own health display shows so much of the monster attacked. */
		Game shows(int health, int most)
		{
			varps.put(VarPlayerID.HPBAR_HUD_NPC, ((NPC) target).getId());
			varbits.put(VarbitID.HPBAR_HUD_HP, health);
			varbits.put(VarbitID.HPBAR_HUD_BASEHP, most);
			return reads();
		}

		/** Every game tick reads the health of the monsters around: this one. */
		Game reads()
		{
			try
			{
				Method read = CombatCheckPlugin.class.getDeclaredMethod("readOcellus");
				read.setAccessible(true);
				read.invoke(plugin);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** The monster attacked says something. */
		void says(String text)
		{
			plugin.onOverheadTextChanged(new OverheadTextChanged(target, text));
		}

		/** The player uses the Check option of an item: -1 for a worn one, whose item the game does not give. */
		void checks(int itemId)
		{
			plugin.onMenuOptionClicked(new MenuOptionClicked(fake(MenuEntry.class, (m, a) -> m.equals("getOption") ? "Check"
				: m.equals("getItemId") ? itemId : NONE)));
		}

		void chat(String text)
		{
			ChatMessage message = new ChatMessage();
			message.setType(ChatMessageType.GAMEMESSAGE);
			message.setMessage(text);
			plugin.onChatMessage(message);
		}

		/** The next tick. */
		Game next()
		{
			tick++;
			try
			{
				Method update = CombatCheckPlugin.class.getDeclaredMethod("update", int.class);
				update.setAccessible(true);
				update.invoke(plugin, tick);
			}
			catch (InvocationTargetException e)
			{
				throw new AssertionError(e.getCause());
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** Inside a raid of the Chambers of Xeric scaled for so many players, as the game tells it. */
		Game chambers(int party, boolean challengeMode)
		{
			varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1);
			varbits.put(VarbitID.RAIDS_CLIENT_PARTYSIZE_SCALED, party);
			varbits.put(VarbitID.RAIDS_CHALLENGE_MODE, challengeMode ? 1 : 0);
			try
			{
				Method now = CombatCheckPlugin.class.getDeclaredMethod("raidNow");
				now.setAccessible(true);
				set("raid", now.invoke(plugin));
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** Inside the Tombs of Amascut, or null for outside. */
		Game tombs(ToaScaling.Raid raid)
		{
			try
			{
				set("toaRaid", raid);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** Inside the Theatre of Blood with so many players. */
		Game theatre(int party)
		{
			try
			{
				set("tobRaid", new TobScaling.Raid(party));
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
			return this;
		}

		/** The hitpoints the plugin takes the monster attacked to have now, by the bar above it; 0 when it does not know. */
		int healthNow()
		{
			try
			{
				StyleData.Monster monster = DATA.monster(npcs.get(0).getId());
				Method levels = CombatCheckPlugin.class.getDeclaredMethod("fullLevels", StyleData.Monster.class);
				levels.setAccessible(true);
				Method health = CombatCheckPlugin.class.getDeclaredMethod("healthNow", StyleData.Monster.class, int.class);
				health.setAccessible(true);
				return (Integer) health.invoke(plugin, monster, ((Levels) levels.invoke(plugin, monster)).hitpoints);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** The ticks the plugin gives a set to kill the monster attacked from its full hitpoints. */
		double killTicks(SetCalc.Loadout l, SetCalc.Player p)
		{
			try
			{
				StyleData.Monster monster = DATA.monster(npcs.get(0).getId());
				Method ticks = CombatCheckPlugin.class.getDeclaredMethod("killTicks", SetCalc.Loadout.class, SetCalc.Player.class,
					SetCalc.Target.class, StyleData.Monster.class);
				ticks.setAccessible(true);
				return (Double) ticks.invoke(plugin, l, p, monster.target(), monster);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** So many ticks with nothing changed. */
		void pass(int ticks)
		{
			for (int i = 0; i < ticks; i++)
			{
				next();
			}
		}

		/** What the notice lists on the next tick, in its order. */
		List<String> left()
		{
			next();
			return plugin.missing().stream().map(this::name).collect(Collectors.toList());
		}

		List<String> off()
		{
			return plugin.takeOff().stream().map(this::name).collect(Collectors.toList());
		}

		/** The darts known in each kind of blowpipe. */
		@SuppressWarnings("unchecked")
		Map<String, Integer> darts()
		{
			try
			{
				return (Map<String, Integer>) field(CombatCheckPlugin.class, "blowpipeDarts").get(plugin);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		private double number(String field)
		{
			try
			{
				return field(CombatCheckPlugin.class, field).getDouble(plugin);
			}
			catch (ReflectiveOperationException e)
			{
				throw new AssertionError(e);
			}
		}

		/** The percentage of the notice now, NaN for none. */
		double gain()
		{
			return number("piecesGain");
		}

		double prayerGain()
		{
			return number("prayerGain");
		}
	}

	static List<String> list(String... names)
	{
		return Arrays.asList(names);
	}

	static Game graardor()
	{
		return new Game().style(1).attack(GRAARDOR, "General Graardor");
	}

	static Game vorkath()
	{
		return new Game().style(1).attack(VORKATH, "Vorkath");
	}

	static Game abyssalDemon()
	{
		return new Game().style(1).attack(ABYSSAL_DEMON, "Abyssal demon");
	}

	static void noPercentage(Game g, String... pieces)
	{
		assertEquals(list(pieces), g.left());
		assertTrue(list(pieces) + ": " + g.gain(), Double.isNaN(g.gain()));
	}

	/**
	 * The Chaos gauntlets add 3 to the max hit of a bolt spell (OSRS Wiki, Chaos gauntlets). With any other spell they are
	 * gloves like any other.
	 */
	@Test
	public void theChaosGauntletsWithABoltSpellAlone()
	{
		Game g = graardor().wear("Kodai wand").wear(MAGIC).carry("Chaos gauntlets");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		assertEquals(list("Chaos gauntlets"), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BLAST);
		assertEquals(NOTHING, g.left());

		g = graardor().wear("Kodai wand").wear(MAGIC).wear("Chaos gauntlets").carry("Tormented bracelet");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		assertEquals("worn, they stay on", NOTHING, g.left());
		assertEquals(NOTHING, g.off());
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BLAST);
		assertEquals(list("Tormented bracelet"), g.left());
		// a powered staff casts its own spell, whatever is on autocast
		g = graardor().wear("Sanguinesti staff").wear(MAGIC).wear("Chaos gauntlets").carry("Tormented bracelet");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		assertEquals(list("Tormented bracelet"), g.left());
	}

	/**
	 * With a bolt spell, the Chaos gauntlets or the Confliction ones: those the finished switch deals more with. On General
	 * Graardor, hard to hit with magic, the accuracy of the Confliction gauntlets is worth more than 3 on the spell. On the
	 * Abyssal demon it is not.
	 */
	@Test
	public void theBetterOfTwoPairsOfGlovesForABoltSpell()
	{
		String[] gloves = {"Chaos gauntlets", "Confliction gauntlets"};
		for (int better = 0; better <= 1; better++)
		{
			double[] alone = new double[2];
			for (int i = 0; i <= 1; i++)
			{
				Game g = fireBolt(better).carry(gloves[i]);
				assertEquals(1, g.left().size());
				alone[i] = g.gain();
			}
			assertTrue(alone[0] + " " + alone[1], alone[better] > alone[1 - better] + 5);
			for (int first = 0; first <= 1; first++)
			{
				Game both = fireBolt(better).carry(gloves[first], gloves[1 - first]);
				assertEquals(list(gloves[better]), both.left());
				assertEquals(alone[better], both.gain(), 0);
			}
			assertEquals("the better on", NOTHING, fireBolt(better).wear(gloves[better]).carry(gloves[1 - better]).left());
			Game other = fireBolt(better).wear(gloves[1 - better]).carry(gloves[better]);
			assertEquals("the other on", list(gloves[better]), other.left());
			assertTrue("" + other.gain(), other.gain() > 0);
		}
		// with no monster there is nothing to compare them on: the ones made for the spell
		Game g = new Game().wear("Kodai wand").carry(gloves);
		g.onlyInCombat = false;
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		assertEquals(list("Chaos gauntlets"), g.left());
		// not with a Fire Wave, nor with a staff that has an attack of its own and a Fire Bolt still on autocast
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_WAVE);
		assertEquals(list("Confliction gauntlets"), g.left());
		g = new Game().wear("Sanguinesti staff").carry(gloves);
		g.onlyInCombat = false;
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		assertEquals(list("Confliction gauntlets"), g.left());
	}

	private static Game fireBolt(int monster)
	{
		Game g = (monster == 0 ? abyssalDemon() : graardor()).wear("Kodai wand");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, FIRE_BOLT);
		return g;
	}

	/**
	 * The Twinflame staff casts the spell of the monster's weakness, whichever of its group is on autocast (OSRS Wiki,
	 * Twinflame staff, with this same monster). Fire Wave: 20 and half of it for the weakness, with a tenth more from the
	 * staff 32; with 8% from the pieces 33, and a tenth more from the tome 36. The second hit is four tenths of the first:
	 * 529 + 198 = 727 over 33 hits, and 667 + 252 = 919 over 37. The rolls are 9,028 + 4,104 and 15,562 + 7,074 against
	 * 10 x 64 = 640.
	 */
	@Test
	public void theTwinflameStaffCastsTheWeakness()
	{
		double without = (1 - 642 / (2 * 13133.0)) * 727 / 33;
		double with = (1 - 642 / (2 * 22637.0)) * 919 / 37;
		for (int spell : new int[]{WIND_WAVE, FIRE_WAVE})
		{
			Game g = new Game().attack(2090, "Moss giant").wear("Twinflame staff").carry("Occult necklace", "Ancestral robe top",
				"Tome of Fire");
			g.varbits.put(VarbitID.AUTOCAST_SPELL, spell);
			assertEquals("spell " + spell, list("Occult necklace", "Ancestral robe top", "Tome of Fire"), g.left());
			assertEquals("spell " + spell, 100 * (with / without - 1), g.gain(), 1e-9);
		}
	}

	/**
	 * Efaritay's aid lets a weapon that is not of silver hurt a vampyre of tier 2 (OSRS Wiki, Efaritay's aid): no ring is
	 * asked for in its place, and the other pieces are. Without it the whip does nothing to one, whatever is put on.
	 */
	@Test
	public void theRingThatLetsTheWeaponHurtStaysOn()
	{
		int juvinate = 4427;
		Game g = new Game().style(1).attack(juvinate, "Vampyre Juvinate").wear("Abyssal whip", "Efaritay's aid").carry("Ultor ring");
		assertEquals(NOTHING, g.left());
		g.carry("Amulet of torture", "Avernic defender");
		assertEquals(list("Amulet of torture", "Avernic defender"), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);

		g = new Game().style(1).attack(juvinate, "Vampyre Juvinate").wear("Abyssal whip").carry("Ultor ring", "Amulet of torture");
		assertEquals(NOTHING, g.left());
		noPercentage(g.carry("Efaritay's aid"), "Amulet of torture", "Efaritay's aid");
	}

	/**
	 * How Tekton's Defence grows in Challenge Mode with a party is not published: the pieces are listed with no percentage,
	 * the style with none, and no weapon is pointed at. It is for one player and for a party of the normal raid.
	 */
	@Test
	public void aMonsterOfTheChambersWhoseLevelsAreNotPublished()
	{
		for (int party : new int[]{1, 5})
		{
			for (boolean challenge : new boolean[]{false, true})
			{
				String raid = "a party of " + party + (challenge ? ", Challenge Mode" : "");
				boolean known = party == 1 || !challenge;
				// on Jab, the crush style
				Game g = new Game().style(2).attack(7540, "Tekton").wear("Scythe of Vitur").carry(TORVA).chambers(party, challenge);
				assertEquals(raid, list(TORVA), g.left());
				assertEquals(raid + " " + g.gain(), known, g.gain() > 0);
				// the style and the weapon each have a delay
				g.pass(20);
				String style = g.plugin.advice().text;
				assertTrue(raid + ": " + style, known ? style.matches("Chop \\(slash\\) \\+\\d+%") : style.equals("Chop (slash)"));
				// the Obligator's two attacks are compared by what each deals: on the Smash, the Thrust is told
				g = new Game().style(2).attack(7540, "Tekton").wearUnknown(ArchiveItems.OBLIGATOR, "Obligator", SwitchSet.WEAPON)
					.wear(MELEE).chambers(party, challenge);
				g.pass(20);
				style = g.plugin.advice().text;
				assertEquals(raid, "Thrust (crush, Aggressive)" + (known ? " +34%" : ""), style);
				// the one behind counts too: on a Deathly ranger, whose levels for melee are known, a Scavenger beast's are not
				g = new Game().style(2).attack(7559, "Deathly ranger").behind(7548, "Scavenger beast")
					.wearUnknown(ArchiveItems.OBLIGATOR, "Obligator", SwitchSet.WEAPON).wear(MELEE).chambers(party, challenge);
				g.pass(20);
				assertEquals(raid + ": " + g.plugin.advice().text, party == 1, g.plugin.advice().text.contains("%"));
				g = new Game().style(1).attack(7540, "Tekton").wear("Abyssal whip").carry("Scythe of Vitur").chambers(party, challenge);
				g.weaponNotice = true;
				g.pass(20);
				assertEquals(raid, known, g.plugin.weaponAdvice() != null);
			}
		}
	}

	/**
	 * A weapon that does not hurt a monster of the Chambers does not at any level: no piece is asked for with it, and another
	 * that hurts it is pointed at, with a party as alone.
	 */
	@Test
	public void aWeaponThatCannotHurtItAtAnyLevel()
	{
		Object[][] cases = {
			{7540, "Tekton", "Twisted bow", "Scythe of Vitur"},
			{7568, "Glowing crystal", "Twisted bow", "Scythe of Vitur"},
			{7538, "Vespine soldier", "Abyssal whip", "Bow of Faerdhinen"},
			{7530, "Vespula", "Abyssal whip", "Bow of Faerdhinen"},
			// nor does it matter that the bow's own figure needs the level
			{7530, "Vespula", "Abyssal whip", "Twisted bow"},
		};
		for (Object[] c : cases)
		{
			for (int party : new int[]{1, 3})
			{
				for (boolean challenge : new boolean[]{false, true})
				{
					String what = c[1] + ", a party of " + party + (challenge ? ", Challenge Mode" : "");
					boolean bow = c[2].equals("Twisted bow");
					Game g = new Game().attack((int) c[0], (String) c[1]).wear(bow ? MELEE : RANGED).wear((String) c[2], "Dragon arrow")
						.carry(bow ? RANGED : MELEE).carry((String) c[3]).chambers(party, challenge);
					g.weaponNotice = true;
					g.pass(20);
					assertEquals(what, NOTHING, g.left());
					assertEquals(what, NOTHING, g.off());
					assertEquals(what, Game.id((String) c[3]), g.plugin.weaponAdvice().itemId);
					assertEquals(what, "can hit", g.plugin.weaponAdvice().text);
				}
			}
		}
	}

	/**
	 * With their health low they drop to the ground, where melee reaches them; a soldier is then immune to ranged (OSRS Wiki,
	 * Vespine soldier and Chambers of Xeric/Strategies).
	 */
	@Test
	public void vespulaAndHerSoldiersOnTheGround()
	{
		Object[][] cases = {
			// the id, the monster, whether a whip hurts it, whether a bow does
			{7530, "Vespula", false, true},
			{7531, "Vespula", false, true},
			{7532, "Vespula", true, true},
			{7538, "Vespine soldier", false, true},
			{7539, "Vespine soldier", true, false},
		};
		for (Object[] c : cases)
		{
			for (boolean bow : new boolean[]{false, true})
			{
				String what = what(c) + (bow ? ", a bow" : ", a whip");
				boolean hurts = (boolean) c[bow ? 3 : 2];
				String[] asked = bow ? MASORI : TORVA;
				Game g = new Game().attack((int) c[0], (String) c[1]).style(1).wear(bow ? "Bow of Faerdhinen" : "Abyssal whip")
					.carry(asked).carry(bow ? "Abyssal whip" : "Bow of Faerdhinen").chambers(1, false);
				assertEquals(what, hurts ? list(asked) : NOTHING, g.left());
				g.weaponNotice = true;
				g.pass(20);
				CombatCheckPlugin.WeaponAdvice other = g.plugin.weaponAdvice();
				assertEquals(what, !hurts, other != null && other.text.equals("can hit"));
			}
			Game halberd = new Game().attack((int) c[0], (String) c[1]).style(1).wear("Noxious halberd").carry(TORVA).chambers(1, false);
			assertEquals(what(c) + ", a halberd", list(TORVA), halberd.left());
		}
	}

	private static String what(Object[] monster)
	{
		return monster[1] + " " + monster[0];
	}

	/**
	 * No page gives the Defence of these with a party, nor the Magic level of the others: the line of the special attacks
	 * counted says so, or is not there, instead of giving the level they have for one player.
	 */
	@Test
	public void theLevelLeftOfAMonsterOfTheChambersIsNotKnownEither()
	{
		Object[][] cases = {
			{7540, "Tekton", "Abyssal whip", SpecialWeapon.DRAGON_WARHAMMER, "Def \\d+ -> \\d+", true},
			{7548, "Scavenger beast", "Abyssal whip", SpecialWeapon.DRAGON_WARHAMMER, "Def \\d+ -> \\d+", false},
			{7538, "Vespine soldier", "Abyssal whip", SpecialWeapon.DRAGON_WARHAMMER, "Def \\d+ -> \\d+", false},
			{7566, "Vasa Nistirio", "Abyssal whip", SpecialWeapon.DRAGON_WARHAMMER, "Def \\d+ -> \\d+", true},
			{7530, "Vespula", "Kodai wand", SpecialWeapon.ACCURSED_SCEPTRE, "Magic \\d+ -> \\d+", false},
			{7566, "Vasa Nistirio", "Kodai wand", SpecialWeapon.ACCURSED_SCEPTRE, "Magic \\d+ -> \\d+", true},
		};
		for (Object[] c : cases)
		{
			for (int party : new int[]{1, 3})
			{
				for (boolean challenge : new boolean[]{false, true})
				{
					Game g = new Game().attack((int) c[0], (String) c[1]).wear((String) c[2]).chambers(party, challenge);
					g.showDefence = true;
					g.next();
					g.special((SpecialWeapon) c[3], 40);
					g.next();
					String what = c[1] + ", a party of " + party + (challenge ? ", Challenge Mode" : "");
					DefenceLine line = g.plugin.defenceLine();
					String above = g.above();
					boolean magic = c[3] == SpecialWeapon.ACCURSED_SCEPTRE;
					if (party == 1 || (boolean) c[5] && !(challenge && c[1].equals("Tekton")))
					{
						assertTrue(what + ": " + line.head, line.head.matches((String) c[4]));
						assertTrue(what + ": " + above, above.matches("Def \\d+"));
					}
					else if (magic)
					{
						assertEquals(what, null, line);
						assertTrue("its Defence is known, " + above, above.matches("Def \\d+"));
					}
					else
					{
						assertEquals(what, "Def ?", line.head);
						assertEquals(what, "Def ?", above);
						// with a magic weapon in hand the line is of the Magic level, which this one does not lower
						assertEquals(what, null, g.wear("Kodai wand").next().plugin.defenceLine());
					}
				}
			}
		}
	}

	/**
	 * A better weapon is counted with the pieces that are asked for once it is in hand: its figure is the same with them in the
	 * bag as with them on.
	 */
	@Test
	public void theOtherWeaponCountsWithThePiecesAskedForWithIt()
	{
		Object[][] cases = {
			// the Bellator ring that is worn has the higher bonuses, and the Ultor ring deals more
			{7251, "Fire giant", 1, new String[]{"Abyssal whip"}, new String[]{"Ultor ring"}},
			// a crush style
			{11721, "Kephri", 2, new String[]{"Scythe of Vitur"}, new String[]{"Inquisitor's hauberk"}},
			{VORKATH, "Vorkath", 1, new String[]{"Twisted bow", "Dragon arrow"}, MASORI},
			{VORKATH, "Vorkath", 1, new String[]{"Zaryte crossbow", "Ruby dragon bolts (e)"}, MASORI},
			// a whip does not reach him
			{2042, "Zulrah", 0, new String[]{"Tumeken's shadow"}, ANCESTRAL},
		};
		for (Object[] c : cases)
		{
			int id = (int) c[0];
			String monster = (String) c[1];
			String[] weapon = (String[]) c[3];
			String[] pieces = (String[]) c[4];
			assertEquals(weapon[0], list(pieces), new Game().attack(id, monster).style((int) c[2]).wear(MELEE)
				.wear("Bellator ring").wear(weapon).carry(pieces).left());
			double[] figure = new double[3];
			for (int i = 0; i < figure.length; i++)
			{
				Game g = new Game().attack(id, monster).wear(id == 7251 ? "Keris partisan" : "Abyssal tentacle").wear(MELEE)
					.wear("Bellator ring").carry(weapon);
				if (weapon[0].equals("Twisted bow"))
				{
					// arrows are only counted where they are shot from
					g.wear("Dragon arrow");
				}
				if (i == 1)
				{
					g.carry(pieces);
				}
				else if (i == 2)
				{
					g.wear(pieces);
				}
				g.weaponNotice = true;
				g.pass(20);
				CombatCheckPlugin.WeaponAdvice advice = g.plugin.weaponAdvice();
				assertEquals(weapon[0], Game.id(weapon[0]), advice == null ? -1 : advice.itemId);
				assertEquals("the bolts to put on", weapon[0].equals("Zaryte crossbow") ? Game.id(weapon[1]) : 0, advice.alsoItemId);
				figure[i] = advice.figure;
			}
			assertTrue(weapon[0], figure[1] > figure[0]);
			assertEquals(weapon[0], figure[2], figure[1], 1e-9);
		}
	}

	/**
	 * Tumeken's shadow counts the magic attack bonus of what is worn three times, a negative one too (OSRS Wiki, Tumeken's
	 * shadow): taken in hand with a melee set on, it lands nothing yet. Its own pieces are asked for, with no percentage, and
	 * the other weapons are compared with it as it is once they are on: the Scythe is named where it is still the better of
	 * the two, and nowhere else.
	 */
	@Test
	public void theShadowTakenInHandWithAMeleeSetOn()
	{
		for (Object[] c : new Object[][]{{12223, "Vardorvis", true}, {5862, "Cerberus", true}, {GRAARDOR, "General Graardor", false},
			{VORKATH, "Vorkath", false}, {ABYSSAL_DEMON, "Abyssal demon", false}})
		{
			double[] figure = new double[2];
			for (int i = 0; i < 2; i++)
			{
				Game g = new Game().attack((int) c[0], (String) c[1]).wear("Tumeken's shadow").wear(i == 0 ? MELEE : MAGIC)
					.carry(i == 0 ? MAGIC : MELEE).carry("Scythe of Vitur");
				if (i == 1)
				{
					// what no magic piece takes the place of
					g.wear("Ultor ring");
				}
				List<String> left = g.left();
				assertEquals((String) c[1], i == 0 ? new HashSet<>(list(MAGIC)) : new HashSet<>(), new HashSet<>(left));
				assertEquals(Double.NaN, g.gain(), 0);
				g.weaponNotice = true;
				g.pass(20);
				CombatCheckPlugin.WeaponAdvice advice = g.plugin.weaponAdvice();
				assertEquals((String) c[1], (boolean) c[2] ? Game.id("Scythe of Vitur") : -1, advice == null ? -1 : advice.itemId);
				figure[i] = advice == null ? 0 : advice.gain;
			}
			assertEquals((String) c[1], figure[1], figure[0], 1e-9);
		}
	}

	/**
	 * Nor is how the Deathly ranger's Magic level grows with a party, which magic is rolled against and the Twisted bow
	 * goes by: any other bow has its percentage.
	 */
	@Test
	public void aMonsterOfTheChambersWhoseMagicIsNotPublished()
	{
		String[] bows = {"Twisted bow", "Bow of Faerdhinen"};
		for (String bow : bows)
		{
			for (int party : new int[]{1, 5})
			{
				Game g = new Game().style(1).attack(7559, "Deathly ranger").wear(bow, "Dragon arrow").carry(MASORI)
					.chambers(party, false);
				assertEquals(bow, list(MASORI), g.left());
				assertEquals(bow + ", a party of " + party + ": " + g.gain(), party == 1 || bow == bows[1], g.gain() > 0);
			}
		}
		for (int party : new int[]{1, 5})
		{
			Game g = new Game().attack(7559, "Deathly ranger").wear("Sanguinesti staff").carry(ANCESTRAL).chambers(party, false);
			assertEquals(list(ANCESTRAL), g.left());
			assertEquals("a party of " + party + ": " + g.gain(), party == 1, g.gain() > 0);
		}
	}

	/**
	 * With no figure for the Twisted bow or a staff there, no third weapon is named in the place of a carried one that may be
	 * the best. It is when it deals more than they do at any Magic level the monster may have.
	 */
	@Test
	public void noThirdWeaponInThePlaceOfOneWithNoFigure()
	{
		String crossbow = "Zaryte crossbow";
		String rapier = "Ghrazi rapier";
		String scythe = "Scythe of Vitur";
		String shadow = "Tumeken's shadow";
		Object[][] cases = {
			// the monster, the weapons carried, the one named alone and the one with a party
			{7559, "Deathly ranger", new String[]{"Twisted bow", crossbow}, "Twisted bow", null},
			{7559, "Deathly ranger", new String[]{crossbow}, null, crossbow},
			{7559, "Deathly ranger", new String[]{shadow, rapier}, shadow, null},
			{7559, "Deathly ranger", new String[]{rapier}, rapier, rapier},
			{7552, "Great Olm", new String[]{"Twisted bow", crossbow}, crossbow, crossbow},
			{7532, "Vespula", new String[]{shadow, scythe}, scythe, scythe},
			// in Challenge Mode the Twisted bow may deal more than the bow in hand, and never more than the Scythe
			{7532, "Vespula", new String[]{"Twisted bow", scythe}, scythe, scythe},
		};
		for (Object[] c : cases)
		{
			for (boolean challenge : new boolean[]{false, true})
			{
				// with ten the crossbow deals more than the Twisted bow with the least level, and less than it with the most
				for (int party : new int[]{1, 5, 10})
				{
					Game g = new Game().attack((int) c[0], (String) c[1]).wear(RANGED).wear("Bow of Faerdhinen", "Dragon arrow")
						.carry(MELEE).carry(MAGIC).carry((String[]) c[2]).carry("Ruby dragon bolts (e)").chambers(party, challenge);
					g.weaponNotice = true;
					g.pass(20);
					CombatCheckPlugin.WeaponAdvice other = g.plugin.weaponAdvice();
					String named = (String) c[party == 1 ? 3 : 4];
					assertEquals(what(c) + ", " + Arrays.toString((String[]) c[2]) + ", a party of " + party
						+ (challenge ? ", Challenge Mode" : ""), named == null ? -1 : Game.id(named), other == null ? -1 : other.itemId);
				}
			}
		}
	}

	/**
	 * Where the best one of the class in hand may deal less than a carried one with no figure, one of another class is named
	 * that deals more than that one may.
	 */
	@Test
	public void aWeaponOfAnotherClassAboveOneWithNoFigure()
	{
		for (boolean challenge : new boolean[]{false, true})
		{
			Game g = new Game().attack(7532, "Vespula").wear(RANGED).wear("Karil's crossbow", "Bolt rack", "Blessed Dizana's quiver")
				.carry(MELEE).carry("Twisted bow", "Bow of Faerdhinen", "Scythe of Vitur").chambers(5, challenge);
			g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO, Game.id("Dragon arrow"));
			g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT, 1);
			g.weaponNotice = true;
			g.pass(20);
			// in Challenge Mode alone the Twisted bow may deal more than the other bow; it never deals more than the Scythe
			assertEquals(Game.id(challenge ? "Scythe of Vitur" : "Bow of Faerdhinen"), g.plugin.weaponAdvice().itemId);
		}
	}

	/**
	 * A thrown dart lands nothing over melee armour with a bonus of -64 or less, and does with other pieces on: it is compared
	 * with them, and the shadow, whose figure needs a level no page gives for the party, is not pointed at.
	 */
	@Test
	public void aWeaponThatLandsNothingUntilItsPiecesAreOn()
	{
		String[] ranged = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)", "Necklace of anguish"};
		for (int party : new int[]{1, 5})
		{
			Game g = new Game().attack(7559, "Deathly ranger").wear("Dragon dart").wear(MELEE).wear("Justiciar chestguard",
				"Justiciar legguards", "Avernic defender", "Amulet of rancour", "Ferocious gloves");
			g.weaponNotice = true;
			assertTrue(Arrays.stream(g.worn).filter(i -> i != 0).map(i -> STATS.get(i).getEquipment().getArange()).sum() <= -64);
			g.carry("Tumeken's shadow").carry(ranged).carry(MAGIC).chambers(party, false).pass(20);
			assertTrue("" + g.left(), g.left().containsAll(list(ranged)));
			assertEquals("a party of " + party, party == 1, g.plugin.weaponAdvice() != null);
		}
	}

	/** By the time it takes to kill too, a weapon in hand that lands nothing as worn is compared with its pieces on. */
	@Test
	public void theTimeToKillWithTheShadowTakenInHandWithAMeleeSetOn()
	{
		double[] gain = new double[2];
		for (int i = 0; i < gain.length; i++)
		{
			Game g = new Game().attack(7568, "Glowing crystal").wear("Tumeken's shadow").wear(MELEE)
				.carry("Ghrazi rapier", "Scythe of Vitur").carry(MAGIC);
			g.weaponNotice = g.byTimeToKill = true;
			for (int p = 0; p < i * MAGIC.length; p++)
			{
				g.equip(MAGIC[p]);
			}
			g.pass(20);
			assertEquals(Game.id("Ghrazi rapier"), g.plugin.weaponAdvice().itemId);
			gain[i] = g.plugin.weaponAdvice().gain;
		}
		assertEquals(gain[1], gain[0], 1e-9);
	}

	/**
	 * Nothing in the bank "can hit" in place of a weapon that only waits for its pieces: the shadow taken in hand with a melee
	 * set on. In place of a whip, which does not reach Zulrah, it does.
	 */
	@Test
	public void aWeaponOfTheBankThatCanHit()
	{
		Game g = new Game().attack(12223, "Vardorvis").wear("Tumeken's shadow").wear(MELEE).carry(MAGIC).bank("Sanguinesti staff");
		g.pass(20);
		assertEquals(null, g.plugin.bankAdvice());
		g = new Game().attack(2042, "Zulrah").wear("Abyssal whip").wear(MELEE).carry(MAGIC).bank("Sanguinesti staff");
		g.pass(20);
		assertEquals("can hit", g.plugin.bankAdvice().text);
	}

	/** An attack prayer left on from another style is not read as a better weapon: each is counted with the one of its own. */
	@Test
	public void theOtherWeaponWhateverPrayerIsOn()
	{
		double[] gain = new double[2];
		for (int i = 0; i < gain.length; i++)
		{
			Game g = graardor().style(1).wear(MELEE).wear("Abyssal whip").carry("Ghrazi rapier");
			g.varbits.put(VarbitID.KR_KNIGHTWAVES_STATE, 8);
			g.prayers.add(i == 0 ? Prayer.PIETY : Prayer.RIGOUR);
			g.weaponNotice = true;
			g.pass(20);
			assertEquals(Game.id("Ghrazi rapier"), g.plugin.weaponAdvice().itemId);
			gain[i] = g.plugin.weaponAdvice().gain;
		}
		assertEquals(gain[0], gain[1], 1e-9);
	}

	/**
	 * No time to kill on what grows in a raid in a way that is not published: Kephri's scarabs and the crocodiles in the
	 * Tombs of Amascut, and every monster of the Theatre of Blood's Entry Mode with fewer than five players, whose health
	 * is not known by its bar either.
	 */
	@Test
	public void theTimeToKillInTheRaids()
	{
		SetCalc.Loadout whip = new SetCalc.Loadout();
		whip.weaponName = "Abyssal whip";
		whip.category = "Whip";
		whip.speed = 4;
		whip.slash = 82;
		whip.strength = 82;
		whip.styles = DATA.styles(4151);
		SetCalc.Player player = new SetCalc.Player();
		player.attack = player.strength = player.ranged = player.magic = player.magicUnboosted = 99;
		ToaScaling.Raid raid = new ToaScaling.Raid(300, 3, 2, 2, 2, 2);
		int[] known = {11789, 11709};
		int[] notKnown = {11724, 11705};
		for (int i = 0; i < 2; i++)
		{
			for (int id : new int[]{known[i], notKnown[i]})
			{
				Game g = new Game().attack(id, DATA.monster(id).name);
				assertTrue(id + " outside", g.tombs(null).killTicks(whip, player) > 0);
				assertEquals(id + " inside", id == known[i], g.tombs(raid).killTicks(whip, player) > 0);
			}
		}
		for (int party = 1; party <= 5; party++)
		{
			Game normal = new Game().attack(8388, "Sotetseg").theatre(party);
			Game entry = new Game().attack(10865, "Sotetseg").theatre(party);
			normal.bar = entry.bar = 50;
			assertTrue(normal.killTicks(whip, player) > 0);
			assertEquals("a party of " + party, party == 5, entry.killTicks(whip, player) > 0);
			assertEquals(party < 4 ? 1500 : party == 4 ? 1750 : 2000, normal.healthNow());
			assertEquals("a party of " + party, party == 5 ? 1120 : 0, entry.healthNow());
		}
	}

	/** What was right before and stays so. */
	@Test
	public void theSwitchIsAskedForPieceByPiece()
	{
		Game g = graardor().wear("Scythe of Vitur").wear(RANGED).carry(MELEE);
		assertEquals(list(MELEE), g.left());
		double all = g.gain();
		assertTrue("the whole switch is worth a lot: " + all, all > 50);
		g = graardor().wear("Scythe of Vitur").wear(MELEE).carry(RANGED);
		assertEquals(NOTHING, g.left());
		// the crystal armour with a crystal bow, the Inquisitor's on crush
		String[] crystal = {"Crystal helm", "Crystal body", "Crystal legs"};
		assertEquals(list(crystal), graardor().wear("Bow of Faerdhinen").wear(RANGED).carry(crystal).left());
		assertEquals(NOTHING, graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).carry(crystal).left());
		String[] inquisitor = {"Inquisitor's great helm", "Inquisitor's hauberk", "Inquisitor's plateskirt"};
		assertEquals(list(inquisitor), graardor().style(0).wear("Inquisitor's mace").wear(MELEE).carry(inquisitor).left());
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).carry(inquisitor).left());
		// a teleport ring, the ammunition, another weapon; the Amulet of blood fury, worn to heal; the Lightbearer
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).bare("Ultor ring").carry("Ring of dueling", "Dragon arrow",
			"Osmumten's fang").left());
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).wear("Amulet of blood fury").carry("Amulet of rancour").left());
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).wear("Lightbearer").carry("Ultor ring").left());
		// a blessing into the slot a melee weapon leaves free
		assertEquals(list("Rada's blessing 4"), graardor().wear("Scythe of Vitur").wear(MELEE).carry("Rada's blessing 4").left());
		assertEquals(NOTHING, graardor().wear("Twisted bow").wear(RANGED).carry("Rada's blessing 4").left());
		// a worn piece that does less than an empty slot is asked off, and that is worth something
		g = graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).wear("Torva platebody");
		assertEquals(NOTHING, g.left());
		assertEquals(list("Torva platebody"), g.off());
		assertTrue(g.gain() > 0);
		g.takeOffPieces = false;
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.off());
		assertTrue(Double.isNaN(g.gain()));
	}

	@Test
	public void theSlayerHelmetOnATaskOnly()
	{
		Game g = abyssalDemon().wear("Scythe of Vitur").wear(MELEE).carry("Slayer helmet (i)");
		assertEquals("no task", NOTHING, g.left());
		assertEquals(list("Slayer helmet (i)"), g.task("Abyssal demons").left());
		assertEquals("another task", NOTHING, g.task("Hellhounds").left());
		// worn on the task, it stays
		assertEquals(NOTHING, abyssalDemon().task("Abyssal demons").wear("Scythe of Vitur").wear(MELEE).wear("Slayer helmet (i)")
			.carry("Torva full helm").left());
		// the Salve amulet on the undead, and not with the helmet
		assertEquals("one of the two, never none", list("Salve amulet(ei)"), vorkath().task("Blue dragons")
			.wear("Twisted bow", "Dragon arrow").wear(RANGED).carry("Salve amulet(ei)", "Slayer helmet (i)").left());
		assertEquals("not undead", NOTHING, graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).carry("Salve amulet(ei)").left());
	}

	/** A Salve amulet and a Slayer helmet do not add up: with the amulet at work, the helmet is a helmet like any other. */
	@Test
	public void theSlayerHelmetWhereASalveAmuletWorks()
	{
		assertEquals(list("Torva full helm"), vorkath().task("Blue dragons").wear("Scythe of Vitur").wear(MELEE)
			.wear("Salve amulet(ei)", "Slayer helmet (i)").carry("Torva full helm").left());
		assertEquals(list("Masori mask (f)"), vorkath().task("Blue dragons").wear("Twisted bow", "Dragon arrow").wear(RANGED)
			.wear("Salve amulet(ei)", "Slayer helmet (i)").carry("Masori mask (f)").left());
		// still to be put on, the amulet takes the helmet's place too
		assertEquals(list("Torva full helm", "Salve amulet(ei)"), vorkath().task("Blue dragons").wear("Scythe of Vitur").wear(MELEE)
			.wear("Slayer helmet (i)").bare("Amulet of rancour").carry("Torva full helm", "Salve amulet(ei)").left());
		// one that is not imbued does nothing for a bow
		assertEquals(NOTHING, vorkath().task("Blue dragons").wear("Twisted bow", "Dragon arrow").wear(RANGED)
			.wear("Salve amulet(e)", "Slayer helmet (i)").carry("Masori mask (f)").left());
		// and none against a monster that is not undead
		assertEquals(NOTHING, abyssalDemon().task("Abyssal demons").wear("Scythe of Vitur").wear(MELEE)
			.wear("Salve amulet(ei)", "Slayer helmet (i)").carry("Torva full helm").left());
		// also with no figure to tell by, the darts not being known
		assertEquals(NOTHING, abyssalDemon().task("Abyssal demons").wear("Toxic blowpipe").wear(RANGED).wear("Slayer helmet (i)")
			.carry("Masori mask (f)", "Salve amulet(ei)").left());
	}

	/** Its effect is on the revenants alone (OSRS Wiki, Amulet of avarice). */
	@Test
	public void theAmuletOfAvariceStaysOnAgainstTheRevenantsOnly()
	{
		assertEquals(list("Amulet of rancour"), graardor().wear("Scythe of Vitur").wear(MELEE).wear("Amulet of avarice")
			.carry("Amulet of rancour").left());
		assertEquals(list("Necklace of anguish"), graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).wear("Amulet of avarice")
			.carry("Necklace of anguish").left());
		Game g = new Game().style(1).attack(7940, "Revenant dragon").wear("Twisted bow", "Dragon arrow").wear(RANGED)
			.wear("Amulet of avarice").carry("Necklace of anguish");
		assertEquals(NOTHING, g.left());
		// nor between two of them, with "Only while fighting" off
		g.onlyInCombat = false;
		g.target = null;
		g.tick += 200;
		for (int i = 0; i < 200; i++)
		{
			assertEquals(NOTHING, g.left());
		}
	}

	/** The percentage of the notice on the next tick, to a tenth of a point of the OSRS Wiki calculator's. */
	private static void percentage(double calculator, Game g)
	{
		assertFalse("nothing asked", g.left().isEmpty());
		assertEquals(calculator, g.gain(), 0.1);
	}

	/**
	 * The Dawnbringer never misses in Verzik's first phase, whose shield does not limit it, and the rat bone weapons deal 10
	 * more on each max hit.
	 */
	@Test
	public void theDawnbringersAndTheRatBoneWeaponsPercentages()
	{
		Game g = new Game().attack(8370, "Verzik Vitur").wear("Dawnbringer").wear(MELEE).bare("Ultor ring").carry(MAGIC);
		percentage(19.7, g);
		g.prayers.add(Prayer.AUGURY);
		percentage(18.5, g);
		percentage(17.4, new Game().attack(7222, "Scurrius").wear("Bone mace", "Fighter torso")
			.carry("Dragon boots", "Barrows gloves", "Amulet of fury"));
		g = new Game().attack(7222, "Scurrius").wear("Bone mace").wear(MELEE).bare("Torva platebody", "Primordial boots", "Ultor ring")
			.carry("Torva platebody", "Primordial boots");
		g.prayers.add(Prayer.PIETY);
		percentage(4.7, g);
		percentage(9.8, new Game().style(1).attack(7222, "Scurrius").wear("Bone shortbow", "Amethyst arrow").wear(RANGED)
			.bare("Masori body (f)", "Necklace of anguish").carry("Masori body (f)", "Necklace of anguish"));
		percentage(45.5, new Game().attack(7222, "Scurrius").wear("Bone staff").carry(MAGIC));
		// the prayer's percentage goes by the same figures: Augury adds damage alone where every hit lands
		g = new Game().attack(8370, "Verzik Vitur").wear("Dawnbringer").wear(MAGIC);
		g.next();
		assertTrue("Augury with the Dawnbringer in the first phase: " + g.prayerGain(), g.prayerGain() > 0 && g.prayerGain() < 8);
	}

	/** A Check on the blowpipe worn, whose item the game does not give, is of the one in hand. */
	@Test
	public void theDartsOfABlowpipeCheckedWhileWorn()
	{
		Game g = graardor().wear("Camphor blowpipe").carry("Rosewood blowpipe");
		g.checks(-1);
		g.chat("Darts: Adamant dart x 500.");
		assertEquals((Integer) 810, g.darts().get("camphor"));
		assertEquals(null, g.darts().get("rosewood"));
		// one in the inventory is still its own
		g.checks(Game.id("Rosewood blowpipe"));
		g.chat("Darts: Dragon dart x 20.");
		assertEquals((Integer) 11230, g.darts().get("rosewood"));
		assertEquals((Integer) 810, g.darts().get("camphor"));
		// a Check of another item worn changes nothing
		g.wear("Scythe of Vitur");
		g.checks(-1);
		g.chat("Darts: Adamant dart x 20.");
		assertEquals((Integer) 810, g.darts().get("rosewood"));
	}

	/** RuneLite has the bonuses of the pieces the game does not let the player wear: broken, damaged or out of charges. */
	@Test
	public void aBrokenPieceCannotBePutOn()
	{
		Game g = graardor().wear("Scythe of Vitur").wear(MELEE).wear("Neitiznot faceguard", "Bandos chestplate", "Bandos tassets")
			.bare("Infernal cape");
		g.carryLike(26376, "Torva full helm (damaged)", "Torva full helm");
		g.carryLike(26378, "Torva platebody (damaged)", "Torva platebody");
		g.carryLike(26380, "Torva platelegs (damaged)", "Torva platelegs");
		g.carryLike(99010, "Infernal cape (broken)", "Infernal cape");
		g.carryLike(99011, "Infernal cape (l)(mangled)", "Infernal cape");
		assertEquals(NOTHING, g.left());
		assertEquals(list("Torva platebody"), g.carry("Torva platebody").left());
		// nor is it a part of a set
		g = graardor().wear("Dharok's greataxe").carry("Dharok's helm", "Dharok's platebody").carryLike(99012, "Dharok's platelegs 0",
			"Dharok's platelegs").wear(TORVA);
		assertEquals(NOTHING, g.left());
		// a weapon out of charges is held all the same: the pieces that go with it are asked for
		g = graardor().carry("Torva platebody");
		g.add(99013, "Arclight (inactive)", ItemEquipmentStats.builder().slot(SwitchSet.WEAPON).aspeed(4).aslash(10).build(), true);
		g.next();
		assertEquals("of the weapon in hand", "Arclight (inactive)", g.name(g.worn[SwitchSet.WEAPON]));
	}

	/**
	 * What Karil's, Torag's and Ahrim's sets do (OSRS Wiki, each brother's equipment) adds no damage to a monster: with their
	 * own weapon in hand too, their pieces are pieces like any other. With the Amulet of the damned Karil's and Ahrim's do.
	 */
	@Test
	public void theBarrowsSetsThatAddNoDamage()
	{
		String[] karil = {"Karil's coif", "Karil's leathertop", "Karil's leatherskirt"};
		String[] torag = {"Torag's helm", "Torag's platebody", "Torag's platelegs"};
		String[] ahrim = {"Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt"};
		assertEquals(NOTHING, graardor().wear("Karil's crossbow", "Bolt rack").wear(RANGED).carry(karil).left());
		assertEquals(NOTHING, graardor().wear("Torag's hammers").wear(MELEE).carry(torag).left());
		assertEquals(NOTHING, graardor().wear("Ahrim's staff").wear(MAGIC).carry(ahrim).left());
		// worn, they are the forgotten ones
		assertEquals(list(MASORI), graardor().wear("Karil's crossbow", "Bolt rack").wear(karil).carry(MASORI).left());
		assertEquals(list(TORVA), graardor().wear("Torag's hammers").wear(torag).carry(TORVA).left());
		assertEquals(list(ANCESTRAL), graardor().wear("Ahrim's staff").wear(ahrim).carry(ANCESTRAL).left());
		// with the amulet they are whole sets worn, and stay on
		assertEquals(NOTHING, graardor().wear("Karil's crossbow", "Bolt rack", "Amulet of the Damned").wear(karil).carry(MASORI).left());
		assertEquals(NOTHING, graardor().wear("Ahrim's staff", "Amulet of the Damned").wear(ahrim).carry(ANCESTRAL).left());
		assertEquals("Torag's still adds none", list("Torva full helm", "Torva platebody", "Torva platelegs", "Amulet of rancour"),
			graardor().wear("Torag's hammers", "Amulet of the Damned").wear(torag).carry(TORVA).carry("Amulet of rancour").left());
	}

	/** Worn for more than the damage it adds now: with its own weapon in hand it is what that weapon was taken out for. */
	@Test
	public void guthansAndDharoksSetsWithTheirOwnWeapon()
	{
		String[] guthan = {"Guthan's helm", "Guthan's platebody", "Guthan's chainskirt"};
		assertEquals(list(guthan), graardor().wear("Guthan's warspear").wear(MELEE).carry(guthan).left());
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).carry(guthan).carry("Guthan's warspear").left());
		String[] dharok = {"Dharok's helm", "Dharok's platebody", "Dharok's platelegs"};
		Game g = graardor().wear("Dharok's greataxe").wear(MELEE).carry(dharok);
		assertEquals("at full hitpoints", list(dharok), g.left());
		g.hitpoints = 20;
		assertEquals(list(dharok), g.left());
		assertTrue("" + g.gain(), g.gain() > 20);
	}

	/** Verac's set hits through the Defence: its whole set is asked for, and the figures do not count what it adds. */
	@Test
	public void aSetTheFiguresDoNotCountHasNoPercentage()
	{
		noPercentage(graardor().wear("Verac's flail").wear(MELEE).bare("Primordial boots").carry("Verac's helm", "Verac's brassard",
			"Verac's plateskirt", "Primordial boots"), "Verac's helm", "Verac's brassard", "Verac's plateskirt", "Primordial boots");
		// without one of them it is no set, and the rest has a figure
		Game g = graardor().wear("Verac's flail").wear(MELEE).bare("Primordial boots").carry("Verac's helm", "Verac's brassard",
			"Primordial boots");
		assertEquals(list("Primordial boots"), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);
		// nor has the prayer one, with the set on
		g = graardor().wear("Verac's flail", "Verac's helm", "Verac's brassard", "Verac's plateskirt");
		g.next();
		assertTrue("" + g.prayerGain(), Double.isNaN(g.prayerGain()));
	}

	/** Left on for another weapon, a piece worn for its effect is a piece like any other. */
	@Test
	public void anEffectTheWeaponDoesNotUseKeepsNothingOn()
	{
		String[] melee = {"Torva full helm", "Torva platebody", "Torva platelegs", "Ferocious gloves"};
		assertEquals("the ranged Void with a melee weapon", list(melee),
			graardor().wear("Scythe of Vitur").wear(RANGED_VOID).carry(melee).left());
		assertEquals("the Blood Moon set with a bow", list(MASORI),
			graardor().wear("Twisted bow", "Dragon arrow").wear(BLOOD_MOON).carry(MASORI).left());
		// a Slayer helmet or a Salve amulet that is not imbued helps melee only
		assertEquals(list("Masori mask (f)"), abyssalDemon().task("Abyssal demons").wear("Twisted bow", "Dragon arrow").wear(RANGED)
			.wear("Slayer helmet").carry("Masori mask (f)").left());
		assertEquals(NOTHING, abyssalDemon().task("Abyssal demons").wear("Scythe of Vitur").wear(MELEE).wear("Slayer helmet")
			.carry("Torva full helm").left());
		assertEquals(list("Necklace of anguish"), vorkath().wear("Twisted bow", "Dragon arrow").wear(RANGED).wear("Salve amulet(e)")
			.carry("Necklace of anguish").left());
		assertEquals(NOTHING, vorkath().wear("Scythe of Vitur").wear(MELEE).wear("Salve amulet(e)").carry("Amulet of rancour").left());
		// the Amulet of the damned, with a whole Barrows set in use only
		assertEquals(NOTHING, graardor().wear("Dharok's greataxe", "Dharok's helm", "Dharok's platebody", "Dharok's platelegs",
			"Amulet of the Damned").carry("Amulet of rancour").left());
		assertEquals(list("Amulet of rancour"), graardor().wear("Scythe of Vitur", "Amulet of the Damned").carry("Amulet of rancour")
			.left());
	}

	@Test
	public void theWholeVoidSetIsAskedForAndStaysOn()
	{
		assertEquals(list(RANGED_VOID), graardor().wear("Twisted bow", "Dragon arrow", "Ava's assembler", "Necklace of anguish",
			"Pegasian boots", "Torva full helm", "Torva platebody", "Torva platelegs", "Ferocious gloves").carry(RANGED_VOID).left());
		// worn, it is not taken apart for better single pieces
		assertEquals(NOTHING, graardor().wear("Twisted bow", "Dragon arrow", "Necklace of anguish").wear(RANGED_VOID).carry(MASORI)
			.carry("Zaryte vambraces").left());
		// without its helm it is no set
		assertEquals(NOTHING, graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).carry("Elite void top", "Elite void robe",
			"Void knight gloves").left());
	}

	@Test
	public void obsidianArmourWithATzhaarWeapon()
	{
		String[] obsidian = {"Obsidian helmet", "Obsidian platebody", "Obsidian platelegs"};
		// worn, it stays on, but the necklace gives way to an amulet that deals more
		assertEquals(list("Amulet of rancour"), graardor().wear("Toktz-xil-ak", "Berserker necklace").wear(obsidian).carry(TORVA)
			.carry("Amulet of rancour").left());
		// carried, the set and the necklace are asked for
		Game g = graardor().wear("Toktz-xil-ak").carry(obsidian).carry("Berserker necklace");
		assertEquals(list("Obsidian helmet", "Obsidian platebody", "Obsidian platelegs", "Berserker necklace"), g.left());
		// but not over an amulet that deals more (the OSRS Wiki calculator: 1.05 a second with the rancour, 0.87 without)
		assertEquals(list(obsidian), g.wear("Amulet of rancour").left());
		// with a piece missing it is no set, worn or carried
		assertEquals(NOTHING, graardor().wear("Toktz-xil-ak").wear(TORVA).carry("Obsidian helmet", "Obsidian platebody").left());
		assertEquals(list(TORVA), graardor().wear("Toktz-xil-ak").wear("Obsidian helmet", "Obsidian platebody").carry(TORVA).left());
		// with another weapon neither does anything
		assertEquals(list("Torva full helm", "Torva platebody", "Torva platelegs", "Amulet of rancour"), graardor()
			.wear("Scythe of Vitur", "Berserker necklace").wear(obsidian).carry(TORVA).carry("Amulet of rancour").left());
	}

	@Test
	public void aMoonsSetIsAskedForWithItsOwnWeapon()
	{
		Game g = abyssalDemon().wear("Dual macuahuitl").wear(MELEE).carry(BLOOD_MOON);
		assertEquals(list(BLOOD_MOON), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);
		assertEquals("worn, it stays on", NOTHING, graardor().wear("Dual macuahuitl").wear(MELEE).wear(BLOOD_MOON)
			.carry("Torva full helm", "Torva platebody").left());
		assertEquals("with another weapon", NOTHING, abyssalDemon().wear("Scythe of Vitur").wear(MELEE).carry(BLOOD_MOON).left());
		g = abyssalDemon().wear("Dual macuahuitl").wear(MELEE).carry("Blood Moon helm", "Blood Moon chestplate");
		assertEquals("not whole", NOTHING, g.left());
		g.add(99008, "Blood Moon tassets (broken)", ItemEquipmentStats.builder().slot(7).build(), false);
		assertEquals("one of them broken", NOTHING, g.left());
		g = graardor().wear("Dual macuahuitl").wear(MELEE).wear("Blood Moon helm", "Blood Moon chestplate")
			.carry("Torva full helm", "Torva platebody");
		g.add(99009, "Blood Moon tassets (broken)", ItemEquipmentStats.builder().slot(7).build(), true);
		assertEquals("a piece that broke while worn still counts", NOTHING, g.left());
		String[] eclipse = {"Eclipse Moon helm", "Eclipse Moon chestplate", "Eclipse Moon tassets"};
		assertEquals(list(eclipse), graardor().wear("Eclipse atlatl").wear(RANGED).carry(eclipse).left());
	}

	/** Worn, it is not an empty slot: nothing is asked for in its place, and what it adds is not known. */
	@Test
	public void aWornItemNothingIsKnownOfKeepsItsSlot()
	{
		Game g = graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).bare("Pegasian boots")
			.carry("Pegasian boots", "Masori body (f)");
		g.next();
		assertTrue(g.gain() > 0);
		noPercentage(g.wearUnknown(99006, "Body of tomorrow", 4), "Pegasian boots");
		assertTrue("nor for the prayer", Double.isNaN(g.prayerGain()));
		// nor is its slot's piece of a set the rest of it is asked for
		g = graardor().wear("Twisted bow", "Dragon arrow").carry(RANGED_VOID);
		assertEquals(4, g.left().size());
		assertEquals(NOTHING, g.wearUnknown(99006, "Body of tomorrow", 4).left());
	}

	/** The vampyre flails are staves by their type, and held for their melee styles. */
	@Test
	public void theVampyreFlailsAreMeleeWeapons()
	{
		for (String flail : new String[]{"Ivandis flail", "Blisterwood flail", "Rod of Ivandis (10)"})
		{
			Game g = new Game().style(1).attack(4427, "Vampyre Juvinate").wear(flail, "Torva full helm", "Torva platebody")
				.carry("Occult necklace", "Ancestral robe bottom", "Torva platelegs");
			assertEquals(flail, list("Torva platelegs"), g.left());
			assertTrue(flail + " " + g.gain(), g.gain() > 0);
			// nor is the melee prayer the wrong one
			g.prayers.add(Prayer.PIETY);
			for (int i = 0; i < 10; i++)
			{
				g.next();
				assertEquals(flail, null, g.plugin.prayerNotice());
			}
		}
		// nor does a flail use the tome of the spell last set on autocast
		Game g = graardor().wear("Blisterwood flail", "Tome of Fire").carry("Avernic defender");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 51);
		assertEquals(list("Avernic defender"), g.left());
		// any other staff is held for its magic, whatever style is on
		assertEquals(list("Occult necklace"), graardor().wear("Kodai wand").carry("Occult necklace", "Torva platelegs").left());
	}

	/** With a spell on autocast they are staves like any other (OSRS Wiki, a page each: they can autocast). */
	@Test
	public void theVampyreStavesCastSpellsToo()
	{
		String[] robes = {"Occult necklace", "Ancestral robe top", "Ancestral robe bottom"};
		for (String staff : new String[]{"Rod of Ivandis (10)", "Ivandis flail", "Blisterwood flail"})
		{
			Game g = new Game().style(4).attack(4427, "Vampyre Juvinate").wear(staff).carry(robes).carry("Torva platelegs");
			g.varbits.put(VarbitID.AUTOCAST_SPELL, 16);
			assertEquals(staff, list(robes), g.left());
			assertTrue(staff + " " + g.gain(), g.gain() > 0);
		}
	}

	/** The Eclipse atlatl and the Hunter's spear aim by the ranged bonus and hit by the melee strength bonus. */
	@Test
	public void theRangedWeaponsThatHitByStrength()
	{
		for (String weapon : new String[]{"Eclipse atlatl", "Hunter's spear"})
		{
			// over the anguish: 10 of accuracy and 8 of strength, against 15 and none; there is no formula for it here
			noPercentage(graardor().wear(weapon, "Necklace of anguish").carry("Amulet of fury"), "Amulet of fury");
			assertEquals(weapon, NOTHING, graardor().wear(weapon, "Amulet of fury").carry("Necklace of anguish").left());
			// the Slayer helmet that is not imbued stays on
			assertEquals(weapon, NOTHING, abyssalDemon().task("Abyssal demons").wear(weapon, "Slayer helmet").carry("Masori mask (f)")
				.left());
			// nor for the prayer
			Game g = graardor().wear(weapon);
			g.next();
			assertTrue(weapon + " " + g.prayerGain(), Double.isNaN(g.prayerGain()));
		}
	}

	/**
	 * The atlatl uses the melee bonuses of the Slayer helmet and of the Salve amulets (OSRS Wiki, Eclipse atlatl): the ones
	 * that are not imbued are asked for too. Of the Hunter's spear its page does not say it. No other ranged weapon does.
	 */
	@Test
	public void theHelmetAndTheAmuletNotImbuedWithTheAtlatl()
	{
		for (String weapon : new String[]{"Eclipse atlatl", "Hunter's spear", "Twisted bow"})
		{
			boolean atlatl = weapon.equals("Eclipse atlatl");
			assertEquals(weapon, atlatl ? list("Slayer helmet") : NOTHING, abyssalDemon().task("Abyssal demons")
				.wear(weapon, "Masori mask (f)").carry("Slayer helmet").left());
			assertEquals(weapon, atlatl ? list("Salve amulet(e)") : NOTHING, vorkath().wear(weapon, "Necklace of anguish")
				.carry("Salve amulet(e)").left());
			// against a monster that is not undead it is an amulet like any other, and worth nothing
			assertEquals(weapon, NOTHING, graardor().wear(weapon, "Necklace of anguish").carry("Salve amulet(e)").left());
		}
	}

	@Test
	public void aPieceInNotesCannotBePutOn()
	{
		Game g = graardor().wear("Scythe of Vitur").wear(MELEE).bare("Primordial boots").carryNoted(99005, "Primordial boots");
		assertEquals(NOTHING, g.left());
		assertEquals(list("Primordial boots"), g.carry("Primordial boots").left());
		assertEquals("what the inventory marks", Game.id("Primordial boots"), g.plugin.pieceOf(Game.id("Primordial boots")));
		assertEquals("the notes are not marked", -1, g.plugin.pieceOf(99005));
		// a note is no part of a set, no weapon to point at and no bolts to put on
		assertEquals(NOTHING, graardor().wear("Dharok's greataxe").wear(TORVA).carry("Dharok's helm", "Dharok's platebody")
			.carryNoted(99005, "Dharok's platelegs").left());
		g = graardor().wear("Abyssal whip").wear(MELEE).carryNoted(99005, "Scythe of Vitur");
		g.weaponNotice = true;
		for (int i = 0; i < 10; i++)
		{
			g.next();
		}
		assertEquals(null, g.plugin.weaponAdvice());
		g = graardor().wear("Abyssal whip").wear(MELEE).carry("Scythe of Vitur");
		g.weaponNotice = true;
		for (int i = 0; i < 10; i++)
		{
			g.next();
		}
		assertEquals(Game.id("Scythe of Vitur"), g.plugin.weaponAdvice().itemId);
	}

	@Test
	public void quietWithNoWeaponInHand()
	{
		Game g = graardor().carry(MELEE).carry("Scythe of Vitur").wear("Twisted buckler");
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.off());
		g.onlyInCombat = false;
		assertEquals(NOTHING, g.left());
		assertEquals(MELEE.length, g.equip("Scythe of Vitur").left().size());
	}

	@Test
	public void aBlowpipeWithItsDartsNotKnownStillHasItsPieces()
	{
		Game g = graardor().wear("Toxic blowpipe").carry(RANGED);
		noPercentage(g, RANGED);
		assertTrue("nor for the prayer", Double.isNaN(g.prayerGain()));
		// after a Check they are
		g.chat("Darts: Dragon dart x 1,234. Scales: 16,383 (100.0%).");
		assertEquals(list(RANGED), g.left());
		assertTrue("" + g.gain(), g.gain() > 10);
		assertTrue("" + g.prayerGain(), g.prayerGain() > 10);
	}

	@Test
	public void onlyAMonsterIsAFight()
	{
		Game g = new Game().style(1).wear("Scythe of Vitur").carry(MELEE);
		assertEquals("nothing fought", NOTHING, g.left());
		assertEquals("a pet", NOTHING, g.attack(GRAARDOR, "General Graardor", "Attack", true).left());
		assertEquals("a banker", NOTHING, g.attack(99997, "Someone at a bank", "Bank", false).left());
		// a monster the table does not have yet: the pieces, without a figure
		noPercentage(g.attack(99999, "Horror of tomorrow"), MELEE);
		// it is remembered as any other, for a minute, and let go with the next one attacked
		g.target = null;
		for (int i = 0; i < 100; i++)
		{
			assertEquals("tick " + i, list(MELEE), g.left());
		}
		assertEquals("a minute later", NOTHING, g.left());
		assertEquals("met again", list(MELEE), g.attack(99999, "Horror of tomorrow").left());
		// an id the table does not have, of a monster it has
		assertEquals(list(MELEE), g.attack(99998, "General Graardor").left());
		assertTrue("" + g.gain(), g.gain() > 0);
		// with "Only while fighting" off, anywhere
		g = new Game().style(1).wear("Scythe of Vitur").carry(MELEE);
		g.onlyInCombat = false;
		assertEquals(list(MELEE), g.left());
	}
}
