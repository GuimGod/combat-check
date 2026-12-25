/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * The Theatre of Blood, against the OSRS Wiki calculator's own code (tools/gen_tob.py): the hitpoints of every monster
 * of the raid for a party of 1 to 5 (tob.tsv; in Entry Mode of 5 only, as the OSRS Wiki does not give the others), and
 * whole sets of gear against the raid's bosses by the ids the game gives them in combat (tob_sets.tsv): Sotetseg in normal
 * and Hard Mode no longer reads the Entry Mode row.
 */
public class TobScalingTest
{
	@Test
	public void sameHitpointsAsTheCalculator() throws IOException
	{
		StyleData data = new StyleData();
		int rows = 0;
		int notKnown = 0;
		List<String> off = new ArrayList<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
			TobScalingTest.class.getResourceAsStream("tob.tsv"), StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = in.readLine()) != null)
			{
				if (line.startsWith("#") || line.trim().isEmpty())
				{
					continue;
				}
				String[] c = line.split("\t", -1);
				StyleData.Monster m = data.monster(Integer.parseInt(c[0]));
				assertNotNull("the table has " + c[0], m);
				TobScaling.Raid raid = new TobScaling.Raid(Integer.parseInt(c[2]));
				if (!TobScaling.hitpointsKnown(m, raid))
				{
					// Verzik's first phase in Entry Mode, which the table has with the other modes'
					boolean firstPhase = m.id >= 10830 && m.id <= 10832;
					assertEquals(c[0] + " " + c[1], firstPhase ? 'b' : 'e', m.tobScaling);
					assertTrue(raid.partySize < 5);
					notKnown++;
					continue;
				}
				int got = TobScaling.hitpoints(m, m.hitpoints, raid);
				if (got != Integer.parseInt(c[4]))
				{
					off.add(c[0] + " " + c[1] + ", " + c[2] + " players: " + got + ", calculator " + c[4]);
				}
				rows++;
			}
		}
		assertTrue(off.size() + " off: " + off, off.isEmpty());
		assertTrue("the file has its cases: " + rows + ", " + notKnown, rows > 200 && notKnown > 100);
	}

	@Test
	public void figuresAreTheCalculators() throws IOException
	{
		assertTrue(SetCalcTest.figuresOf("tob_sets.tsv").size() > 500);
	}

	/**
	 * On Xarpus and Verzik's second phase, in every mode, the Scythe of vitur attacks once every 16/3 ticks, not every 5
	 * (OSRS Wiki, Theatre of Blood/Strategies, Xarpus: "This uses 15/16 available ticks to damage the boss, or
	 * effectively a 5.33 tick attack speed"): each of its variants deals 15/16 of what it dealt there
	 * (the calculator's figure times 5 / (16/3) in tob_sets.tsv, tools/raid_cases.py), and the same as before everywhere
	 * else. Another 5-tick weapon is not touched.
	 */
	@Test
	public void theScytheIsSlowerOnXarpusAndVerziksSecondPhase() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Player p = new SetCalc.Player();
		p.attack = 118;
		p.strength = 118;
		p.prayerAttack = 120;
		p.prayerStrength = 123;
		int[] walked = {10766, 10767, 10768, 10769, 8338, 8339, 8340, 8341, 10770, 10771, 10772, 10773,
			10833, 10834, 8372, 8373, 10850, 10851};
		for (String weapon : new String[]{"Scythe of vitur", "Holy scythe of vitur", "Sanguine scythe of vitur"})
		{
			SetCalc.Loadout l = scythe(data, weapon);
			for (int id : walked)
			{
				// the ids the table does not list find Xarpus by his name, as in game
				SetCalc.Target t = data.monster(id, id < 10833 && id != 8372 && id != 8373 ? "Xarpus" : "Verzik Vitur").target();
				assertEquals(id + "", 16.0 / 3, t.scytheSpeed, 0);
				double slower = SetCalc.perTick(l, p, t, false);
				t.scytheSpeed = 0;
				double before = SetCalc.perTick(l, p, t, false);
				assertTrue(weapon + " on " + id, before > 0);
				assertEquals(weapon + " on " + id, before * 15 / 16, slower, 1e-12);
			}
		}
		// Verzik's first and third phases, Sotetseg, the Maiden, the Nylocas Vasilias, a boss outside the raid: the
		// weapon's own speed (and every case of the calculator's files stays its figure: figuresAreTheCalculators)
		for (int id : new int[]{8369, 8370, 10830, 10847, 8374, 8375, 10835, 10852, 8388, 10868, 8360, 8355, 2215})
		{
			assertEquals(id + "", 0, data.monster(id).target().scytheSpeed, 0);
			assertEquals(id + "", 0, Weapons.scytheSpeed(id), 0);
		}
		// another weapon of 5 ticks keeps its speed on Xarpus
		SetCalc.Loadout axe = scythe(data, "Soulreaper axe");
		SetCalc.Target xarpus = data.monster(8340).target();
		double axeNow = SetCalc.perTick(axe, p, xarpus, false);
		xarpus.scytheSpeed = 0;
		assertEquals(SetCalc.perTick(axe, p, xarpus, false), axeNow, 0);
		assertTrue(axeNow > 0);
		// the calculator's case of the Scythe on Xarpus (tob_sets.tsv) is the plugin's, at 15/16 of the calculator's own
		int cases = 0;
		for (SetCalcTest.Case k : SetCalcTest.cases("tob_sets.tsv"))
		{
			if ("tob-scythe".equals(k.set) && Weapons.scytheSpeed(k.npc) > 0)
			{
				assertEquals(k.npc + "", k.expected, k.got, 0.001 * k.expected);
				cases++;
			}
		}
		assertTrue("cases", cases >= 18);
	}

	/**
	 * On every phase of Verzik, in every mode, any carried weapon is pointed at, as against a boss that does not change
	 * form: each phase is plain to see. The figures: on the second phase the Scythe in hand (Ultor ring, Torva full
	 * helm, Oathplate, Infernal max cape, Rancour, Ferocious, Avernic treads (max); Piety and a super combat) at 16/3
	 * ticks 9.19, against Tumeken's shadow with the whole magic switch (Ancestral, Imbued Zamorak max cape, Occult,
	 * Confliction, Magus ring, the same treads; Augury and a saturated heart, +13) 9.85, the magic defence rolled with
	 * Defence 200: the Shadow is pointed at with the Scythe in hand, nothing with the Shadow in hand. The third phase:
	 * each weapon at its own speed.
	 */
	@Test
	public void everyPhaseOfVerzikPointsAtAnyCarriedWeapon() throws IOException
	{
		assertFalse(CombatCheckPlugin.changesForm("Verzik Vitur"));
		StyleData data = new StyleData();
		SetCalc.Loadout scythe = meleeSet(data, 22325, "Scythe of vitur", "Scythe", 5, 120, 203, 80, 141);
		SetCalc.Loadout shadow = new SetCalc.Loadout();
		shadow.weaponName = "Tumeken's shadow";
		shadow.category = "Powered Staff";
		shadow.speed = 5;
		shadow.styles = data.styles(27275);
		shadow.stab = 5;
		shadow.slash = 5;
		shadow.crush = 5;
		shadow.magic = 177;
		shadow.ranged = -6;
		shadow.strength = 6;
		shadow.rangedStrength = 3;
		shadow.magicDamage = 27;
		SetCalc.Player magic = new SetCalc.Player();
		magic.magic = 112;
		magic.prayerMagic = 125;
		magic.prayerMagicDamage = 4;
		for (int id : new int[]{8372, 10850})
		{
			SetCalc.Target p2 = data.monster(id).target();
			double withScythe = SetCalc.perTick(scythe, meleePlayer(), p2, false);
			double withShadow = SetCalc.perTick(shadow, magic, p2, false);
			if (id == 8372)
			{
				// the file's figures are per second, a tick is 0.6 s
				assertEquals("the Scythe at 16/3 ticks", 9.19, withScythe / 0.6, 0.01);
				assertEquals("the Shadow", 9.85, withShadow / 0.6, 0.01);
			}
			// the Shadow is pointed at with the Scythe in hand (at least the default minimum gain, 1%), not the other way
			assertTrue(id + ": " + withShadow + " over " + withScythe, SetCalc.gain(withScythe, withShadow) >= 1);
			assertTrue(id + "", SetCalc.gain(withShadow, withScythe) < 1);
		}
		// the third phase: the weapon's own speed, no rule of the first phase
		for (int id : new int[]{10835, 8374, 10852})
		{
			assertFalse(id + "", data.monster(id).target().verzikP1);
			assertEquals(id + "", 0, data.monster(id).target().scytheSpeed, 0);
		}
	}

	/**
	 * Verzik's first phase, as it is played: two attacks of any 4 or 5-tick weapon between two of her magic attacks, 14
	 * ticks apart (OSRS Wiki, Theatre of Blood/Strategies, Verzik Vitur - phase 1: "which allows for two hits by any 4 or
	 * 5-tick weapon"), so weapons are compared by what one attack deals, each hit over 10 rolled again from 0 to 10 (OSRS
	 * Wiki, Maximum damage cap). The Abyssal tentacle (4 ticks) deals more per tick than the Noxious halberd (5 ticks) at
	 * their own speeds, and the same per attack (4.86 and 4.87): neither is pointed at with the other in hand. The Scythe,
	 * 14.68 an attack: its three hits, of up to 50, 25 and 12, deal 5.02, 5.04 and 5.08 when they land. The Dawnbringer has
	 * no figure: never pointed at, nothing pointed at while it is in hand. Ranged, magic and other speeds have no figure
	 * there.
	 */
	@Test
	public void verziksFirstPhaseComparesWhatOneAttackDeals() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Loadout tentacle = meleeSet(data, 12006, "Abyssal tentacle", "Whip", 4, 80, 197, 78, 160);
		SetCalc.Loadout halberd = meleeSet(data, 29796, "Noxious halberd", "Polearm", 5, 130, 210, 50, 208);
		SetCalc.Loadout scythe = meleeSet(data, 22325, "Scythe of vitur", "Scythe", 5, 120, 203, 80, 141);
		for (int id : new int[]{8370, 10831, 10848})
		{
			SetCalc.Target p1 = data.monster(id).target();
			assertTrue(id + "", p1.verzikP1);
			double tentacleTick = SetCalc.perTick(tentacle, meleePlayer(), p1, false);
			double halberdTick = SetCalc.perTick(halberd, meleePlayer(), p1, false);
			// at their own speeds the tentacle would be pointed at (about 23% more), per attack it is not
			assertTrue(id + "", SetCalc.gain(halberdTick, tentacleTick) > 20);
			double tentacleRate = CombatCheckPlugin.verzikP1Rate(tentacleTick, StyleCalc.MELEE, 4);
			double halberdRate = CombatCheckPlugin.verzikP1Rate(halberdTick, StyleCalc.MELEE, 5);
			assertTrue(id + ": " + halberdRate + " " + tentacleRate, SetCalc.gain(halberdRate, tentacleRate) < 1);
			assertTrue(id + ": " + halberdRate + " " + tentacleRate, SetCalc.gain(tentacleRate, halberdRate) < 1);
		}
		SetCalc.Target normal = data.monster(8370).target();
		assertEquals(4.864, SetCalc.perTick(tentacle, meleePlayer(), normal, false) * 4, 0.001);
		assertEquals(4.865, SetCalc.perTick(halberd, meleePlayer(), normal, false) * 5, 0.001);
		double scytheTick = SetCalc.perTick(scythe, meleePlayer(), normal, false);
		assertEquals(14.682, scytheTick * 5, 0.001);
		// two attacks in each 14 ticks
		assertEquals(14.682 * 2 / 14, CombatCheckPlugin.verzikP1Rate(scytheTick, StyleCalc.MELEE, 5), 0.001);
		// no figure for what the wiki gives no rhythm for
		assertEquals(-1, CombatCheckPlugin.verzikP1Rate(1, StyleCalc.RANGED, 4), 0);
		assertEquals(-1, CombatCheckPlugin.verzikP1Rate(1, StyleCalc.MAGIC, 5), 0);
		assertEquals(-1, CombatCheckPlugin.verzikP1Rate(1, StyleCalc.MELEE, 6), 0);
		assertEquals(-1, CombatCheckPlugin.verzikP1Rate(-1, StyleCalc.MELEE, 5), 0);
		// the Dawnbringer: no figure, so never pointed at and nothing pointed at while it is in hand
		SetCalc.Loadout dawnbringer = new SetCalc.Loadout();
		dawnbringer.weaponName = "Dawnbringer";
		dawnbringer.category = "Staff";
		dawnbringer.speed = 4;
		assertFalse(SetCalc.plain(dawnbringer));
	}

	/** A player's melee levels and prayer in the Theatre's figures: 118 with a super combat, Piety. */
	private static SetCalc.Player meleePlayer()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.attack = 118;
		p.strength = 118;
		p.prayerAttack = 120;
		p.prayerStrength = 123;
		return p;
	}

	/**
	 * A melee set with the Scythe's armour (Ultor ring, Torva full helm, Oathplate, Infernal max cape, Rancour, Ferocious,
	 * Avernic treads (max)) and this weapon, its totals from the calculator's equipment data.
	 */
	private static SetCalc.Loadout meleeSet(StyleData data, int id, String name, String category, int speed, int stab,
		int slash, int crush, int strength)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = category;
		l.speed = speed;
		l.styles = data.styles(id);
		l.stab = stab;
		l.slash = slash;
		l.crush = crush;
		l.magic = -45;
		l.ranged = -45;
		l.strength = strength;
		l.rangedStrength = 3;
		l.magicDamage = 2;
		return l;
	}

	/** The Scythe of vitur's bonuses, as in tob_sets.tsv (the set tob-scythe), under the name given. */
	private static SetCalc.Loadout scythe(StyleData data, String name)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = "Scythe";
		l.speed = 5;
		l.styles = data.styles(22325);
		l.stab = 117;
		l.slash = 210;
		l.crush = 77;
		l.magic = -61;
		l.ranged = -63;
		l.strength = 138;
		return l;
	}

	/**
	 * Every id the game gives a boss of the Theatre in combat finds the row of its own mode: Sotetseg in combat (8388,
	 * Hard Mode 10868) is no longer the Entry Mode one found by his name.
	 */
	@Test
	public void theCombatIdsFindTheirOwnMode() throws IOException
	{
		StyleData data = new StyleData();
		assertEquals(200, data.monster(8388).level);
		assertEquals(200, data.monster(10868).level);
		assertEquals(150, data.monster(10865).level);
		assertEquals('b', data.monster(8388).tobScaling);
		assertEquals('e', data.monster(10865).tobScaling);
		// the Maiden at 70% in Entry Mode and Hard Mode
		assertEquals(80, data.monster(10815).level);
		assertEquals(200, data.monster(10823).level);
		// the Nylocas Vasilias in each form, and Verzik's first phase
		for (int id : new int[]{8355, 8356, 8357, 10808, 10809, 10810})
		{
			assertEquals("Nylocas Vasilias", data.monster(id).name);
			assertEquals('b', data.monster(id).tobScaling);
		}
		for (int id : new int[]{10787, 10788, 10789})
		{
			assertEquals('e', data.monster(id).tobScaling);
		}
		for (int id : new int[]{8370, 8371, 10831, 10832, 10848, 10849})
		{
			assertTrue(id + " is Verzik's first phase", data.monster(id).verzikP1);
		}
		// the wave Nylocas once they fight: the big ones are not the small ones any more
		assertEquals(20, data.monster(8351).level);
		assertEquals(1, data.monster(8348).level);
		// the id itself comes before the name
		assertSame(data.monster(8388), data.monster(8388, "Sotetseg"));
	}

	/**
	 * Sotetseg in a normal raid: by the Entry Mode row the Scythe comes before Tumeken's shadow; by the row of his own mode
	 * the Shadow comes first, as in the calculator.
	 */
	@Test
	public void sotetsegInANormalRaidTakesTheShadow() throws IOException
	{
		Map<String, SetCalcTest.Case> normal = new HashMap<>();
		Map<String, SetCalcTest.Case> entry = new HashMap<>();
		for (SetCalcTest.Case k : SetCalcTest.cases("tob_sets.tsv"))
		{
			if (k.party == 5 && k.npc == 8388)
			{
				normal.put(k.set, k);
			}
			else if (k.party == 5 && k.npc == 10865)
			{
				entry.put(k.set, k);
			}
		}
		SetCalcTest.Case shadow = normal.get("tob-shadow");
		SetCalcTest.Case scythe = normal.get("tob-scythe");
		assertTrue(shadow.expected > scythe.expected);
		assertTrue(shadow.got > scythe.got);
		// the Entry Mode row ranks them the other way: what the plugin did before
		assertTrue(entry.get("tob-scythe").got > entry.get("tob-shadow").got);
	}

	/** Verzik's first phase takes a melee hit over 10 as a random 0 to 10, and any other one over 3 as 0 to 3. */
	@Test
	public void verziksFirstPhaseLimitsEachHit() throws IOException
	{
		Map<String, SetCalcTest.Case> p1 = new HashMap<>();
		for (SetCalcTest.Case k : SetCalcTest.cases("tob_sets.tsv"))
		{
			if (k.npc == 8370 && k.party == 5)
			{
				p1.put(k.set, k);
			}
		}
		// the Scythe's three hits each up to 10 over the Elder maul's one
		assertTrue(p1.get("tob-scythe").got > 2 * p1.get("tob-elder-maul").got);
		assertTrue(p1.get("tob-tbow").got < 3.0 / 5);
		SetCalc.Target t = new SetCalc.Target();
		int[] melee = MonsterRules.verzikFirstPhase(StyleCalc.MELEE);
		int[] ranged = MonsterRules.verzikFirstPhase(StyleCalc.RANGED);
		assertEquals(5, SetCalc.takes(100, t, melee), 1e-9);
		assertEquals(1.5, SetCalc.takes(50, t, ranged), 1e-9);
	}

	/** Only the hitpoints scale: a party of 3 or fewer gets 75%, 4 gets 87.5%; Entry Mode's are not known but for 5. */
	@Test
	public void namedCases() throws IOException
	{
		StyleData data = new StyleData();
		StyleData.Monster sotetseg = data.monster(8388);
		assertEquals(3000, TobScaling.hitpoints(sotetseg, 4000, new TobScaling.Raid(1)));
		assertEquals(3000, TobScaling.hitpoints(sotetseg, 4000, new TobScaling.Raid(3)));
		assertEquals(3500, TobScaling.hitpoints(sotetseg, 4000, new TobScaling.Raid(4)));
		assertEquals(4000, TobScaling.hitpoints(sotetseg, 4000, new TobScaling.Raid(5)));
		assertEquals(4000, TobScaling.hitpoints(sotetseg, 4000, null));
		StyleData.Monster entry = data.monster(10865);
		assertFalse(TobScaling.hitpointsKnown(entry, new TobScaling.Raid(4)));
		assertTrue(TobScaling.hitpointsKnown(entry, new TobScaling.Raid(5)));
		assertEquals(2240, TobScaling.hitpoints(entry, 2240, new TobScaling.Raid(5)));
		// a monster that is not of the Theatre is never scaled
		assertEquals(255, TobScaling.hitpoints(data.monster(2215), 255, new TobScaling.Raid(1)));
		// the levels themselves never change in the Theatre
		Levels l = MonsterLevels.scaled(sotetseg, null, new TobScaling.Raid(2), null);
		assertEquals(200, l.defence);
		assertEquals(3000, l.hitpoints);
		assertEquals(new TobScaling.Raid(4), new TobScaling.Raid(4));
	}

	/**
	 * Verzik's transitions and death take the phase the OSRS Wiki lists them in, and the Hard Mode wave Nylocas the
	 * normal Small and Big rows (the wiki lists their ids in those versions).
	 */
	@Test
	public void transitionsAndHardModeWavesFindTheirRows() throws IOException
	{
		StyleData data = new StyleData();
		assertEquals(200, data.monster(8373).level);
		assertEquals(150, data.monster(8375).level);
		assertEquals(200, data.monster(10851).level);
		assertEquals(150, data.monster(10853).level);
		assertEquals(120, data.monster(10834).level);
		assertEquals(120, data.monster(10836).level);
		for (int id : new int[]{10791, 10797, 10792, 10798, 10793, 10799})
		{
			assertEquals(1, data.monster(id).level);
			assertEquals(11, data.monster(id).hitpoints);
			assertEquals('b', data.monster(id).tobScaling);
		}
		for (int id : new int[]{10794, 10800, 10795, 10801, 10796, 10802})
		{
			assertEquals(20, data.monster(id).level);
			assertEquals(22, data.monster(id).hitpoints);
		}
	}

	/**
	 * The forms of Xarpus and of the Maiden the OSRS Wiki's infobox does not list are their mode's own rows: without them,
	 * Xarpus turning into 8341 at the end would be the Entry Mode one by the name (Defence 100), the drains would be dropped
	 * on the change (another level) and the Twisted bow pointed at over the Scythe.
	 */
	@Test
	public void xarpusAndTheMaidenKeepTheirModeToTheEnd() throws java.io.IOException
	{
		StyleData data = new StyleData();
		int[][] forms = {{8340, 8338, 8339, 8341}, {10768, 10766, 10767, 10769}, {10772, 10770, 10771, 10773},
			{8363, 8364, 8365}, {10814, 10818, 10819}, {10822, 10826, 10827}};
		for (int[] mode : forms)
		{
			StyleData.Monster fighting = data.monster(mode[0]);
			for (int i = 1; i < mode.length; i++)
			{
				StyleData.Monster form = data.monster(mode[i], fighting.name);
				assertEquals(mode[i] + " has a row of its own", mode[i], form.id);
				assertEquals(mode[i] + "'s Defence", fighting.level, form.level);
				assertEquals(mode[i] + "'s hitpoints", fighting.hitpoints, form.hitpoints);
				assertEquals(mode[i] + "'s scaling", fighting.tobScaling, form.tobScaling);
				// the change of form keeps what was counted on him (CombatCheckPlugin.onNpcChanged: the same level)
				assertFalse(DefenceDrains.resets(mode[0], mode[i]));
			}
		}
		// the normal Xarpus at his death form is the normal one: Defence 250, not the Entry Mode's 100
		assertEquals(250, data.monster(8341, "Xarpus").level);
	}
}
