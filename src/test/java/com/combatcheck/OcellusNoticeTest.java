/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Skill;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/**
 * The weapon, the bolt and the attack style notices on Ocellus's third phase point at the same thing in the air, on the ground and in the last
 * quadrant ({@link OcellusLastPhase#moments}): no notice tells of either. The items are the calculator's (ocellus_items.tsv).
 */
public class OcellusNoticeTest
{
	private interface Answer
	{
		Object to(String method, Object[] args);
	}

	private static final Object NONE = new Object();
	private static final String NOTHING = "nothing";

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
			if (a != NONE)
			{
				return a;
			}
			Class<?> back = method.getReturnType();
			return back == int.class ? (Object) 0 : back == boolean.class ? (Object) false : back == long.class ? (Object) 0L
				: back == double.class ? (Object) 0.0 : back == short.class ? (Object) (short) 0 : null;
		}));
	}

	private static Field field(Class<?> c, String name) throws ReflectiveOperationException
	{
		Field f = c.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	private final CombatCheckPlugin plugin = new CombatCheckPlugin();
	private final StyleData data;
	private final Map<Integer, String> names = new HashMap<>();
	private final Map<String, Integer> ids = new HashMap<>();
	private final Map<Integer, ItemStats> stats = new HashMap<>();
	private final Map<String, Object> monster = new HashMap<>();
	private Item[] worn;
	private Item[] bag;
	private int tick = 1000;
	private boolean rigour = true;
	private int health = 4000;
	private NPC npc;

	public OcellusNoticeTest() throws IOException, ReflectiveOperationException
	{
		data = new StyleData();
		try (BufferedReader r = new BufferedReader(new InputStreamReader(
			getClass().getResourceAsStream("ocellus_items.tsv"), StandardCharsets.UTF_8)))
		{
			for (String line; (line = r.readLine()) != null; )
			{
				String[] c = line.split("\t", -1);
				int id = Integer.parseInt(c[0]);
				names.put(id, c[1]);
				ids.put(c[1], id);
				ItemEquipmentStats e = ItemEquipmentStats.builder().slot(Integer.parseInt(c[2])).isTwoHanded("1".equals(c[3]))
					.astab(i(c[4])).aslash(i(c[5])).acrush(i(c[6])).amagic(i(c[7])).arange(i(c[8]))
					.dstab(i(c[9])).dslash(i(c[10])).dcrush(i(c[11])).dmagic(i(c[12])).drange(i(c[13]))
					.str(i(c[14])).rstr(i(c[15])).mdmg(Float.parseFloat(c[16])).prayer(i(c[17])).aspeed(i(c[18])).build();
				stats.put(id, new ItemStats(true, 1, 0, e));
			}
		}
		Client client = fake(Client.class, (m, a) ->
		{
			switch (m)
			{
				case "getTickCount":
					return tick;
				case "getItemDefinition":
				{
					int id = (Integer) a[0];
					return fake(ItemComposition.class, (n, b) -> n.equals("getName") ? names.getOrDefault(id, "null")
						: n.equals("getNote") || n.equals("getPlaceholderTemplateId") || n.equals("getLinkedNoteId") ? (Object) (-1)
						: n.equals("getId") ? (Object) id : n.equals("isMembers") ? (Object) true : NONE);
				}
				case "getItemContainer":
					if (a[0] instanceof Integer && (Integer) a[0] == InventoryID.INV)
					{
						return container(() -> bag);
					}
					if (a[0] instanceof Integer && (Integer) a[0] == InventoryID.WORN)
					{
						return container(() -> worn);
					}
					return null;
				case "getBoostedSkillLevel":
					return a[0] == Skill.HITPOINTS ? 99 : 112;
				case "getRealSkillLevel":
					return 99;
				case "isPrayerActive":
					return rigour && a[0] == net.runelite.api.Prayer.RIGOUR;
				case "getVarpValue":
					return health > 0 && (Integer) a[0] == net.runelite.api.gameval.VarPlayerID.HPBAR_HUD_NPC ? 16677 : 0;
				case "getVarbitValue":
				{
					int v = (Integer) a[0];
					return v == net.runelite.api.gameval.VarbitID.HPBAR_HUD_BASEHP && health > 0 ? 5250
						: v == net.runelite.api.gameval.VarbitID.HPBAR_HUD_HP ? health
						: v == net.runelite.api.gameval.VarbitID.KANDARIN_DIARY_HARD_COMPLETE ? 1 : 0;
				}
				default:
					return NONE;
			}
		});
		Class<?> unsafe = Class.forName("sun.misc.Unsafe");
		Object u = field(unsafe, "theUnsafe").get(null);
		ItemManager items = (ItemManager) unsafe.getMethod("allocateInstance", Class.class).invoke(u, ItemManager.class);
		field(ItemManager.class, "client").set(items, client);
		field(ItemManager.class, "itemStats").set(items, stats);
		field(CombatCheckPlugin.class, "client").set(plugin, client);
		field(CombatCheckPlugin.class, "itemManager").set(plugin, items);
		field(CombatCheckPlugin.class, "config").set(plugin, new CombatCheckConfig()
		{
		});
		field(CombatCheckPlugin.class, "data").set(plugin, data);
		npc = fake(NPC.class, (m, a) -> monster.getOrDefault(m, NONE));
		monster.put("getId", 16677);
		monster.put("getName", "Ocellus");
		monster.put("getIndex", 7);
		field(CombatCheckPlugin.class, "targetNpc").set(plugin, npc);
		field(CombatCheckPlugin.class, "targetId").set(plugin, 16677);
		field(CombatCheckPlugin.class, "targetRow").set(plugin, data.monster(16677));
	}

	private static int i(String s)
	{
		return Integer.parseInt(s);
	}

	private static ItemContainer container(java.util.function.Supplier<Item[]> items)
	{
		return fake(ItemContainer.class, (m, a) ->
		{
			if (m.equals("getItems"))
			{
				return items.get();
			}
			if (m.equals("getItem"))
			{
				int slot = (Integer) a[0];
				return slot < items.get().length ? items.get()[slot] : null;
			}
			return NONE;
		});
	}

	private void wear(String... what)
	{
		worn = new Item[14];
		Arrays.fill(worn, new Item(-1, 0));
		for (String n : what)
		{
			int id = ids.get(n);
			worn[stats.get(id).getEquipment().getSlot()] = new Item(id, 1);
		}
	}

	private void carry(String... what)
	{
		bag = new Item[28];
		Arrays.fill(bag, new Item(-1, 0));
		for (int k = 0; k < what.length; k++)
		{
			bag[k] = new Item(ids.get(what[k]), 1);
		}
	}

	private static Method method(String name, Class<?>... types) throws ReflectiveOperationException
	{
		Method m = CombatCheckPlugin.class.getDeclaredMethod(name, types);
		m.setAccessible(true);
		return m;
	}

	/** What the weapon notice would say now, by the plugin's own method. */
	private String notice() throws ReflectiveOperationException
	{
		ItemContainer w = container(() -> worn);
		int weapon = worn[SwitchSet.WEAPON].getId();
		Object context = method("contextFor", int.class, String.class, String.class, ItemContainer.class)
			.invoke(plugin, weapon, StyleCalc.RANGED, null, w);
		field(CombatCheckPlugin.class, "context").set(plugin, context);
		SwitchSet.Piece[] on = (SwitchSet.Piece[]) method("pieces", ItemContainer.class).invoke(plugin, w);
		@SuppressWarnings("unchecked")
		List<SwitchSet.Piece> carried = (List<SwitchSet.Piece>) method("inventoryPieces").invoke(plugin);
		SwitchSet.Piece[] done = SwitchSet.after(StyleCalc.RANGED, null, on, carried);
		try
		{
			boolean same = CombatCheckPlugin.changesForm("Ocellus");
			CombatCheckPlugin.WeaponAdvice a = (CombatCheckPlugin.WeaponAdvice) method("betterWeapon", StyleData.Monster.class,
				ItemContainer.class, int.class, SwitchSet.Piece[].class, SwitchSet.Piece[].class, boolean.class)
				.invoke(plugin, data.monster(16677), w, weapon, on, done, same);
			return a == null ? NOTHING : names.get(a.itemId) + (a.alsoItemId > 0 ? " + " + names.get(a.alsoItemId) : "");
		}
		catch (InvocationTargetException e)
		{
			throw new AssertionError(e.getCause());
		}
	}

	private void drained(SpecialWeapon weapon, int hit) throws ReflectiveOperationException
	{
		((DrainTracker) field(CombatCheckPlugin.class, "drains").get(plugin)).add(7, npc, weapon, hit, false, tick);
	}

	private interface Notice
	{
		String now() throws ReflectiveOperationException;
	}

	/** The notice on the ground; the same in the air, once he lands and in the last quadrant. */
	private String through(String label, Notice notice) throws ReflectiveOperationException
	{
		String ground = notice.now();
		tick += 10;
		plugin.onOverheadTextChanged(new OverheadTextChanged(npc, "Untether..."));
		assertEquals(label + ", in the air", ground, notice.now());
		tick += 29;
		monster.put("getAnimation", 14861);
		AnimationChanged e = new AnimationChanged();
		e.setActor(npc);
		plugin.onAnimationChanged(e);
		assertEquals(label + ", landed", ground, notice.now());
		tick += 10;
		plugin.onOverheadTextChanged(new OverheadTextChanged(npc, "End..."));
		assertEquals(label + ", in the last quadrant", ground, notice.now());
		return ground;
	}

	private void again() throws ReflectiveOperationException
	{
		((OcellusLastPhase) field(CombatCheckPlugin.class, "ocellusLast").get(plugin)).clear();
		((DrainTracker) field(CombatCheckPlugin.class, "drains").get(plugin)).forget(7, npc);
		tick += 100;
	}

	@Test
	public void theNoticeAroundHisFlight() throws ReflectiveOperationException
	{
		String[] masori = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)", "Necklace of anguish", "Ava's assembler",
			"Zaryte vambraces", "Pegasian boots", "Venator ring"};
		Function<String[], String[]> with = extra ->
		{
			String[] all = Arrays.copyOf(masori, masori.length + extra.length);
			System.arraycopy(extra, 0, all, masori.length, extra.length);
			return all;
		};
		String[][] weapons = {
			{"Ascension crossbows", "Diamond ascension bolts (e)"},
			{"Zaryte crossbow", "Ruby dragon bolts (e)"},
			{"Zaryte crossbow", "Diamond dragon bolts (e)"},
			{"Armadyl crossbow", "Ruby dragon bolts (e)"},
			{"Twisted bow", "Dragon arrow"},
			{"Blazing blowpipe"},
		};
		Set<String> said = new HashSet<>();
		for (String[] held : weapons)
		{
			for (int c = 0; c <= weapons.length; c++)
			{
				// each of the others carried, then all of them at once
				String[] carried = c < weapons.length ? weapons[c] : new String[]{"Ascension crossbows",
					"Diamond ascension bolts (e)", "Zaryte crossbow", "Ruby dragon bolts (e)", "Diamond dragon bolts (e)",
					"Twisted bow", "Blazing blowpipe"};
				for (int drain : new int[]{0, 50, 100})
				{
					for (int hp : new int[]{4000, 1800, 500})
					{
						rigour = !rigour;
						health = hp;
						again();
						wear(with.apply(held));
						carry(carried);
						if (drain > 0)
						{
							drained(SpecialWeapon.BANDOS_GODSWORD, drain);
						}
						said.add(through(held[0] + " in hand, " + String.join(", ", carried) + " carried, health " + hp + ", Defence "
							+ (250 - drain) + (rigour ? ", Rigour" : ""), this::notice));
					}
				}
			}
		}
		assertTrue("a weapon better all through it is still pointed at: " + said, said.size() > 1);
	}

	/** What the bolt notice would say now, by the plugin's own method. */
	private String bolts() throws ReflectiveOperationException
	{
		ItemContainer w = container(() -> worn);
		int weapon = worn[SwitchSet.WEAPON].getId();
		field(CombatCheckPlugin.class, "context").set(plugin, method("contextFor", int.class, String.class, String.class, ItemContainer.class)
			.invoke(plugin, weapon, StyleCalc.RANGED, null, w));
		Object on = method("pieces", ItemContainer.class).invoke(plugin, w);
		Object carried = method("inventoryPieces").invoke(plugin);
		SetCalc.Target t = (SetCalc.Target) method("target", StyleData.Monster.class).invoke(plugin, data.monster(16677));
		CombatCheckPlugin.WeaponAdvice a = (CombatCheckPlugin.WeaponAdvice) method("betterBolts", SwitchSet.Piece[].class,
			java.util.List.class, int.class, SetCalc.Target.class, StyleData.Monster.class).invoke(plugin, on, carried, weapon, t,
			data.monster(16677));
		return a == null || a.worse ? NOTHING : names.get(a.itemId);
	}

	@Test
	public void theBoltsAroundHisFlight() throws ReflectiveOperationException
	{
		Set<String> said = new HashSet<>();
		String[] masori = {"Masori mask (f)", "Masori body (f)", "Masori chaps (f)", "Necklace of anguish", "Ava's assembler",
			"Zaryte vambraces", "Pegasian boots", "Venator ring", "Zaryte crossbow"};
		for (String[] k : new String[][]{{"Ruby dragon bolts (e)", "Diamond dragon bolts (e)"}, {"Diamond dragon bolts (e)", "Ruby dragon bolts (e)"}})
		{
			for (int hp : new int[]{5000, 2600, 1800, 1200, 800, 600, 400, 250})
			{
				for (int drain : new int[]{0, 100})
				{
					again();
					String[] all = Arrays.copyOf(masori, masori.length + 1);
					all[masori.length] = k[0];
					wear(all);
					carry(k[1]);
					health = hp;
					if (drain > 0)
					{
						drained(SpecialWeapon.BANDOS_GODSWORD, drain);
					}
					said.add(through(k[0] + " on, health " + hp + ", Defence " + (250 - drain), this::bolts));
				}
			}
		}
		assertTrue("bolts better all through it are still pointed at: " + said, said.size() > 1);
	}

	/** The attack style notice, its figure too, of a weapon on one of its styles. */
	private String style(int selected) throws ReflectiveOperationException
	{
		ItemContainer w = container(() -> worn);
		int weapon = worn[SwitchSet.WEAPON].getId();
		java.util.List<StyleData.Style> styles = data.styles(weapon);
		int[] index = new int[styles.size()];
		Arrays.setAll(index, i -> i);
		CombatCheckPlugin.Advice a = (CombatCheckPlugin.Advice) method("style", StyleData.Monster.class, ItemContainer.class,
			int.class, java.util.List.class, int[].class, int.class, String.class).invoke(plugin, data.monster(16677), w, weapon,
			styles, index, selected, styles.get(selected).type);
		return a == null || a.selected ? NOTHING : a.text;
	}

	@Test
	public void theStyleAroundHisFlight() throws ReflectiveOperationException
	{
		rigour = false;
		Set<String> said = new HashSet<>();
		for (String weapon : new String[]{"Osmumten's fang", "Emberlight", "Obligator"})
		{
			wear(weapon.equals("Obligator") ? new String[]{weapon} : new String[]{weapon, "Avernic defender"});
			carry();
			for (int selected = 0; selected < data.styles(ids.get(weapon)).size(); selected++)
			{
				if (!StyleCalc.melee(data.styles(ids.get(weapon)).get(selected).type))
				{
					continue;
				}
				for (int drain : new int[]{0, 50, 100})
				{
					again();
					if (drain > 0)
					{
						drained(SpecialWeapon.BANDOS_GODSWORD, drain);
					}
					final int s = selected;
					said.add(through(weapon + " on style " + s + ", Defence " + (250 - drain), () -> style(s)));
				}
			}
		}
		assertTrue("a better style is still pointed at: " + said, said.size() > 1);
	}
}
