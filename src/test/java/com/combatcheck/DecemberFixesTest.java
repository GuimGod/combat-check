/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

/**
 * The rules of December against the OSRS Wiki and the official calculator (69eb3b4): most of them on the plugin itself,
 * with a game that answers only what the rule reads.
 */
public class DecemberFixesTest
{
	private final Map<String, Object> game = new HashMap<>();
	private final Map<String, Object> monster = new HashMap<>();
	private final CombatCheckPlugin plugin = new CombatCheckPlugin();
	private final StyleData data;
	private NPC npc;

	public DecemberFixesTest() throws IOException
	{
		data = new StyleData();
	}

	/** An interface that answers from {@code answers} by the method's name, and 0, false or null for the rest. */
	private static <T> T fake(Class<T> type, Map<String, Object> answers)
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
			if (answers.containsKey(name))
			{
				return answers.get(name);
			}
			Class<?> back = method.getReturnType();
			return back == int.class ? (Object) 0 : back == boolean.class ? (Object) false : back == long.class ? (Object) 0L
				: back == double.class ? (Object) 0.0 : back == short.class ? (Object) (short) 0 : null;
		}));
	}

	private static void set(Object on, String field, Object value) throws ReflectiveOperationException
	{
		Field f = CombatCheckPlugin.class.getDeclaredField(field);
		f.setAccessible(true);
		f.set(on, value);
	}

	private static Object get(Object on, String field) throws ReflectiveOperationException
	{
		Field f = CombatCheckPlugin.class.getDeclaredField(field);
		f.setAccessible(true);
		return f.get(on);
	}

	@Before
	public void aGame() throws ReflectiveOperationException
	{
		game.put("getTickCount", 1000);
		set(plugin, "client", fake(Client.class, game));
		set(plugin, "data", data);
		npc = fake(NPC.class, monster);
	}

	/** The monster fought is this one now. */
	private void fighting(int id) throws ReflectiveOperationException
	{
		monster.put("getId", id);
		monster.put("getName", data.monster(id).name);
		monster.put("getIndex", 7);
		set(plugin, "targetNpc", npc);
		set(plugin, "targetId", id);
		set(plugin, "targetRow", data.monster(id));
	}

	private SetCalc.Target target() throws ReflectiveOperationException
	{
		Method m = CombatCheckPlugin.class.getDeclaredMethod("target", StyleData.Monster.class);
		m.setAccessible(true);
		return (SetCalc.Target) m.invoke(plugin, data.monster((Integer) monster.get("getId")));
	}

	private void says(String text)
	{
		plugin.onOverheadTextChanged(new OverheadTextChanged(npc, text));
	}

	private void plays(int animation)
	{
		monster.put("getAnimation", animation);
		AnimationChanged e = new AnimationChanged();
		e.setActor(npc);
		plugin.onAnimationChanged(e);
	}

	private void drained(SpecialWeapon weapon, int hit) throws ReflectiveOperationException
	{
		((DrainTracker) get(plugin, "drains")).add(7, npc, weapon, hit, false, (Integer) game.get("getTickCount"));
	}

	private static void assertDefences(String when, int expected, SetCalc.Target t)
	{
		assertEquals(when + ", light", expected, t.light);
		assertEquals(when + ", standard", expected, t.standard);
		assertEquals(when + ", heavy", expected, t.heavy);
	}

	/** Ocellus in the air (OSRS Wiki, Ocellus): ranged and magic defence +100, from what he says to the landing. */
	@Test
	public void ocellusInTheAirHasLessRangedAndMagicDefence() throws ReflectiveOperationException
	{
		fighting(16677);
		assertDefences("before", 250, target());
		int magic = target().magic;
		says("Everything... ends...");
		says("This end... comes...");
		assertDefences("other words of his", 250, target());
		assertEquals(250, target().defenceLevel);
		says("Untether...");
		game.put("getTickCount", 1028);
		assertDefences("in the air", 100, target());
		assertEquals(100, target().magic);
		assertEquals("melee's as they were", data.monster(16677).crush, target().crush);
		assertEquals("his Defence level too", 250, target().defenceLevel);
		game.put("getTickCount", 1029);
		plays(14861);
		assertDefences("landed", 250, target());
		assertEquals(magic, target().magic);
		// a landing not seen: a tick after it was due
		says("Untether...");
		game.put("getTickCount", 1029 + 31);
		assertDefences("landing not seen", 250, target());
	}

	/** The last quadrant: +100, Defence 166 with the drains gone, and 150 the lowest again. */
	@Test
	public void ocellusLastQuadrantResetsHisDefence() throws ReflectiveOperationException
	{
		fighting(16677);
		drained(SpecialWeapon.DRAGON_WARHAMMER, 30);
		assertEquals(175, target().defenceLevel);
		says("End...");
		assertDefences("last quadrant", 100, target());
		assertEquals(100, target().magic);
		assertEquals("the drains before it are gone", 166, target().defenceLevel);
		drained(SpecialWeapon.DRAGON_WARHAMMER, 30);
		assertEquals("no lower than 150", 150, target().defenceLevel);
	}

	/** The figures of it: an Ascension crossbow with diamond bolts, in the air against on the ground (calculator: 5.95 over 3.50). */
	@Test
	public void theAscensionGainsOnOcellusInTheAir() throws ReflectiveOperationException
	{
		fighting(16677);
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.ranged = 145 + 34;
		l.rangedStrength = 20 + 58;
		l.weaponName = "Ascension crossbows";
		l.category = "Crossbow";
		l.speed = 3;
		l.twoHanded = true;
		l.ammo = "Diamond ascension bolts (e)";
		l.ammoWorn = l.ammo;
		l.bolt = SetCalc.boltKind(l.ammo);
		SetCalc.Player p = new SetCalc.Player();
		p.ranged = 112;
		p.prayerRanged = 120;
		p.prayerRangedStrength = 123;
		p.kandarinDiary = true;
		assertEquals(3.504, SetCalc.perTick(l, p, target(), false) / 0.6, 0.004);
		says("Untether...");
		assertEquals(5.954, SetCalc.perTick(l, p, target(), false) / 0.6, 0.006);
	}

	/**
	 * Bork stunned by the big cannon (OSRS Wiki, The Fractured Archive/Strategies, "Big Cannon"): counted from his "Oof.",
	 * every melee attack on him lands for 26 ticks and he has no flat armour for 32. His "Bork very angry!!" and the stomps
	 * that come with it end neither.
	 */
	@Test
	public void borksStunLastsWhatTheWikiSays() throws ReflectiveOperationException
	{
		fighting(BorkStun.BORK);
		StyleData.Monster row = data.monster(BorkStun.BORK);
		((BorkArmour) get(plugin, "borkArmour")).says(BorkArmour.SMORKS, "Smorks feeling drum beat now!");
		assertFalse("before", target().meleeLands);
		assertEquals("before", 12, target().flatArmour);
		assertEquals("before", 4, target().magicResistance);
		says("Oof.");
		plays(BorkStun.STUNNED);
		for (int since = 0; since <= 40; since++)
		{
			game.put("getTickCount", 1000 + since);
			if (since == 14)
			{
				says("Bork very angry!!");
			}
			if (since >= 15 && since <= 24 && since % 3 == 0)
			{
				// his four stomps, 3 ticks apart
				plays(14549);
			}
			SetCalc.Target t = target();
			String when = "tick " + since;
			boolean lands = since <= 26;
			assertEquals(when, lands, t.meleeLands);
			assertEquals(when, row.stab - (lands ? 100 : 0), t.stab);
			assertEquals(when, row.slash - (lands ? 100 : 0), t.slash);
			assertEquals(when, row.crush - (lands ? 50 : 0), t.crush);
			assertEquals(when, since <= 32 ? 0 : 12, t.flatArmour);
			// the wiki says nothing of his magic resistance: none until he is angry, as before
			assertEquals(when, since <= 14 ? 0 : 4, t.magicResistance);
			assertEquals(when, 300, t.defenceLevel);
			assertEquals(when, row.standard, t.standard);
		}
	}

	/** Another "Oof." starts the count again; the stun's animation only where no stun is running; gone, he has none. */
	@Test
	public void whatStartsAndEndsBorksStun() throws ReflectiveOperationException
	{
		fighting(BorkStun.BORK);
		says("Bork maximum crush!");
		assertFalse("his other words", target().meleeLands);
		plays(BorkStun.STUNNED);
		game.put("getTickCount", 1020);
		assertTrue("the animation alone", target().meleeLands);
		plays(BorkStun.STUNNED);
		game.put("getTickCount", 1027);
		assertFalse("27 ticks from the first", target().meleeLands);
		assertEquals(0, target().flatArmour);
		says("Oof.");
		game.put("getTickCount", 1053);
		assertTrue("another cannonball", target().meleeLands);
		game.put("getTickCount", 1060);
		assertEquals(14, target().flatArmour);
		plays(BorkStun.STUNNED);
		assertTrue("the last one was over", target().meleeLands);
		plugin.onNpcDespawned(new net.runelite.api.events.NpcDespawned(npc));
		assertFalse("gone", target().meleeLands);
		// the Smorks' words, and their animation of the same number, are not his
		fighting(BorkArmour.SMORKS);
		says("Oof.");
		plays(BorkStun.STUNNED);
		assertFalse(target().meleeLands);
	}

	private void changesInto(int id) throws ReflectiveOperationException
	{
		final int old = (Integer) monster.get("getId");
		Map<String, Object> before = new HashMap<>();
		before.put("getId", old);
		before.put("getName", data.monster(old).name);
		NPCComposition composition = fake(NPCComposition.class, before);
		fighting(id);
		plugin.onNpcChanged(new NpcChanged(npc, composition));
	}

	/**
	 * The Archive Guardian: Defence 260 - 130 and Magic 250 + 125 times the share of its health lost on the ground, the
	 * lower Defence with special attacks (OSRS Wiki, The Fractured Archive/Strategies), the landing's own damage too.
	 */
	@Test
	public void theArchiveGuardiansLevelsFollowItsHealthOnTheGround() throws ReflectiveOperationException
	{
		GuardianLevels g = new GuardianLevels();
		for (int[] k : new int[][]{{1000, 1000, 260, 250}, {900, 1000, 247, 262}, {500, 1000, 195, 312}, {100, 1000, 143, 362}})
		{
			Object it = new Object();
			g.health(it, 16660, k[0], k[1], true);
			Levels full = MonsterLevels.scaled(data.monster(16659), null, null, null);
			assertEquals(k[2], g.lowered(it, full).defence);
			assertEquals(k[3], g.full(it, full).magic);
		}
	}

	@Test
	public void theArchiveGuardianInTheAirAgainIsWeaker() throws ReflectiveOperationException
	{
		fighting(16659);
		assertEquals(260, target().defenceLevel);
		changesInto(16660);
		((GuardianLevels) get(plugin, "guardian")).health(npc, 16660, 50, 100, false);
		assertEquals(195, target().defenceLevel);
		assertEquals(312, target().magicLevel);
		changesInto(16659);
		assertEquals(195, target().defenceLevel);
		assertEquals(312, target().magicLevel);
		// a Dragon warhammer takes 260 to 182, lower than the 195
		drained(SpecialWeapon.DRAGON_WARHAMMER, 30);
		assertEquals(182, target().defenceLevel);
	}

	/** Vardorvis's Defence falls with his health, to the nearest level (OSRS Wiki, Vardorvis): awakened, 224.5 at half of it. */
	@Test
	public void vardorvisDefenceFallsWithHisHealth()
	{
		int[][] cases = {{12223, 700, 215}, {12223, 350, 180}, {12223, 1, 145}, {12223, 0, 215}, {12224, 250, 155},
			{-12223, 700, 225}, {12426, 350, 180}};
		for (int[] k : cases)
		{
			StyleData.Monster m = data.monster(k[0]);
			Levels full = MonsterLevels.scaled(m, null, null, null);
			assertEquals(k[0] + " at " + k[1], k[2], MonsterLevels.vardorvis(m, full, k[1]).defence);
		}
		StyleData.Monster other = data.monster(16677);
		assertEquals(250, MonsterLevels.vardorvis(other, MonsterLevels.scaled(other, null, null, null), 10).defence);
	}

	/** The Alchemical Hydra's cut counts from the attack: a godsword the tick before the vent was cut, one with it was not. */
	@Test
	public void theHydrasCutIsTheOneOfTheAttack()
	{
		HydraShield h = new HydraShield();
		Object it = new Object();
		h.form(it, 8615, 100);
		assertTrue(h.shielded(it, 110));
		h.says(it, 8615, "Roaaaaaaaaaaar!", 126);
		assertTrue("attack on 125, hit with the roar", h.shielded(it, 126));
		assertFalse("attack on 126, hit on 127", h.shielded(it, 127));
		h.form(it, 8619, 140);
		assertTrue("the next phase", h.shielded(it, 150));
		h.forget(it);
		assertFalse(h.shielded(it, 100));
	}

	private static SetCalc.Loadout staff(int spell)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = "Kodai wand";
		l.category = "Staff";
		l.speed = 5;
		l.magic = 130;
		l.spell = spell;
		return l;
	}

	private static double lands(SetCalc.Loadout l, SetCalc.Player p, SetCalc.Target t)
	{
		SetCalc.Attack a = SetCalc.attack(l, p, t);
		return 1 - a.damage[0];
	}

	/** Moia is 80% weak to air (OSRS Wiki, Moia; the calculator the same). */
	@Test
	public void moiaIsWeakToAir()
	{
		StyleData.Monster moia = data.monster(16667);
		assertEquals("air", moia.weakness);
		assertEquals(80, moia.weaknessSeverity);
		SetCalc.Player p = new SetCalc.Player();
		p.magic = 112;
		SetCalc.Target t = moia.target();
		double weak = SetCalc.perTick(staff(48), p, t, false);
		t.weakness = null;
		assertTrue("more than half again", weak > 1.5 * SetCalc.perTick(staff(48), p, t, false));
	}

	/** Every case of december_sets.tsv against the official calculator (69eb3b4): {@link SetCalcTest#near}. */
	@Test
	public void figuresAreTheCalculators() throws IOException
	{
		List<String> off = new java.util.ArrayList<>();
		int checked = 0;
		for (SetCalcTest.Case k : SetCalcTest.cases("december_sets.tsv"))
		{
			String[] c = k.columns;
			StyleData.Monster m = data.monster(k.npc);
			Levels levels = MonsterLevels.vardorvis(m, MonsterLevels.scaled(m, null, null, null), k.health);
			OcellusLastPhase phase = new OcellusLastPhase();
			if (c[36].startsWith("Phase 4"))
			{
				phase.says(m, k.npc, "End...", 1);
			}
			else if (c[36].endsWith("Untethered"))
			{
				phase.says(m, k.npc, "Untether...", 1);
			}
			SetCalc.Target t = m.target(phase.levels(m, levels));
			if (phase.open(m, 2))
			{
				OcellusLastPhase.open(t);
			}
			t.hitpointsNow = k.health;
			t.inWilderness = "1".equals(c[23]);
			List<String> worn = Arrays.asList(c[40].split(";"));
			t.onTask = c[0].endsWith("-task");
			for (String name : worn)
			{
				k.loadout.mask = Math.max(k.loadout.mask, SetEffects.maskKind(name));
				k.loadout.avarice |= name.equals("Amulet of avarice");
			}
			k.player.magicUnboosted = 99;
			double got = SetCalc.perTick(k.loadout, k.player, t, false);
			checked++;
			if (Math.abs(got - k.expected) > SetCalcTest.near(k))
			{
				off.add(String.format("%s on %d at %d %s: %.5f, calculator %.5f", k.set, k.npc, k.health, c[36], got, k.expected));
			}
		}
		assertTrue(off.size() + " of " + checked + " off: " + off, off.isEmpty() && checked > 100);
	}

	/** Fareed is 30% weak to water (OSRS Wiki, Fareed): the calculator's own figure once its data is told so. */
	@Test
	public void fareedIsWeakToWater()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.magic = 112;
		p.prayerMagic = 125;
		SetCalc.Loadout l = staff(49);
		SetCalc.Target t = data.monster(3456).target();
		double weak = SetCalc.perTick(l, p, t, false);
		t.weakness = null;
		assertTrue(weak > 1.15 * SetCalc.perTick(l, p, t, false));
	}

	/** A freeze on the Nylocas Matomenos and on the Corpse of Xarth goes by the attack roll alone; no figure under the bonus. */
	@Test
	public void aFreezeGoesByTheMagicBonusOnTheMonstersWithAThreshold()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.magic = 112;
		p.magicUnboosted = 99;
		// always from (99 + 9) x (75 + 64) on; what a lower roll does is not published
		assertEquals(1, HitChance.freeze(108 * 139, 99, 75), 0);
		assertTrue(Double.isNaN(HitChance.freeze(108 * 139 - 1, 99, 75)));
		SetCalc.Target corpse = data.monster(16687).target();
		SetCalc.Target maiden = data.monster(8366).target();
		// Ice Barrage, Ice Rush: always, with this much magic attack; a Blood Barrage rolls against the defence
		assertEquals("a miss has no chance left", 1, lands(staff(46), p, corpse), 1e-9);
		assertTrue("a Blood Barrage misses", lands(staff(45), p, corpse) < 0.99);
		SetCalc.Loadout weak = staff(46);
		weak.magic = 30;
		assertEquals(-1, SetCalc.perTick(weak, p, maiden, false), 0);
		maiden.freezeThreshold = 0;
		assertTrue("without the rule it rolls as any spell", SetCalc.perTick(weak, p, maiden, false) > 0);
		for (int spell = 31; spell <= 46; spell++)
		{
			assertEquals("spell " + spell, spell == 34 || spell == 38 || spell == 42 || spell == 46, SetCalc.iceSpell(spell));
		}
		// a water spell on the dry Corpse too, an earth one not
		SetCalc.Loadout water = staff(49);
		water.magic = -60;
		assertEquals(-1, SetCalc.perTick(water, p, corpse, false), 0);
		SetCalc.Loadout earth = staff(50);
		earth.magic = -60;
		assertTrue(SetCalc.perTick(earth, p, corpse, false) > 0);
	}

	/** The Amulet of avarice on a revenant: a fifth more, with the Slayer helmet not counted on top (the calculator). */
	@Test
	public void theAmuletOfAvariceCountsOnRevenants()
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.avarice = true;
		l.mask = SetEffects.MASK_IMBUED;
		SetCalc.Target t = new SetCalc.Target();
		t.name = "Revenant dragon";
		t.onTask = true;
		assertEquals("[120, 100, 0]", Arrays.toString(SetCalc.headOrNeck(l, t, StyleCalc.MELEE)));
		assertEquals("[120, 100, 0]", Arrays.toString(SetCalc.headOrNeck(l, t, StyleCalc.RANGED)));
		assertEquals("[1, 1, 20]", Arrays.toString(SetCalc.headOrNeck(l, t, StyleCalc.MAGIC)));
		t.name = "Green dragon";
		assertEquals("[7, 6, 0]", Arrays.toString(SetCalc.headOrNeck(l, t, StyleCalc.MELEE)));
	}

	/** Names of today: V's helm is an imbued Slayer helmet, and the Dragon sword is the Dragon shortsword. */
	@Test
	public void theNamesOfToday()
	{
		assertEquals(SetEffects.MASK_IMBUED, SetEffects.maskKind("V's helm"));
		assertEquals(0, SetEffects.maskKind("Helm of neitiznot"));
		assertTrue(SetEffects.isDamageSpecialAttackWeapon("Dragon shortsword"));
		assertTrue(SetEffects.isDamageSpecialAttackWeapon("Dragon sword"));
	}

	/** On the tasks of TzTok-Jad and TzKal-Zuk every monster of the cave is of the task (OSRS Wiki, Slayer task/TzHaar). */
	@Test
	public void theCavesTasksAreOfEveryMonsterInThem()
	{
		java.util.Set<String> tzhaar = Collections.singleton("tzhaar");
		java.util.Set<String> known = data.slayerCategories();
		assertEquals(Boolean.TRUE, CombatCheckPlugin.onTask(1, false, 5, false, "TzTok-Jad", "Ket-Zek", tzhaar, false, known));
		assertEquals(Boolean.TRUE, CombatCheckPlugin.onTask(1, false, 5, false, "TzTok-Jad", "TzTok-Jad", tzhaar, false, known));
		assertEquals(Boolean.FALSE, CombatCheckPlugin.onTask(1, false, 5, false, "TzTok-Jad", "Jal-Xil", tzhaar, false, known));
		assertEquals(Boolean.TRUE, CombatCheckPlugin.onTask(1, false, 5, false, "TzKal-Zuk", "Jal-Xil", tzhaar, false, known));
		assertEquals(Boolean.FALSE, CombatCheckPlugin.onTask(1, false, 5, false, "TzKal-Zuk", "Tz-Kih", tzhaar, false, known));
		assertEquals("the TzHaar's own", Boolean.TRUE,
			CombatCheckPlugin.onTask(1, false, 5, false, "TzHaar", "Ket-Zek", tzhaar, false, known));
	}

	/** The Thrust's bonus is by the tiles it covers: Xarth behind a Corpse takes 20% more, not 40% (OSRS Wiki, Obligator). */
	@Test
	public void theThrustsBonusIsByTheTilesItCovers()
	{
		int[] xarth = {10, 4, 3};
		assertEquals(2, ArchiveItems.thrustTiles(8, 6, 9, 6, 1, xarth));
		assertEquals(3, ArchiveItems.thrustTiles(9, 6, 10, 6, 1, xarth));
		assertEquals(1, ArchiveItems.thrustTiles(7, 6, 8, 6, 1, xarth));
		assertEquals(0, ArchiveItems.thrustTiles(6, 6, 7, 6, 1, xarth));
		SetCalc.Target t = data.monster(16684).target();
		assertEquals(140, SetCalc.obligatorSized(SetCalc.NO_SCALE, t).landed(100));
		t.thrustTiles = 2;
		assertEquals(120, SetCalc.obligatorSized(SetCalc.NO_SCALE, t).landed(100));
		t.thrustTiles = 1;
		assertEquals(100, SetCalc.obligatorSized(SetCalc.NO_SCALE, t).landed(100));
	}

	/** Protect from Melee over the one fought stops the Thrust there (OSRS Wiki, Obligator). */
	@Test
	public void theThrustStopsAtProtectFromMelee()
	{
		assertTrue(CombatCheckPlugin.protectsFromMelee(new int[]{440, -1}, new short[]{0, -1}));
		assertFalse("Protect from Magic", CombatCheckPlugin.protectsFromMelee(new int[]{440}, new short[]{2}));
		assertFalse("another archive", CombatCheckPlugin.protectsFromMelee(new int[]{439}, new short[]{0}));
		assertFalse(CombatCheckPlugin.protectsFromMelee(null, null));
	}

	/** The notice says which of the Obligator's two Thrusts it means; a style alone in its name keeps it short. */
	@Test
	public void theNoticeTellsTheTwoThrustsApart()
	{
		List<StyleData.Style> obligator = data.styles(ArchiveItems.OBLIGATOR);
		assertEquals("Thrust (crush, Accurate)", CombatCheckPlugin.styleText(obligator.get(0), obligator));
		assertEquals("Thrust (crush, Aggressive)", CombatCheckPlugin.styleText(obligator.get(1), obligator));
		assertEquals("Smash (crush)", CombatCheckPlugin.styleText(obligator.get(2), obligator));
	}

	/** The table against the wiki of 2026-12-24. */
	@Test
	public void theTableIsTheWikis()
	{
		for (int id : new int[]{16687, 16688})
		{
			assertFalse("a Corpse is not undead", data.monster(id).undead);
		}
		assertEquals("water", data.monster(3456).weakness);
		assertEquals("air", data.monster(8512).weakness);
		assertEquals(3, data.monster(15206).size);
		assertEquals(1900, data.monster(16667).hitpoints);
		assertEquals(1100, data.monster(16660).hitpoints);
		assertEquals(1000, data.monster(16675).hitpoints);
		assertEquals(1000, data.monster(16676).hitpoints);
		// the raid's own adds have no row: only the bosses' figures there
		for (int id : new int[]{16670, 16650, 16662, 16678, 16679, 16680, 16681})
		{
			assertNull("" + id, data.monster(id));
		}
		assertEquals(300, data.monster(16913).hitpoints);
		assertEquals("R\u00e6un", data.monster(16944).name);
		assertTrue(data.monster(16975).slayer.contains("skeleton"));
		assertNull("its ranged defence is not on the wiki", data.monster(16653));
	}
}
