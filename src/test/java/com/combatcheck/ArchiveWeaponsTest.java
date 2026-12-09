/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.io.IOException;
import net.runelite.client.game.ItemEquipmentStats;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * The Fractured Archive's weapons in the plugin's figures (hard cases 7 to 9 and 14): the Obligator, Zeal, the
 * Ascension crossbows and their bolts, Zorya's tome.
 *
 * <p>The parity cases are the simulator's numbers, the flat armour taken off once, with the same gear: full
 * Inquisitor's, Infernal max cape, Amulet of rancour, Ferocious gloves, Avernic treads (max), Ultor ring, Rada's
 * blessing 4 (no strength), a super combat potion (118 Attack and Strength), on the Aggressive stance the plugin picks
 * itself. Within 0.5%.
 *
 * <p>The premise these figures stand on, which the game's posts do not state: the Obligator's Thrust makes <b>one</b>
 * roll of accuracy for its two to four damage rolls (if each damage roll had its own, the Thrust would deal 9% to 62%
 * more). {@link #theThrustRollsAccuracyOnce} pins it, so that a change of it is seen.
 */
public class ArchiveWeaponsTest
{
	/** The tolerance against the simulator: 0.5%. */
	private static final double TOLERANCE = 0.005;

	/** The melee gear of the simulator's "Inquisitor" set, without the weapon (RuneLite's item data, 2026-10-22). */
	private static SetCalc.Loadout inquisitor(StyleData data, int weaponId, String name, String category, int stab,
		int slash, int crush, int strength, int speed)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		// helm, hauberk, plateskirt, Infernal max cape, Rancour, Ferocious gloves, Avernic treads (max), Ultor ring
		l.stab = 4 + 25 + 16 + 5 + stab;
		l.slash = 4 + 25 + 16 + 5 + slash;
		l.crush = 10 + 16 + 12 + 4 + 25 + 16 + 5 + crush;
		l.strength = 6 + 4 + 2 + 8 + 12 + 14 + 6 + 12 + strength;
		l.inquisitor = 5;
		l.weaponName = name;
		l.category = category;
		l.speed = speed;
		l.twoHanded = true;
		l.styles = data.styles(weaponId);
		return l;
	}

	private static SetCalc.Loadout obligator(StyleData data)
	{
		ItemEquipmentStats e = ArchiveItems.equipment(ArchiveItems.OBLIGATOR);
		return inquisitor(data, ArchiveItems.OBLIGATOR, "Obligator", data.category(ArchiveItems.OBLIGATOR), e.getAstab(),
			e.getAslash(), e.getAcrush(), e.getStr(), e.getAspeed());
	}

	/** 99 Attack and Strength with a super combat potion, and Zeal or Piety. */
	private static SetCalc.Player melee(boolean zeal)
	{
		SetCalc.Player p = new SetCalc.Player();
		p.attack = 118;
		p.strength = 118;
		p.ranged = 99;
		p.magic = 99;
		p.prayerAttack = zeal ? ArchiveItems.ZEAL_ATTACK : 120;
		p.prayerStrength = zeal ? ArchiveItems.ZEAL_STRENGTH : 123;
		p.zeal = zeal;
		return p;
	}

	private static double perSecond(SetCalc.Loadout l, SetCalc.Player p, SetCalc.Target t)
	{
		return SetCalc.perTick(l, p, t, false) / 0.6;
	}

	private static void near(String what, double expected, double got)
	{
		assertTrue(what + ": " + got + " against the simulator's " + expected,
			Math.abs(got / expected - 1) <= TOLERANCE);
	}

	/** The items' bonuses are the OSRS Wiki's (read 2026-10-22), used while RuneLite's item data has none for them. */
	@Test
	public void theNewItemsHaveTheWikisBonuses()
	{
		ItemEquipmentStats o = ArchiveItems.equipment(ArchiveItems.OBLIGATOR);
		assertEquals(22, o.getAstab());
		assertEquals(-8, o.getAslash());
		assertEquals(120, o.getAcrush());
		assertEquals(40, o.getStr());
		assertEquals(5, o.getAspeed());
		assertTrue(o.isTwoHanded());
		assertEquals(o, ArchiveItems.equipment(ArchiveItems.OBLIGATOR_UNCHARGED));
		ItemEquipmentStats x = ArchiveItems.equipment(ArchiveItems.ASCENSION_CROSSBOWS);
		assertEquals(34, x.getArange());
		assertEquals(3, x.getAspeed());
		assertTrue(x.isTwoHanded());
		assertEquals(53, ArchiveItems.equipment(ArchiveItems.ASCENSION_BOLTS).getRstr());
		assertEquals(58, ArchiveItems.equipment(ArchiveItems.DIAMOND_ASCENSION_BOLTS_E).getRstr());
		assertEquals(58, ArchiveItems.equipment(ArchiveItems.ONYX_ASCENSION_BOLTS_E).getRstr());
		ItemEquipmentStats tome = ArchiveItems.equipment(ArchiveItems.ZORYAS_TOME);
		assertEquals(45, tome.getAmagic());
		// +15% magic damage, in percent as RuneLite gives it (the Occult necklace 5.0), not 1.5 (finding A5)
		assertEquals(15f, tome.getMdmg(), 0);
		assertEquals(3, tome.getAspeed());
		assertNull(ArchiveItems.equipment(4151));
		for (int id : ArchiveItems.items())
		{
			int slot = ArchiveItems.equipment(id).getSlot();
			assertTrue(id + " is a weapon or ammunition", slot == SwitchSet.WEAPON || slot == SwitchSet.AMMO);
		}
	}

	@Test
	public void theNewWeaponsAreInTheTable() throws IOException
	{
		StyleData data = new StyleData();
		assertEquals("Extending Chain Mace", data.category(ArchiveItems.OBLIGATOR));
		assertEquals("Extending Chain Mace", data.category(ArchiveItems.OBLIGATOR_UNCHARGED));
		assertEquals("Crossbow", data.category(ArchiveItems.ASCENSION_CROSSBOWS));
		assertEquals("Powered Staff", data.category(ArchiveItems.ZORYAS_TOME));
		// Module:CombatStyles: Thrust crush Accurate, Thrust crush Aggressive, Smash crush Aggressive
		java.util.List<StyleData.Style> styles = data.styles(ArchiveItems.OBLIGATOR);
		assertEquals(3, styles.size());
		assertEquals("Thrust", styles.get(0).name);
		assertEquals("Accurate", styles.get(0).stance);
		assertEquals("Thrust", styles.get(1).name);
		assertEquals("Aggressive", styles.get(1).stance);
		assertEquals("Smash", styles.get(2).name);
		for (StyleData.Style s : styles)
		{
			assertEquals(StyleCalc.CRUSH, s.type);
		}
	}

	/** Parity: the Obligator's Thrust on Bork (Defence 300, flat armour 8, 4x4), Zeal 10.12 and Piety 9.43. */
	@Test
	public void obligatorOnBorkIsTheSimulators() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Target bork = data.monster(16640).target();
		assertEquals(8, bork.flatArmour);
		assertEquals(4, bork.size);
		near("Obligator, Zeal, Bork", 10.12, perSecond(obligator(data), melee(true), bork));
		near("Obligator, Piety, Bork", 9.43, perSecond(obligator(data), melee(false), bork));
	}

	/** Parity: on Ocellus's third phase (Defence 250, crush 30, 3x3), Zeal 11.80 and Piety 11.08. */
	@Test
	public void obligatorOnOcellusIsTheSimulators() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Target ocellus = data.monster(16677).target();
		near("Obligator, Zeal, Ocellus 3", 11.80, perSecond(obligator(data), melee(true), ocellus));
		near("Obligator, Piety, Ocellus 3", 11.08, perSecond(obligator(data), melee(false), ocellus));
	}

	/** Parity: the Scythe's jab with full Inquisitor's on Ocellus's third phase, Piety 8.17 and Zeal 8.81. */
	@Test
	public void zealOverPietyWithTheScytheIsTheSimulators() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Target ocellus = data.monster(16677).target();
		SetCalc.Loadout scythe = inquisitor(data, 22325, "Scythe of vitur", data.category(22325), 70, 125, 30, 75, 5);
		double piety = perSecond(scythe, melee(false), ocellus);
		double zeal = perSecond(scythe, melee(true), ocellus);
		near("Scythe, Piety, Ocellus 3", 8.17, piety);
		near("Scythe, Zeal, Ocellus 3", 8.81, zeal);
		assertTrue(zeal > piety);
	}

	/**
	 * Parity on every boss of the raid with a row of its own, no special attack: the Obligator with Zeal and with
	 * Piety, the Ascension crossbows with Diamond ascension bolts (e). The Archive Guardian on the ground is left out:
	 * the simulator's row is the examine's Defence 240 of its first descent, the plugin's the opening's 260 in both
	 * forms.
	 */
	@Test
	public void everyBossOfTheRaidIsTheSimulators() throws IOException
	{
		StyleData data = new StyleData();
		// npc, Obligator Zeal, Obligator Piety, Ascension diamond (e); NaN where the simulator has no row
		double[][] cases = {
			{16640, 10.12, 9.43, 6.28}, // Bork
			{16641, 6.64, 6.08, 7.60}, // the Smorks
			{16652, 13.62, 12.89, 5.40}, // Ezekiel, at the Defence 140 the simulator was run with
			{16667, 13.36, 12.64, 7.09}, // Moia
			{16665, 14.67, 13.93, 10.94}, // Dreadnoth
			{16684, 13.57, 12.84, 7.48}, // Xarth, at the stab defence 115 the simulator was run with
			{16673, 11.15, 10.44, 9.86}, // Ocellus, first phase
			{16677, 11.80, 11.08, 4.07}, // Ocellus, third phase
			{16659, Double.NaN, Double.NaN, 8.96}, // the Archive Guardian flying: melee only with a polearm
		};
		for (double[] c : cases)
		{
			int npc = (int) c[0];
			SetCalc.Target t = data.monster(npc).target();
			if (npc == 16652)
			{
				// the table has the wiki's 200 now; the simulator's figures are for the first examine's 140
				t.defenceLevel = 140;
			}
			if (npc == 16684)
			{
				// the table has the post of 2026-11-11's stab 60 now; the simulator's figures are for the wiki's 115 before it
				t.stab = 115;
			}
			if (Double.isNaN(c[1]))
			{
				assertEquals(0, perSecond(obligator(data), melee(true), t), 0);
			}
			else
			{
				near("Obligator, Zeal, " + npc, c[1], perSecond(obligator(data), melee(true), t));
				near("Obligator, Piety, " + npc, c[2], perSecond(obligator(data), melee(false), t));
			}
			near("Ascension, diamond (e), " + npc, c[3], perSecond(ascension("Diamond ascension bolts (e)", 58), rigour(), t));
		}
	}

	/**
	 * Hard case 7: two rolls by default, one more for each of stab and slash higher than crush (a defence equal to crush
	 * is not higher); 20% more on 2x2 and 40% on 3x3 and larger.
	 */
	@Test
	public void theThrustRollsByTheMonstersDefences()
	{
		assertEquals(4, ArchiveItems.obligatorRolls(140, 130, 10));
		assertEquals(3, ArchiveItems.obligatorRolls(140, 5, 10));
		assertEquals(3, ArchiveItems.obligatorRolls(5, 140, 10));
		assertEquals(2, ArchiveItems.obligatorRolls(5, 5, 10));
		assertEquals(2, ArchiveItems.obligatorRolls(10, 10, 10));
		assertEquals(3, ArchiveItems.obligatorRolls(11, 10, 10));
		assertEquals(1, ArchiveItems.obligatorSize(1)[0] / ArchiveItems.obligatorSize(1)[1]);
		assertEquals(12, ArchiveItems.obligatorSize(2)[0]);
		assertEquals(14, ArchiveItems.obligatorSize(3)[0]);
		assertEquals(14, ArchiveItems.obligatorSize(5)[0]);
		assertEquals(10, ArchiveItems.obligatorSize(5)[1]);
		// the best of four rolls from 0 to 1 is 1 unless all four are 0
		assertEquals(1 - Math.pow(0.5, 4), SetCalc.bestRollChance(1, 1, 4), 1e-12);
		double sum = 0;
		for (int k = 0; k <= 44; k++)
		{
			sum += SetCalc.bestRollChance(k, 44, 3);
		}
		assertEquals(1, sum, 1e-12);
	}

	/** A plain monster for the rules alone: Defence 100, the given bonuses and size, no flat armour. */
	private static SetCalc.Target plain(int stab, int slash, int crush, int size, int flatArmour)
	{
		SetCalc.Target t = new SetCalc.Target();
		t.name = "Test";
		t.defenceLevel = 100;
		t.stab = stab;
		t.slash = slash;
		t.crush = crush;
		t.size = size;
		t.flatArmour = flatArmour;
		return t;
	}

	/**
	 * Hard case 7: the flat armour comes off the Thrust's final hit once, not off each roll and not twice (the
	 * simulator first took it off the max hit and then off the hit).
	 */
	@Test
	public void theFlatArmourComesOffOnce()
	{
		SetCalc.Target t = plain(140, 130, 10, 4, 8);
		long max = 44;
		double once = 0;
		for (long k = 0; k <= max; k++)
		{
			once += SetCalc.bestRollChance(k, max, 4) * Math.max(0, Math.max(1, k * 14 / 10) - 8);
		}
		SetCalc.Scale sized = SetCalc.NO_SCALE.first(14, 10);
		assertEquals(once, SetCalc.bestOfRolls(max, 4, t, sized, 0, false), 1e-9);
		// twice would be the same with 8 more off (16), from a max hit already 8 lower
		double twice = 0;
		for (long k = 0; k <= max - 8; k++)
		{
			twice += SetCalc.bestRollChance(k, max - 8, 4) * Math.max(0, Math.max(1, k * 14 / 10) - 8);
		}
		assertTrue(once > twice * 1.2);
	}

	/**
	 * The premise: one roll of accuracy, then the best of the damage rolls. The figure is the chance to land times the
	 * mean of the best roll, not the mean of the best of four whole attacks (which would count the misses among the rolls).
	 */
	@Test
	public void theThrustRollsAccuracyOnce() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Loadout l = obligator(data);
		l.styles = java.util.Collections.singletonList(data.styles(ArchiveItems.OBLIGATOR).get(1));
		SetCalc.Player p = melee(true);
		SetCalc.Target t = data.monster(16677).target();
		StyleCalc.Input in = new StyleCalc.Input();
		in.attackLevel = p.attack;
		in.strengthLevel = p.strength;
		in.prayerAttack = p.prayerAttack;
		in.prayerStrength = p.prayerStrength;
		in.crush = l.crush;
		in.strength = l.strength;
		in.inquisitor = l.inquisitor;
		in.defenceLevel = t.defenceLevel;
		in.defenceCrush = t.crush;
		double[] cm = StyleCalc.chanceAndMax(in, StyleCalc.CRUSH, "Aggressive");
		assertEquals(44, (long) cm[1]);
		double once = cm[0] * SetCalc.bestOfRolls(44, 4, t, SetCalc.NO_SCALE.first(14, 10), 0, false) / 5;
		assertEquals(once, SetCalc.perTick(l, p, t, false), 1e-9);
		// the same worked out outside the plugin (Python, the simulator's expected damage with a hit of 0 raised to 1):
		// chance 0.71829 x the mean of floor(1.4 k) for the best k of 4 rolls from 0 to 44, over 3 seconds
		assertEquals(11.797341609668399, SetCalc.perTick(l, p, t, false) / 0.6, 1e-9);
		// Bork, crush 10 (4x4, flat armour 8 once): 10.117652569472346 the same way
		assertEquals(10.117652569472346, SetCalc.perTick(l, p, data.monster(16640).target(), false) / 0.6, 1e-9);
		// and its damage as chances gives the same figure, for the time to kill
		SetCalc.Attack a = SetCalc.attack(l, p, t);
		assertNotNull(a);
		assertEquals(5, a.speed, 0);
	}

	/**
	 * Hard case 7: the Smash attacks every 3 ticks, one roll, no size bonus; the Thrust every 5. On a large monster weakest
	 * to crush the Thrust deals more; on a small one strongest to crush the Smash does, and the plugin takes the best.
	 */
	@Test
	public void thrustAgainstSmash() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Player p = melee(true);
		SetCalc.Loadout thrust = obligator(data);
		thrust.styles = java.util.Collections.singletonList(data.styles(ArchiveItems.OBLIGATOR).get(1));
		SetCalc.Loadout smash = obligator(data);
		smash.styles = java.util.Collections.singletonList(data.styles(ArchiveItems.OBLIGATOR).get(2));
		SetCalc.Loadout both = obligator(data);

		SetCalc.Target big = plain(140, 130, 10, 4, 0);
		double t = SetCalc.perTick(thrust, p, big, false);
		double s = SetCalc.perTick(smash, p, big, false);
		assertTrue(t > s);
		assertEquals(t, SetCalc.perTick(both, p, big, false), 1e-12);

		SetCalc.Target small = plain(10, 10, 140, 1, 0);
		t = SetCalc.perTick(thrust, p, small, false);
		s = SetCalc.perTick(smash, p, small, false);
		assertTrue(s > t);
		assertEquals(s, SetCalc.perTick(both, p, small, false), 1e-12);

		// the Smash is a plain crush attack of 3 ticks: no rolls, no size
		StyleCalc.Input in = new StyleCalc.Input();
		in.attackLevel = p.attack;
		in.strengthLevel = p.strength;
		in.prayerAttack = p.prayerAttack;
		in.prayerStrength = p.prayerStrength;
		in.crush = smash.crush;
		in.strength = smash.strength;
		in.inquisitor = smash.inquisitor;
		in.defenceLevel = big.defenceLevel;
		in.defenceCrush = big.crush;
		assertEquals(StyleCalc.expectedHit(in, StyleCalc.CRUSH, "Aggressive") / 3, SetCalc.perTick(smash, p, big, false), 1e-9);
	}

	/**
	 * The style notice compares the Obligator's styles with the figures' own rules ({@link SetCalc#styleFigure}): per
	 * tick, with the Thrust's rolls and size, on every monster's rules. On the Corporeal Beast (5x5, crush the weakest:
	 * 4 rolls, 40% more, half of every hit) the Thrust deals more, which a score without the rolls would turn around.
	 */
	@Test
	public void theStyleNoticeComparesTheObligatorsStylesPerTick() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Player p = melee(true);
		SetCalc.Loadout l = obligator(data);
		java.util.List<StyleData.Style> styles = l.styles;
		for (int npc : new int[]{16640, 16677, 319})
		{
			SetCalc.Target t = data.monster(npc).target();
			double thrust = SetCalc.styleFigure(l, p, t, styles.get(1));
			double smash = SetCalc.styleFigure(l, p, t, styles.get(2));
			assertTrue("Thrust over Smash on " + npc, thrust > smash);
			assertEquals(SetCalc.perTick(l, p, t, false), Math.max(thrust, Math.max(smash,
				SetCalc.styleFigure(l, p, t, styles.get(0)))), 1e-12);
			// the loadout's styles are left as they were
			assertEquals(3, l.styles.size());
		}
		SetCalc.Target small = plain(10, 10, 140, 1, 0);
		assertTrue(SetCalc.styleFigure(l, p, small, styles.get(2)) > SetCalc.styleFigure(l, p, small, styles.get(1)));
	}

	/**
	 * Hard case 8: Zeal is melee's only (25% Attack, 28% Strength over Piety's 20% and 23%), takes Piety's place as the
	 * best melee prayer once unlocked, and does nothing to ranged or magic.
	 */
	@Test
	public void zealIsMeleesAndReplacesPiety() throws IOException
	{
		SetCalc.Player p = new SetCalc.Player();
		p.prayerLevel = 99;
		p.piety = true;
		p.zeal = true;
		SetCalc.Player m = SetCalc.withBestPrayer(p, StyleCalc.MELEE);
		assertEquals(125, m.prayerAttack);
		assertEquals(128, m.prayerStrength);
		SetCalc.Player r = SetCalc.withBestPrayer(p, StyleCalc.RANGED);
		assertEquals(120, r.prayerRanged);
		assertEquals(100, r.prayerAttack);
		SetCalc.Player g = SetCalc.withBestPrayer(p, StyleCalc.MAGIC);
		assertEquals(125, g.prayerMagic);
		assertEquals(100, g.prayerStrength);
		p.zeal = false;
		assertEquals(120, SetCalc.withBestPrayer(p, StyleCalc.MELEE).prayerAttack);
		assertEquals(123, SetCalc.withBestPrayer(p, StyleCalc.MELEE).prayerStrength);

		// with Zeal on and a bow in hand, the bow's figure is the one with no ranged prayer
		StyleData data = new StyleData();
		SetCalc.Loadout bow = new SetCalc.Loadout();
		bow.weaponName = "Twisted bow";
		bow.category = "Bow";
		bow.speed = 5;
		bow.ranged = 70;
		bow.rangedStrength = 20;
		bow.ammo = "Dragon arrow";
		SetCalc.Target t = data.monster(16677).target();
		SetCalc.Player none = new SetCalc.Player();
		none.ranged = 99;
		assertEquals(SetCalc.perTick(bow, none, t, false), SetCalc.perTick(bow, melee(true), t, false), 1e-12);
	}

	/** The simulator's ranged gear: Masori (f), Dizana's max cape, Necklace of rupture, Zaryte, treads (max), Venator. */
	private static SetCalc.Loadout ascension(String bolts, int boltStrength)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		ItemEquipmentStats x = ArchiveItems.equipment(ArchiveItems.ASCENSION_CROSSBOWS);
		l.ranged = 12 + 18 + 20 + 43 + 27 + 18 + 15 + 10 + x.getArange();
		l.rangedStrength = 2 + 3 + 8 + 4 + 2 + 2 + 3 + 2 + boltStrength;
		l.weaponName = "Ascension crossbows";
		l.category = "Crossbow";
		l.speed = x.getAspeed();
		l.twoHanded = true;
		l.ammo = bolts;
		l.ammoWorn = bolts;
		l.dizanaQuiver = true;
		l.bolt = SetCalc.boltKind(bolts);
		l.boltEffect = l.bolt == 0 && bolts.endsWith("(e)") && !SetCalc.harmlessBolts(bolts);
		return l;
	}

	private static SetCalc.Player rigour()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.ranged = 112;
		p.prayerRanged = 120;
		p.prayerRangedStrength = 123;
		p.kandarinDiary = true;
		return p;
	}

	/**
	 * Parity and hard case 9: the Ascension crossbows with Diamond ascension bolts (e) on Ocellus's first phase, 9.86 in
	 * the simulator (Rapid, 2 ticks; the diamond's effect 5.5% of the shots: 10%, a tenth more with the Kandarin diary,
	 * halved). The effect at its full chance would be more.
	 */
	@Test
	public void ascensionCrossbowsAreTheSimulators() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Target ocellus = data.monster(16673).target();
		SetCalc.Loadout l = ascension("Diamond ascension bolts (e)", 58);
		assertEquals(SetCalc.DIAMOND, l.bolt);
		assertTrue(SetCalc.plain(l));
		double got = perSecond(l, rigour(), ocellus);
		near("Ascension, diamond (e), Ocellus 1", 9.86, got);

		SetCalc.Player p = rigour();
		double normal = 0.5;
		double halved = SetCalc.withBolt(SetCalc.DIAMOND, false, true, p, ocellus, 34, normal, SetCalc.NO_SCALE,
			SetCalc.NO_SCALE, 0);
		double full = SetCalc.withBolt(SetCalc.DIAMOND, false, false, p, ocellus, 34, normal, SetCalc.NO_SCALE,
			SetCalc.NO_SCALE, 0);
		double effect = SetCalc.landed(0, 34 * 115 / 100, ocellus);
		assertEquals(0.055 * effect + 0.945 * normal, halved, 1e-9);
		assertEquals(0.11 * effect + 0.89 * normal, full, 1e-9);

		// plain Ascension bolts: no effect; the onyx ones (e) with the onyx's effect at half its chance (counted since
		// 2026-11-19), the unenchanted ones as plain bolts
		SetCalc.Loadout plainBolts = ascension("Ascension bolts", 53);
		assertEquals(0, plainBolts.bolt);
		assertTrue(SetCalc.plain(plainBolts));
		assertTrue(perSecond(plainBolts, rigour(), ocellus) < got);
		SetCalc.Loadout onyx = ascension("Onyx ascension bolts (e)", 58);
		assertEquals(SetCalc.ONYX, onyx.bolt);
		assertTrue(SetCalc.plain(onyx));
		assertTrue(SetCalc.plain(ascension("Onyx ascension bolts", 58)));
	}

	/** Hard case 9: the Ascension crossbows fire the Ascension bolts only, and no other crossbow fires them. */
	@Test
	public void onlyTheAscensionCrossbowsFireAscensionBolts()
	{
		int crossbows = ArchiveItems.ASCENSION_CROSSBOWS;
		for (int id : new int[]{ArchiveItems.ASCENSION_BOLTS, ArchiveItems.DIAMOND_ASCENSION_BOLTS_E,
			ArchiveItems.ONYX_ASCENSION_BOLTS_E, ArchiveItems.DIAMOND_ASCENSION_BOLTS, ArchiveItems.ONYX_ASCENSION_BOLTS})
		{
			assertTrue(Weapons.canFire(crossbows, "Crossbow", "Ascension crossbows", id, "Diamond ascension bolts (e)"));
			// the Zaryte crossbow (listed) and a crossbow the calculator does not list
			assertFalse(Weapons.canFire(26374, "Crossbow", "Zaryte crossbow", id, "Diamond ascension bolts (e)"));
			assertFalse(Weapons.canFire(99999, "Crossbow", "Some crossbow", id, "Diamond ascension bolts (e)"));
		}
		// ruby and diamond dragon bolts (e), plain bolts: not in the Ascension crossbows
		assertFalse(Weapons.canFire(crossbows, "Crossbow", "Ascension crossbows", 21944, "Ruby dragon bolts (e)"));
		assertFalse(Weapons.canFire(crossbows, "Crossbow", "Ascension crossbows", 9243, "Diamond bolts (e)"));
		assertFalse(Weapons.canFire(crossbows, "Crossbow", "Ascension crossbows", 9144, "Runite bolts"));
		assertTrue(Weapons.canFire(26374, "Crossbow", "Zaryte crossbow", 21944, "Ruby dragon bolts (e)"));
		assertEquals(SetCalc.DIAMOND, SetCalc.boltKind("Diamond ascension bolts (e)"));
		assertEquals(SetCalc.ONYX, SetCalc.boltKind("Onyx ascension bolts (e)"));
		assertEquals(0, SetCalc.boltKind("Diamond ascension bolts"));
	}

	/**
	 * Zorya's tome uncharged: no figure (it needs its charges to cast), and it is held for its special attack. The
	 * Obligator uncharged: no figure anywhere, the lenient one included (whether it attacks is not known).
	 */
	@Test
	public void theUnchargedTomeAndObligatorGetNoFigure() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Loadout tome = tome(data, "Zorya's tome (uncharged)");
		tome.category = data.category(ArchiveItems.ZORYAS_TOME_UNCHARGED);
		assertEquals(StyleCalc.MAGIC, SetCalc.combatClass(tome));
		assertFalse(SetCalc.plain(tome));
		assertTrue(Weapons.cannotAttackUncharged("Zorya's tome (uncharged)"));
		assertFalse(Weapons.cannotAttackUncharged("Zorya's tome"));
		assertTrue(SetEffects.isSpecialAttackWeapon("Zorya's tome"));

		SetCalc.Loadout uncharged = obligator(data);
		uncharged.weaponName = "Obligator (uncharged)";
		assertFalse(SetCalc.plain(uncharged));
		// nor by the lenient figure the pieces' and the prayer's gain use, nor by the attack style notice
		SetCalc.Target bork = data.monster(16640).target();
		SetCalc.Player p = melee(true);
		assertEquals(-1, SetCalc.perTick(uncharged, p, bork, true), 0);
		assertEquals(-1, SetCalc.styleFigure(uncharged, p, bork, uncharged.styles.get(1)), 0);
		assertTrue(Double.isNaN(SetCalc.prayerGain(uncharged, p, bork)));
		assertEquals(-1, SetCalc.perTick(tome, p, bork, true), 0);
		assertTrue(Double.isNaN(SetCalc.prayerGain(tome, p, bork)));
		assertTrue(SetCalc.plain(obligator(data)));
		assertFalse(SetEffects.isSpecialAttackWeapon("Obligator"));
	}

	/**
	 * A magic set for the Deranged archaeologist with Zorya's tome: Ancestral hat, robe top and bottom, Imbued ancient max cape, Occult necklace,
	 * Confliction gauntlets, Avernic treads (max), Magus ring, Rada's blessing 4; the calculator's data of 2026-11-18
	 * (3da927f): magic attack 187, magic damage 42%. Two-handed: the Confliction gauntlets do nothing with it.
	 */
	private static SetCalc.Loadout tome(StyleData data, String name)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = data.category(ArchiveItems.ZORYAS_TOME);
		l.speed = 3;
		l.magic = 187;
		l.magicDamage = 42;
		l.twoHanded = true;
		l.conflictionGauntlets = true;
		return l;
	}

	/**
	 * Zorya's tome's max hit: a third of the Magic level, rounded down, less 10, at least 1 (OSRS Wiki, Zorya's tome, read
	 * 2026-12-06; the calculator's getPlayerMaxMagicHit at 3da927f: "Math.max(1, Math.trunc(magicLevel / 3) - 10)"), its
	 * 15% magic damage in its bonuses. Against the calculator of 2026-11-18 with that set on the Deranged archaeologist
	 * (7806), Augury, 99 Magic: max hit 39 and 6.19564 damage a tick with a saturated heart (112), 37 with 9 boosted
	 * (108), 33 unboosted; its 3 ticks, every figure within 0.1%.
	 */
	@Test
	public void theTomesMaxHitIsTheCalculators() throws IOException
	{
		assertEquals("85 Magic, the wiki's base max hit of 18", 18, SetCalc.staffBase("zorya's tome", 85));
		assertEquals(23, SetCalc.staffBase("zorya's tome", 99));
		assertEquals(27, SetCalc.staffBase("zorya's tome", 112));
		assertEquals(1, SetCalc.staffBase("zorya's tome", 33));
		assertEquals("at least 1", 1, SetCalc.staffBase("zorya's tome", 30));
		assertEquals("at least 1", 1, SetCalc.staffBase("zorya's tome", 1));

		StyleData data = new StyleData();
		SetCalc.Loadout tome = tome(data, "Zorya's tome");
		assertEquals(StyleCalc.MAGIC, SetCalc.combatClass(tome));
		assertTrue(SetCalc.plain(tome));
		SetCalc.Target deranged = data.monster(7806).target();
		// boosted Magic level, the calculator's max hit and damage per tick
		double[][] calculator = {{112, 39, 6.19564}, {108, 37, 5.86858}, {99, 33, 5.21150}};
		for (double[] k : calculator)
		{
			SetCalc.Player p = new SetCalc.Player();
			p.magic = (int) k[0];
			p.prayerMagic = 125;
			p.prayerMagicDamage = 4;
			SetCalc.Attack a = SetCalc.attack(tome, p, deranged);
			assertNotNull(a);
			assertEquals("max hit at " + k[0], (int) k[1], a.damage.length - 1);
			assertEquals(3, a.speed, 0);
			double got = SetCalc.perTick(tome, p, deranged, false);
			assertTrue("at " + k[0] + ": " + got + ", calculator " + k[2], Math.abs(got - k[2]) <= 0.001 * k[2]);
		}
	}


	/**
	 * The Thrust reaches the monsters on the tile of the one fought nearest the player and on the two tiles behind it, two
	 * at most, nearest first. The cases are recorded fights (2026-10-27 and 28): in the second phase of Xarth (south-west
	 * tile 4190,5534), the player at 4188,5536 on a Corpse at 4189,5536 hit Xarth too; on Xarth from the next tile, a
	 * Corpse on the tile behind him was not hit; five Jellies on one tile, three hit.
	 */
	@Test
	public void theThrustReachesTheMonstersOnOrBehindTheOneFought()
	{
		int[] xarth = {4190, 5534, 3};
		// a Corpse fought with Xarth on the tile behind it, from the west and from the north
		assertEquals(java.util.Arrays.asList(0), ArchiveItems.obligatorReach(4188, 5536, 4189, 5536, 1,
			java.util.Arrays.asList(xarth)));
		assertEquals(java.util.Arrays.asList(0), ArchiveItems.obligatorReach(4192, 5538, 4192, 5537, 1,
			java.util.Arrays.asList(xarth)));
		// nothing else around: the one fought only
		assertTrue(ArchiveItems.obligatorReach(4188, 5536, 4189, 5536, 1, java.util.Collections.emptyList()).isEmpty());
		// on its tile, one behind and two behind: hit; three behind, or beside the line: not
		assertEquals(java.util.Arrays.asList(0, 1), ArchiveItems.obligatorReach(0, 0, 1, 0, 1,
			java.util.Arrays.asList(new int[]{1, 0, 1}, new int[]{2, 0, 1})));
		assertEquals(java.util.Arrays.asList(0), ArchiveItems.obligatorReach(0, 0, 1, 0, 1,
			java.util.Arrays.asList(new int[]{3, 0, 1})));
		assertTrue(ArchiveItems.obligatorReach(0, 0, 1, 0, 1, java.util.Arrays.asList(new int[]{4, 0, 1},
			new int[]{2, 1, 1}, new int[]{1, -1, 1})).isEmpty());
		// nearest first, whatever the order they come in
		assertEquals(java.util.Arrays.asList(1, 0), ArchiveItems.obligatorReach(0, 0, 1, 0, 1,
			java.util.Arrays.asList(new int[]{3, 0, 1}, new int[]{1, 0, 1})));
		// two at most: five Jellies on the tile fought, the one fought and two more
		java.util.List<int[]> jellies = new java.util.ArrayList<>();
		for (int i = 0; i < 4; i++)
		{
			jellies.add(new int[]{4195, 5661, 1});
		}
		assertEquals(java.util.Arrays.asList(0, 1), ArchiveItems.obligatorReach(4195, 5660, 4195, 5661, 1, jellies));
		// Xarth fought from the tile next to him: his three tiles are the reach, a Corpse behind him or beside him is not hit
		assertTrue(ArchiveItems.obligatorReach(4189, 5536, 4190, 5534, 3, java.util.Arrays.asList(
			new int[]{4193, 5536, 1}, new int[]{4191, 5537, 1}, new int[]{4189, 5537, 1})).isEmpty());
		// a monster standing on Xarth's line inside his tiles is: a 2x2 fought from the next tile, one behind it is too
		assertEquals(java.util.Arrays.asList(0), ArchiveItems.obligatorReach(4189, 5536, 4190, 5534, 3,
			java.util.Arrays.asList(new int[]{4192, 5536, 1})));
		assertEquals(java.util.Arrays.asList(0), ArchiveItems.obligatorReach(0, 0, 1, 0, 2,
			java.util.Arrays.asList(new int[]{3, 0, 1})));
		// the player on the monster's tiles: no line, the one fought only
		assertTrue(ArchiveItems.obligatorReach(4191, 5535, 4190, 5534, 3, java.util.Arrays.asList(
			new int[]{4191, 5535, 1})).isEmpty());
	}

	/**
	 * The attack style notice with the Obligator counts the Thrust on the monsters it reaches too, each by its own rules,
	 * and the Smash on the one fought alone. A Corpse of Xarth (Defence 100 in every melee style: two rolls, no size) on its
	 * own: the Smash deals more per tick. With Xarth on the tile behind it (4 rolls, 40% more): the Thrust, by far.
	 */
	@Test
	public void theStyleNoticeCountsTheThrustOnTheMonstersItReaches() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Player p = melee(true);
		SetCalc.Loadout l = obligator(data);
		java.util.List<StyleData.Style> styles = l.styles;
		StyleData.Style thrust = styles.get(1);
		StyleData.Style smash = styles.get(2);
		SetCalc.Target corpse = data.monster(16687).target();
		SetCalc.Target xarth = data.monster(16684).target();
		assertEquals(1, corpse.size);
		assertEquals(2, ArchiveItems.obligatorRolls(corpse.stab, corpse.slash, corpse.crush));
		java.util.List<SetCalc.Target> none = java.util.Collections.emptyList();
		java.util.List<SetCalc.Target> behind = java.util.Collections.singletonList(xarth);
		// alone: the Smash
		assertEquals(SetCalc.styleFigure(l, p, corpse, thrust), SetCalc.styleFigure(l, p, corpse, none, thrust), 0);
		assertTrue(SetCalc.styleFigure(l, p, corpse, none, smash) > SetCalc.styleFigure(l, p, corpse, none, thrust));
		// Xarth behind: the Thrust is the sum on the two, the Smash still the Corpse's alone
		double both = SetCalc.styleFigure(l, p, corpse, behind, thrust);
		assertEquals(SetCalc.styleFigure(l, p, corpse, thrust) + SetCalc.styleFigure(l, p, xarth, thrust), both, 1e-12);
		assertEquals(SetCalc.styleFigure(l, p, corpse, smash), SetCalc.styleFigure(l, p, corpse, behind, smash), 0);
		assertTrue(both > 2 * SetCalc.styleFigure(l, p, corpse, behind, smash));
		// the doused Corpse (-20 in every melee style), its own row: the Smash on it alone too
		SetCalc.Target doused = data.monster(16688).target();
		assertEquals(-20, doused.crush);
		assertTrue(SetCalc.styleFigure(l, p, doused, none, smash) > SetCalc.styleFigure(l, p, doused, none, thrust));
	}

	/**
	 * Ocellus out of melee's reach, as anyone sees it: while he flies from tile to tile, a tick he stands still in the middle of it included; not the ticks after he
	 * stops, not after "Death... awaits..." (no one sees those), not after the jump into the middle, nor another monster.
	 */
	@Test
	public void ocellusOutOfMeleeReachIsReadFromTheGame()
	{
		OcellusReach reach = new OcellusReach();
		Object ocellus = new Object();
		assertFalse(reach.outOfReach(ocellus, 100));
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5678, 100);
		assertFalse("standing at a corner", reach.outOfReach(ocellus, 100));
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5677, 101);
		assertTrue("flying", reach.outOfReach(ocellus, 101));
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5677, 102);
		assertTrue("a tick still in the middle of it", reach.outOfReach(ocellus, 102));
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5676, 103);
		assertTrue(reach.outOfReach(ocellus, 103));
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5676, 104);
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4120, 5676, 105);
		assertFalse("stopped at the corner: what the game does then is not seen", reach.outOfReach(ocellus, 105));
		// the jump into the middle, six tiles in one tick, is no walk
		reach.at(ocellus, OcellusReach.FIRST_ANOTHER, 4126, 5672, 120);
		assertFalse(reach.outOfReach(ocellus, 120));
		assertFalse(reach.outOfReach(ocellus, 121));
		// another monster that walks, or Ocellus's third phase, is never out of reach this way
		Object bork = new Object();
		reach.at(bork, 16640, 4187, 5601, 300);
		reach.at(bork, 16640, 4188, 5601, 301);
		assertFalse(reach.outOfReach(bork, 301));
		Object third = new Object();
		reach.at(third, 16677, 4120, 5678, 300);
		reach.at(third, 16677, 4120, 5677, 301);
		assertFalse(reach.outOfReach(third, 301));
		// one seen again after a long while (another raid) starts over
		reach.at(ocellus, OcellusReach.FIRST, 4120, 5677, 600);
		reach.at(new Object(), OcellusReach.FIRST, 4000, 5000, 900);
		reach.at(ocellus, OcellusReach.FIRST, 4120, 5678, 1000);
		assertFalse(reach.outOfReach(ocellus, 1000));
	}

	/**
	 * Out of reach, melee deals Ocellus nothing ("M") and a ranged weapon "can hit": the weapon notice points at it (the
	 * strongest of the ones that can, not the first in the inventory), and never at a melee one.
	 */
	@Test
	public void outOfReachOcellusIsPointedAtARangedWeapon() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Target near = data.monster(16674).target();
		SetCalc.Target flying = data.monster(16674).target();
		flying.immune = (flying.immune == null ? "" : flying.immune) + "M";
		SetCalc.Loadout obligator = obligator(data);
		SetCalc.Player meleePlayer = melee(true);
		assertTrue(SetCalc.perTick(obligator, meleePlayer, near, false) > 0);
		assertEquals(0, SetCalc.perTick(obligator, meleePlayer, flying, false), 0);
		SetCalc.Loadout crossbows = ascension("Diamond dragon bolts (e)", 122);
		double ranged = SetCalc.perTick(crossbows, rigour(), flying, false);
		assertEquals(SetCalc.perTick(crossbows, rigour(), near, false), ranged, 0);
		assertTrue(ranged > 0);

		// nothing lands with the melee weapon in hand: every ranged one "can hit", and the strongest is the one named
		CombatCheckPlugin.WeaponAdvice first = new CombatCheckPlugin.WeaponAdvice();
		first.gain = Double.POSITIVE_INFINITY;
		first.figure = ranged / 2;
		assertTrue(CombatCheckPlugin.beats(Double.POSITIVE_INFINITY, ranged, first));
		assertFalse(CombatCheckPlugin.beats(Double.POSITIVE_INFINITY, ranged / 4, first));
		assertTrue(CombatCheckPlugin.beats(Double.POSITIVE_INFINITY, ranged, null));
		// a finite gain still goes by the gain, as before
		CombatCheckPlugin.WeaponAdvice some = new CombatCheckPlugin.WeaponAdvice();
		some.gain = 10;
		some.figure = 100;
		assertTrue(CombatCheckPlugin.beats(12, 1, some));
		assertFalse(CombatCheckPlugin.beats(8, 1000, some));
	}

	/**
	 * Bork stunned (recorded 2026-10-29 07:43, ticks 40117 to 40134): the player hits him every 5 ticks while the game
	 * shows no target of his and Bork none either. "Prayer still on" (10 ticks out of combat, the setting) came on the 10th tick
	 * of it; his own hitsplats now keep him in the fight.
	 */
	@Test
	public void hittingAStunnedMonsterIsAFight()
	{
		int[] ownHits = {40118, 40123, 40128, 40133};
		int before = 0;
		int now = 0;
		boolean shownBefore = false;
		boolean shownNow = false;
		int ownHit = Integer.MIN_VALUE / 2;
		for (int tick = 40117; tick <= 40134; tick++)
		{
			for (int h : ownHits)
			{
				ownHit = h == tick ? tick : ownHit;
			}
			before++;
			now = CombatCheckPlugin.hitLately(tick, ownHit, Integer.MIN_VALUE / 2) ? 0 : now + 1;
			shownBefore |= CombatCheckPlugin.leftOn(true, before, 10);
			shownNow |= CombatCheckPlugin.leftOn(true, now, 10);
		}
		assertTrue("the old reading: no target, no attacker", shownBefore);
		assertFalse(shownNow);
		// an attack on the player is a fight too, for the same ticks; after them the reminder may come as before
		assertTrue(CombatCheckPlugin.hitLately(110, Integer.MIN_VALUE / 2, 100));
		assertFalse(CombatCheckPlugin.hitLately(111, Integer.MIN_VALUE / 2, 100));
		assertFalse(CombatCheckPlugin.hitLately(111, 100, Integer.MIN_VALUE / 2));
	}

	/**
	 * The Archive Guardian in flight (16659) is out of melee's reach but for a polearm (the wiki), on the ground (16660) not: no attack style notice for the Obligator in flight, and the
	 * weapon notice may name a ranged or magic weapon though he changes form. Ocellus flying the same ("M").
	 */
	@Test
	public void meleeThatDoesNotReachIsNotPointedAt() throws IOException
	{
		StyleData data = new StyleData();
		String flying = data.monster(16659).target().immune;
		String ground = data.monster(16660).target().immune;
		assertTrue(CombatCheckPlugin.meleeOut(flying));
		assertFalse(CombatCheckPlugin.meleeReaches(flying, "Extending Chain Mace"));
		assertFalse(CombatCheckPlugin.meleeReaches(flying, "Scythe"));
		assertTrue("a halberd reaches it", CombatCheckPlugin.meleeReaches(flying, "Polearm"));
		assertFalse(CombatCheckPlugin.meleeOut(ground));
		assertTrue(CombatCheckPlugin.meleeReaches(ground, "Extending Chain Mace"));
		assertEquals(0, SetCalc.perTick(obligator(data), melee(true), data.monster(16659).target(), false), 0);
		assertTrue(SetCalc.perTick(obligator(data), melee(true), data.monster(16660).target(), false) > 0);
		assertTrue(CombatCheckPlugin.meleeOut("M"));
		assertFalse(CombatCheckPlugin.meleeReaches("M", "Polearm"));
		assertFalse(CombatCheckPlugin.meleeOut(""));
		assertTrue(CombatCheckPlugin.meleeReaches(null, "Scythe"));
	}

	/**
	 * Moia: out of melee's reach on the four
	 * tiles outside her arena, in reach in the middle (her south-west tiles recorded in 13 fights of 2026-10-20 to 31, read
	 * by her centre). Outside, melee deals her nothing ("M", as Ocellus flying); in the middle her row as it is.
	 */
	@Test
	public void moiaIsInMeleesReachOnlyInTheMiddle() throws IOException
	{
		// the centre is the south-west tile plus one: 4055,5662, 4062,5669, 4069,5662 and 4062,5655 outside, 4062,5662
		// in the middle
		int[][] outside = {{4056, 5663}, {4063, 5670}, {4070, 5663}, {4063, 5656}};
		for (int[] o : outside)
		{
			assertTrue(o[0] + "," + o[1], MoiaReach.outOfReach(o[0], o[1]));
		}
		assertFalse(MoiaReach.outOfReach(4063, 5663));
		assertFalse(MoiaReach.outOfReach(4064, 5662));

		StyleData data = new StyleData();
		SetCalc.Target middle = data.monster(MoiaReach.MOIA).target();
		assertTrue(CombatCheckPlugin.meleeReaches(middle.immune, "Extending Chain Mace"));
		assertTrue(SetCalc.perTick(obligator(data), melee(true), middle, false) > 0);
		SetCalc.Target away = data.monster(MoiaReach.MOIA).target();
		away.immune = (away.immune == null ? "" : away.immune) + "M";
		assertTrue(CombatCheckPlugin.meleeOut(away.immune));
		assertFalse("not a halberd either", CombatCheckPlugin.meleeReaches(away.immune, "Polearm"));
		assertEquals(0, SetCalc.perTick(obligator(data), melee(true), away, false), 0);
		SetCalc.Loadout crossbows = ascension("Diamond dragon bolts (e)", 122);
		assertEquals(SetCalc.perTick(crossbows, rigour(), middle, false), SetCalc.perTick(crossbows, rigour(), away, false), 0);
	}

	/**
	 * The Dagon'hai (the Elder and the two Monks, each with its two ids) have rows: melee reaches them, and the notices
	 * have a figure for each.
	 */
	@Test
	public void theDagonhaiHaveAFigure() throws IOException
	{
		StyleData data = new StyleData();
		for (int id : new int[]{16643, 16644, 16645, 16646, 16647, 16648})
		{
			SetCalc.Target t = data.monster(id).target();
			assertTrue("melee reaches " + id, CombatCheckPlugin.meleeReaches(t.immune, "Extending Chain Mace"));
			assertTrue("Obligator on " + id, SetCalc.perTick(obligator(data), melee(true), t, false) > 0);
			assertTrue("crossbows on " + id, SetCalc.perTick(ascension("Diamond dragon bolts (e)", 122), rigour(), t, false) > 0);
		}
	}
}
