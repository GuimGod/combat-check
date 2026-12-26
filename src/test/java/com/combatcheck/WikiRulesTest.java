/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

/**
 * Whole figures worked by hand from the OSRS Wiki's rules: where the wiki's calculator, which the other tests compare with,
 * counts something else ({@link SetCalcTest#share}), and where none of their cases has the rule. Everything is at level 99
 * with no prayer and no potion.
 * <p>
 * The figure is the chance to land, times the mean of the hits that land, over the ticks between attacks. An attack roll
 * over the defence roll lands 1 - (defence + 2) / (2 * (attack + 1)) of the time, and a 0 rolled by an attack that landed
 * is a 1 (OSRS Wiki, Damage per second/Melee and Successful hit).
 */
public class WikiRulesTest
{
	private static final double DELTA = 1e-9;
	/** How often an attack roll of 11,000 beats the defence roll of 5,000 of {@link #meleeTarget}. */
	private static final double MELEE_LANDS = lands(11000, 5000);

	private static double lands(int attackRoll, int defenceRoll)
	{
		return 1 - (defenceRoll + 2) / (2.0 * (attackRoll + 1));
	}

	private static SetCalc.Player player()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.attack = p.strength = p.ranged = p.magic = 99;
		return p;
	}

	/** A bow with 100 of attack bonus and 80 of strength, an attack every 6 ticks, 5 on Rapid. */
	private static SetCalc.Loadout bow(String name)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = "Bow";
		l.speed = 6;
		l.ranged = 100;
		l.rangedStrength = 80;
		return l;
	}

	/** Defence 91 and a bonus of 36 against arrows: a defence roll of 100 x 100 = 10,000. */
	private static SetCalc.Target archeryTarget()
	{
		SetCalc.Target t = new SetCalc.Target();
		t.name = "A target";
		t.defenceLevel = 91;
		t.standard = 36;
		return t;
	}

	/** A staff on autocast with a Fire Surge, a max hit of 24: an attack roll of 108 x 64 = 6,912. */
	private static SetCalc.Loadout fireSurge(String name)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = "Staff";
		l.spell = 51;
		return l;
	}

	/** A weapon with one style, Accurate, with 36 of attack bonus: an attack roll of 110 x 100 = 11,000, every 4 ticks. */
	private static SetCalc.Loadout blade(String name, String type, int strength)
	{
		SetCalc.Loadout l = new SetCalc.Loadout();
		l.weaponName = name;
		l.category = "Blunt";
		l.speed = 4;
		l.styles = Collections.singletonList(new StyleData.Style("Pound", type, "Accurate"));
		l.stab = StyleCalc.STAB.equals(type) ? 36 : 0;
		l.slash = StyleCalc.SLASH.equals(type) ? 36 : 0;
		l.crush = StyleCalc.CRUSH.equals(type) ? 36 : 0;
		l.strength = strength;
		return l;
	}

	/** Defence 91 and a bonus of -14 against melee: a defence roll of 100 x 50 = 5,000. */
	private static SetCalc.Target meleeTarget()
	{
		SetCalc.Target t = new SetCalc.Target();
		t.name = "A target";
		t.defenceLevel = 91;
		t.stab = t.slash = t.crush = -14;
		return t;
	}

	/**
	 * The Hueycoatl's tail with a max hit of (107 x 120 + 320) / 640 = 20. A hit over the cap deals the cap (OSRS Wiki,
	 * Maximum damage cap and The Hueycoatl/Strategies): 9 with crush the highest attack bonus, when a miss deals 1, and 4
	 * without, when a miss deals nothing. The calculator takes every hit down to a random one up to the cap instead.
	 */
	@Test
	public void aHitOnTheHueycoatlsTailDealsTheCap()
	{
		SetCalc.Target tail = meleeTarget();
		tail.hueycoatlTail = true;
		SetCalc.Loadout mace = blade("Inquisitor's mace", StyleCalc.CRUSH, 56);
		// 1 for the 0, then 1 to 8, then twelve hits (9 to 20) of 9
		double withCrush = (1 + 36 + 12 * 9) / 21.0;
		assertEquals((MELEE_LANDS * withCrush + (1 - MELEE_LANDS)) / 4, SetCalc.perTick(mace, player(), tail, false), DELTA);
		// the same crush attack with stab the highest bonus worn: 1 for the 0, then 1 to 3, then seventeen hits of 4
		mace.stab = 37;
		double without = (1 + 6 + 17 * 4) / 21.0;
		assertEquals(MELEE_LANDS * without / 4, SetCalc.perTick(mace, player(), tail, false), DELTA);
	}

	/**
	 * The same tail with two hits: each that misses deals its own 1. The Glacial temotli's max hit of 20 is two hits of up
	 * to 10: 1 for the 0, 1 to 8, then two hits (9 and 10) of 9, over 11.
	 */
	@Test
	public void eachHitThatMissesTheTailDealsItsOwnOne()
	{
		SetCalc.Target tail = meleeTarget();
		tail.hueycoatlTail = true;
		double hit = (1 + 36 + 2 * 9) / 11.0;
		assertEquals(2 * (MELEE_LANDS * hit + (1 - MELEE_LANDS)) / 4,
			SetCalc.perTick(blade("Glacial temotli", StyleCalc.CRUSH, 56), player(), tail, false), DELTA);
	}

	/**
	 * The Tormented Demon's fire shield leaves four fifths of a hit, rounded down, and the wiki gives no least hit: a hit of
	 * 1 deals nothing, where the calculator leaves 1. From a max hit of 20, with the 0 a 1:
	 * 0 0 1 2 3 4 4 5 6 7 8 8 9 10 11 12 12 13 14 15 16 = 160 over 21 hits.
	 */
	@Test
	public void nothingIsLeftOfAHitOfOneUnderTheFireShield()
	{
		SetCalc.Target demon = meleeTarget();
		demon.fireShield = true;
		assertEquals(MELEE_LANDS * 160 / 21 / 4,
			SetCalc.perTick(blade("Inquisitor's mace", StyleCalc.CRUSH, 56), player(), demon, false), DELTA);
	}

	/**
	 * Duke Sucellus takes 70% of a demonbane weapon's bonus (OSRS Wiki, Duke Sucellus and Demon (attribute)): of the Burning
	 * claws' 5%, 3.5%. A roll of 11,000 is 11,385, and a max hit of (107 x 171 + 320) / 640 = 29 is 29 x 1.035 = 30. With
	 * the 3% the calculator rounds it down to it would stay 29.
	 */
	@Test
	public void aDemonsShareOfADemonbaneWeaponIsNotRounded() throws IOException
	{
		SetCalc.Target duke = meleeTarget();
		duke.demon = true;
		duke.demonbane = new StyleData().monster(12191).demonbane;
		assertEquals(70, duke.demonbane);
		assertEquals(lands(11385, 5000) * (1 + 465) / 31 / 4,
			SetCalc.perTick(blade("Burning claws", StyleCalc.SLASH, 107), player(), duke, false), DELTA);
	}

	/**
	 * The Scorching bow's 30% is added to an imbued Slayer helmet's 15%, 45% in all (OSRS Wiki, Scorching bow): a max hit of
	 * 24 is 34. On Duke Sucellus only the bow's own part is cut, to 21%, and the two make 36%: 24 x 1.36 = 32. No page has the
	 * two together: the calculator leaves the whole 45%. The accuracy is the helmet's and then the bow's, each rounded down:
	 * 17,548 x 1.15 = 20,180, and x 1.3 = 26,234 or x 1.21 = 24,417.
	 */
	@Test
	public void theScorchingBowAddsWhatTheDemonTakesToTheHelmet()
	{
		SetCalc.Loadout l = bow("Scorching bow");
		l.mask = SetEffects.MASK_IMBUED;
		SetCalc.Target demon = archeryTarget();
		demon.demon = true;
		demon.onTask = true;
		assertEquals(lands(26234, 10000) * (1 + 595) / 35 / 5, SetCalc.perTick(l, player(), demon, false), DELTA);
		demon.demonbane = 70;
		assertEquals(lands(24417, 10000) * (1 + 528) / 33 / 5, SetCalc.perTick(l, player(), demon, false), DELTA);
	}

	/**
	 * The Hueycoatl's tail with a bow and with a spell, crush the highest bonus worn: of 0 to 24, 1 for the 0, 1 to 8, then
	 * sixteen hits (9 to 24) of 9, and 1 for a miss. With the bow's own bonus the highest the cap is 4 and a miss is nothing.
	 */
	@Test
	public void theTailsMissesCountForEveryClass()
	{
		SetCalc.Target tail = archeryTarget();
		tail.hueycoatlTail = true;
		SetCalc.Loadout l = bow("Magic shortbow");
		double hit = (1 + 36 + 16 * 9) / 25.0;
		double lands = lands(17548, 10000);
		l.crush = 101;
		assertEquals((lands * hit + (1 - lands)) / 5, SetCalc.perTick(l, player(), tail, false), DELTA);
		l.crush = 0;
		assertEquals(lands * (1 + 6 + 21 * 4) / 25 / 5, SetCalc.perTick(l, player(), tail, false), DELTA);
		SetCalc.Loadout staff = fireSurge("Staff of fire");
		staff.crush = 1;
		lands = lands(6912, 9 * 64);
		assertEquals((lands * hit + (1 - lands)) / 5, SetCalc.perTick(staff, player(), tail, false), DELTA);
	}

	/**
	 * The tail with the Dual macuahuitl, whose second hit is only rolled when the first lands (OSRS Wiki, Dual macuahuitl):
	 * two hits of up to 10, each 55 / 11 = 5 on average when it lands and 1 when it does not.
	 */
	@Test
	public void aHitNotRolledDealsNothingToTheTail()
	{
		SetCalc.Target tail = meleeTarget();
		tail.hueycoatlTail = true;
		double one = MELEE_LANDS * 5 + (1 - MELEE_LANDS);
		assertEquals((one + MELEE_LANDS * one) / 4,
			SetCalc.perTick(blade("Dual macuahuitl", StyleCalc.CRUSH, 56), player(), tail, false), DELTA);
	}

	/**
	 * The tail with weapons of more than one hit or roll. The Scythe of vitur's three hits on a large monster, each with its
	 * own 1 when it misses: of up to 20 (145 over 21), of up to 10 (55 over 11) and of up to 5 (16 over 6). The Obligator's
	 * Thrust is one hit, the best of two damage rolls here: k has (2k + 1) chances in 441, so 1 has 1 + 3, 2 to 8 their
	 * own 2k + 1, and 9 all the others, 441 - 81.
	 */
	@Test
	public void theTailWithMoreHitsAndMoreRolls()
	{
		SetCalc.Target tail = meleeTarget();
		tail.hueycoatlTail = true;
		tail.size = 3;
		double three = 145 / 21.0 + 5 + 16 / 6.0;
		assertEquals((MELEE_LANDS * three + 3 * (1 - MELEE_LANDS)) / 4,
			SetCalc.perTick(blade("Scythe of vitur", StyleCalc.CRUSH, 56), player(), tail, false), DELTA);
		tail.size = 1;
		assertEquals(2, ArchiveItems.obligatorRolls(tail.stab, tail.slash, tail.crush));
		double best = 1 * 4;
		for (int k = 2; k <= 8; k++)
		{
			best += k * (2 * k + 1);
		}
		best = (best + 9 * (441 - 81)) / 441;
		SetCalc.Loadout thrust = blade("Obligator", StyleCalc.STAB, 56);
		thrust.crush = 37;
		assertEquals((MELEE_LANDS * best + (1 - MELEE_LANDS)) / 4, SetCalc.perTick(thrust, player(), tail, false), DELTA);
	}

	/**
	 * Verzik Vitur's first phase (OSRS Wiki, Maximum damage cap): a melee hit over 10 is rolled again from 0 to 10, 5 on
	 * average, and one over 3 of the others from 0 to 3, 1.5 on average.
	 */
	@Test
	public void aHitOverTheLimitOfVerziksFirstPhaseIsRolledAgain()
	{
		SetCalc.Target verzik = meleeTarget();
		verzik.verzikP1 = true;
		assertEquals(MELEE_LANDS * (1 + 55 + 10 * 5) / 21 / 4,
			SetCalc.perTick(blade("Abyssal bludgeon", StyleCalc.CRUSH, 56), player(), verzik, false), DELTA);
		verzik.standard = 36;
		double others = (1 + 6 + 21 * 1.5) / 25;
		assertEquals(lands(17548, 10000) * others / 5, SetCalc.perTick(bow("Magic shortbow"), player(), verzik, false), DELTA);
		assertEquals(lands(6912, 9 * 64) * others / 5, SetCalc.perTick(fireSurge("Staff of fire"), player(), verzik, false),
			DELTA);
	}

	/**
	 * The Respiratory systems of the Abyssal Sire (OSRS Wiki, Respiratory system): a hit is at least half the max hit, 10 to
	 * 20 of a max hit of 20, and one that lands with a demonbane weapon kills it. The Arclight's 70% on a demon makes the
	 * roll 18,700, and the Scorching bow's 30% makes 17,548 one of 22,812.
	 */
	@Test
	public void theRespiratorySystems() throws IOException
	{
		StyleData.Monster system = new StyleData().monster(5914);
		assertTrue(system.target().leastHalfMax && system.target().demonbaneKills);
		SetCalc.Target t = meleeTarget();
		t.leastHalfMax = t.demonbaneKills = t.demon = true;
		t.hitpoints = 50;
		t.standard = 36;
		assertEquals(MELEE_LANDS * 15 / 4,
			SetCalc.perTick(blade("Abyssal bludgeon", StyleCalc.CRUSH, 56), player(), t, false), DELTA);
		assertEquals("two hits of 5 to 10", 2 * MELEE_LANDS * 7.5 / 4,
			SetCalc.perTick(blade("Glacial temotli", StyleCalc.CRUSH, 56), player(), t, false), DELTA);
		assertEquals(lands(17548, 10000) * 18 / 5, SetCalc.perTick(bow("Magic shortbow"), player(), t, false), DELTA);
		assertEquals(lands(6912, 9 * 64) * 18 / 5, SetCalc.perTick(fireSurge("Staff of fire"), player(), t, false), DELTA);
		assertEquals(lands(18700, 5000) * 50 / 4,
			SetCalc.perTick(blade("Arclight", StyleCalc.SLASH, 56), player(), t, false), DELTA);
		assertEquals(lands(22812, 10000) * 50 / 5, SetCalc.perTick(bow("Scorching bow"), player(), t, false), DELTA);
	}

	/**
	 * An ice spell that holds the Matomenos and the warband lands every time from 140 of magic attack bonus (OSRS Wiki, Nylocas
	 * Matomenos), counted at the Magic level without a boost: (99 + 9) x (140 + 64) = 22,032. Under it no page gives the
	 * chance, and there is no figure. Ice Barrage: a max hit of 30, 1 for the 0 and 465 over 31 hits.
	 */
	@Test
	public void aFreezeAlwaysLandsFromTheRollGiven()
	{
		SetCalc.Target matomenos = meleeTarget();
		matomenos.magicLevel = 200;
		matomenos.freezeThreshold = 140;
		SetCalc.Loadout staff = fireSurge("Kodai wand");
		staff.spell = 46;
		staff.magic = 140;
		SetCalc.Player p = player();
		p.magicUnboosted = 99;
		assertEquals(466 / 31.0 / 5, SetCalc.perTick(staff, p, matomenos, false), DELTA);
		staff.magic = 139;
		assertEquals(-1, SetCalc.perTick(staff, p, matomenos, false), 0);
		// Ice Rush, Burst and Blitz as Ice Barrage: 16, 22 and 26
		int[][] others = {{34, 16}, {38, 22}, {42, 26}};
		for (int[] ice : others)
		{
			staff.spell = ice[0];
			staff.magic = 139;
			assertEquals("spell " + ice[0], -1, SetCalc.perTick(staff, p, matomenos, false), 0);
			staff.magic = 140;
			assertEquals("spell " + ice[0], (1 + ice[1] * (ice[1] + 1) / 2) / (ice[1] + 1.0) / 5,
				SetCalc.perTick(staff, p, matomenos, false), DELTA);
		}
		staff.spell = 46;
		// 13 levels of boost: (112 + 9) x (119 + 64) = 22,143, and a point less of bonus is 22,022
		p.magic = 112;
		staff.magic = 119;
		assertEquals(466 / 31.0 / 5, SetCalc.perTick(staff, p, matomenos, false), DELTA);
		staff.magic = 118;
		assertEquals(-1, SetCalc.perTick(staff, p, matomenos, false), 0);
		// a spell that does not hold it, fire or water, rolls as on any monster: 108 x 182 = 19,656 against 209 x 64 = 13,376
		p.magic = 99;
		for (int spell : new int[]{51, 49})
		{
			staff.spell = spell;
			assertEquals(lands(19656, 13376) * 301 / 25 / 5, SetCalc.perTick(staff, p, matomenos, false), DELTA);
		}
	}

	/**
	 * Xarth's corpse is held by an ice spell from 75 (OSRS Wiki, Corpse (Xarth)), 108 x 139 = 15,012, and by a water spell
	 * too, which has 40% more accuracy and damage on it for its weakness: 108 x 100 x 1.4 = 15,120 is enough, 108 x 99 x 1.4 =
	 * 14,968 is not. A Water Surge at Magic 99 has the 24 of a Fire Surge: 24 + 9 = 33, and at least 40% of it, 13. A Water
	 * Blast's 16 are 22, and 24 with the Tome of water: at least 40% of the 24, 9.
	 */
	@Test
	public void waterHoldsXarthsCorpse() throws IOException
	{
		SetCalc.Target corpse = new StyleData().monster(16687).target();
		SetCalc.Loadout staff = fireSurge("Kodai wand");
		staff.spell = 46;
		staff.magic = 75;
		assertEquals(466 / 31.0 / 5, SetCalc.perTick(staff, player(), corpse, false), DELTA);
		staff.magic = 74;
		assertEquals(-1, SetCalc.perTick(staff, player(), corpse, false), 0);
		staff.spell = 49;
		assertEquals("water", SetEffects.autocastElement(staff.spell));
		staff.magic = 36;
		assertEquals((13 + 33) / 2.0 / 5, SetCalc.perTick(staff, player(), corpse, false), DELTA);
		staff.spell = 10;
		staff.tome = "water";
		assertEquals((9 + 24) / 2.0 / 5, SetCalc.perTick(staff, player(), corpse, false), DELTA);
		staff.spell = 49;
		staff.tome = null;
		staff.magic = 35;
		assertEquals(-1, SetCalc.perTick(staff, player(), corpse, false), 0);
		// a fire spell does not hold it: 108 x 99 = 10,692 against 109 x 64 = 6,976
		staff.spell = 51;
		assertEquals(lands(10692, 6976) * 301 / 25 / 5, SetCalc.perTick(staff, player(), corpse, false), DELTA);
	}

	/** The least magic attack bonus from which this staff's spell always holds the monster. */
	private static int leastToHold(SetCalc.Loadout staff, int prayer, int level, int boost, SetCalc.Target t)
	{
		SetCalc.Player p = player();
		p.magicUnboosted = level;
		p.magic = level + boost;
		p.prayerMagic = prayer;
		staff.magic = -64;
		while (SetCalc.perTick(staff, p, t, false) < 0)
		{
			staff.magic++;
		}
		return staff.magic;
	}

	/**
	 * The bonuses the wiki's table asks for at Magic 99 (OSRS Wiki, Nylocas Matomenos): with Mystic Vigour (18%) or Augury
	 * (25%), an imbued heart (10 levels) or a saturated one (13), and then the same with the Ice ancient sceptre, whose ice
	 * spells have 10% more accuracy. Its rows with the Void set are left out. They have the 45% before the 9, and ask for 81
	 * with no prayer where the order used here, which fits the berserker's page, asks for 78.
	 */
	@Test
	public void theBonusThatHoldsAMatomenos() throws IOException
	{
		SetCalc.Target matomenos = new StyleData().monster(8366).target();
		int[][] table = {{100, 0, 140, 122}, {125, 0, 103, 88}, {100, 10, 123, 106}, {125, 10, 88, 75}, {100, 13, 119, 102},
			{125, 13, 84, 71}, {118, 0, 113, 0}, {118, 10, 97, 0}, {118, 13, 93, 0}};
		for (int[] k : table)
		{
			for (int sceptre = 0; sceptre <= 1; sceptre++)
			{
				if (k[2 + sceptre] == 0)
				{
					continue; // not in the table
				}
				SetCalc.Loadout staff = fireSurge(sceptre == 1 ? "Ice ancient sceptre" : "Kodai wand");
				staff.spell = 46;
				assertEquals(staff.weaponName + ", prayer " + k[0] + ", boost " + k[1], k[2 + sceptre],
					leastToHold(staff, k[0], 99, k[1], matomenos));
			}
		}
	}

	/**
	 * The same table for Xarth's corpse (OSRS Wiki, Corpse (Xarth)), at Magic 99 and 93, with no prayer, Mystic Might, Mystic
	 * Vigour and Augury: water spells, with a Twinflame staff (a smoke staff), with a Tome of water, with both, then ice spells
	 * with the Ice ancient sceptre and with any other staff. Two figures of the table do not fit the page's own threshold,
	 * 108 x 139 = 15,012 at Magic 99. With the sceptre and Vigour it has 45, and 125 x 109 x 1.1 = 14,987 is not enough. With
	 * the tome and Augury its note has the levels that need 7 and those that need 8 the other way round: 132 x 71 x 1.6 =
	 * 14,995 is not enough either.
	 */
	@Test
	public void theBonusThatHoldsACorpse() throws IOException
	{
		SetCalc.Target corpse = new StyleData().monster(16687).target();
		int[] prayers = {100, 115, 118, 125};
		int[] levels = {99, 93};
		int[][][] table = {
			{{36, 24, 22, 18}, {29, 19, 17, 12}, {23, 13, 12, 8}, {17, 8, 6, 3}, {63, 48, 46, 40}, {75, 60, 57, 50}},
			{{36, 25, 22, 18}, {29, 19, 17, 12}, {23, 14, 12, 7}, {17, 8, 6, 2}, {63, 49, 46, 40}, {75, 60, 57, 50}}};
		for (int level = 0; level < levels.length; level++)
		{
			for (int row = 0; row < 6; row++)
			{
				SetCalc.Loadout staff = fireSurge(row == 1 || row == 3 ? "Twinflame staff" : row == 4 ? "Ice ancient sceptre (l)"
					: "Kodai wand");
				staff.spell = row < 4 ? 49 : 46;
				staff.tome = row == 2 || row == 3 ? "water" : null;
				for (int i = 0; i < prayers.length; i++)
				{
					assertEquals("Magic " + levels[level] + ", row " + row + ", prayer " + prayers[i], table[level][row][i],
						leastToHold(staff, prayers[i], levels[level], 0, corpse));
				}
			}
		}
	}

	/**
	 * The Fremennik warband berserker (its page on the OSRS Wiki) takes the max hit of every spell, and every one lands, with a
	 * negative bonus too, but Ice Barrage, which has to hold him: from 140, from 104 with Augury, and from 52 with Augury and
	 * the Elite Void set, whose 5% makes its 30 a 31. At Magic 99 the 104 are 103: 132 x 167 = 22,044.
	 */
	@Test
	public void iceOnTheWarbandsBerserker() throws IOException
	{
		SetCalc.Target berserker = new StyleData().monster(12816).target();
		SetCalc.Loadout staff = fireSurge("Kodai wand");
		staff.magic = -60;
		assertEquals(24 / 5.0, SetCalc.perTick(staff, player(), berserker, false), DELTA);
		int[][] others = {{34, 16}, {38, 22}, {42, 26}};
		for (int[] ice : others)
		{
			staff.spell = ice[0];
			assertEquals("spell " + ice[0], ice[1] / 5.0, SetCalc.perTick(staff, player(), berserker, false), DELTA);
		}
		staff.spell = 46;
		staff.magic = 140;
		assertEquals(30 / 5.0, SetCalc.perTick(staff, player(), berserker, false), DELTA);
		staff.magic = 139;
		assertEquals(-1, SetCalc.perTick(staff, player(), berserker, true), 0);
		SetCalc.Player augury = player();
		augury.prayerMagic = 125;
		staff.magic = 103;
		assertEquals(30 / 5.0, SetCalc.perTick(staff, augury, berserker, false), DELTA);
		staff.magic = 102;
		assertEquals(-1, SetCalc.perTick(staff, augury, berserker, true), 0);
		staff.voidMagic = 2;
		staff.magic = 52;
		assertEquals(31 / 5.0, SetCalc.perTick(staff, augury, berserker, false), DELTA);
		staff.magic = 51;
		assertEquals(-1, SetCalc.perTick(staff, augury, berserker, true), 0);
	}

	/**
	 * Xarth's magic defence is rolled with his Defence, 170, and not with his Magic, 350 (OSRS Wiki, Magic): with the 205 of
	 * his magic defence bonus, 179 x 269 = 48,151 against the 6,912 of a Fire Surge.
	 */
	@Test
	public void magicOnXarthGoesByHisDefence() throws IOException
	{
		SetCalc.Target xarth = new StyleData().monster(16684).target();
		assertEquals(6912 / (2 * 48152.0) * 301 / 25 / 5, SetCalc.perTick(fireSurge("Staff of fire"), player(), xarth, false),
			DELTA);
	}

	/**
	 * A doused corpse of Xarth's fight (OSRS Wiki, Corpse (Xarth)): every crush attack and every shot of a light ranged weapon
	 * deals its max hit, 20 and 24, the others hit as they do anywhere. A fire spell sets it alight again and deals at least
	 * 40% of its max hit: on a weakness of 100%, 19 to 48, with a roll of 2 x 6,912 = 13,824 against 109 x 64 = 6,976.
	 */
	@Test
	public void aDousedCorpse() throws IOException
	{
		SetCalc.Target doused = new StyleData().monster(16688).target();
		assertEquals(20 / 4.0, SetCalc.perTick(blade("Abyssal bludgeon", StyleCalc.CRUSH, 56), player(), doused, false), DELTA);
		// 109 x 44 = 4,796 of defence against slash and light ranged, 109 x 144 = 15,696 against arrows
		assertEquals(lands(11000, 4796) * 211 / 21 / 4,
			SetCalc.perTick(blade("Abyssal whip", StyleCalc.SLASH, 56), player(), doused, false), DELTA);
		SetCalc.Loadout thrown = bow("Dragon knife");
		thrown.category = "Thrown";
		assertEquals(24 / 5.0, SetCalc.perTick(thrown, player(), doused, false), DELTA);
		assertEquals(lands(17548, 15696) * 301 / 25 / 5, SetCalc.perTick(bow("Magic shortbow"), player(), doused, false), DELTA);
		assertEquals(lands(13824, 6976) * (19 + 48) / 2 / 5,
			SetCalc.perTick(fireSurge("Staff of fire"), player(), doused, false), DELTA);
		SetCalc.Loadout water = fireSurge("Staff of water");
		water.spell = 49;
		assertEquals("no least hit on one that is doused already", 6912 / (2 * 6977.0) * 301 / 25 / 5,
			SetCalc.perTick(water, player(), doused, false), DELTA);
	}

	/**
	 * Crush deals its max hit, 20, to the husks and the weakened parasites of Phosani's Nightmare every time (OSRS Wiki,
	 * Phosani's Nightmare). Slash rolls against a husk's 29 x 84 = 2,436 as anywhere, and crush so against a husk of the
	 * Nightmare of a group and against 69 x 84 = 5,796 of a parasite not weakened yet.
	 */
	@Test
	public void crushOnPhosanisHusksAndParasites() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Loadout maul = blade("Elder maul", StyleCalc.CRUSH, 56);
		for (int id : new int[]{9466, 9467, 9469})
		{
			assertEquals("npc " + id, 20 / 4.0, SetCalc.perTick(maul, player(), data.monster(id).target(), false), DELTA);
			assertEquals("npc " + id, 20, style(data.monster(id), StyleCalc.CRUSH), DELTA);
			// 20 hitpoints in one attack, a parasite's 55 in three
			assertEquals("npc " + id, id == 9469 ? 12 : 4, SetCalc.ticksToKill(maul, player(), data.monster(id).target()), DELTA);
		}
		assertEquals(lands(11000, 2436) * 211 / 21 / 4,
			SetCalc.perTick(blade("Abyssal whip", StyleCalc.SLASH, 56), player(), data.monster(9466).target(), false), DELTA);
		assertEquals(lands(11000, 2436) * 211 / 21 / 4, SetCalc.perTick(maul, player(), data.monster(9454).target(), false), DELTA);
		assertEquals(lands(11000, 5796) * 211 / 21 / 4, SetCalc.perTick(maul, player(), data.monster(9468).target(), false), DELTA);
	}

	/** What the attack style reminder counts of an attack of this type, with the same 36 of attack bonus and 56 of strength. */
	private static double style(StyleData.Monster monster, String type)
	{
		StyleCalc.Input in = new StyleCalc.Input();
		in.attackLevel = in.strengthLevel = 99;
		in.prayerAttack = in.prayerStrength = 100;
		in.stab = in.slash = in.crush = 36;
		in.strength = 56;
		in.bonusNumerator = in.bonusDenominator = 1;
		SetCalc.Target t = monster.target();
		in.npcId = t.npcId;
		in.defenceLevel = t.defenceLevel;
		in.defenceStab = t.stab;
		in.defenceSlash = t.slash;
		in.defenceCrush = t.crush;
		return StyleCalc.expectedHit(in, type, "Accurate");
	}

	/** Every attack deals its max hit to the baboons of Ba-Ba's fight (OSRS Wiki, Baboon): 20 in melee, 24 of an arrow and a spell. */
	@Test
	public void anythingOnBaBasBaboons() throws IOException
	{
		SetCalc.Target baboon = new StyleData().monster(11781).target();
		assertEquals(20 / 4.0, SetCalc.perTick(blade("Abyssal whip", StyleCalc.SLASH, 56), player(), baboon, false), DELTA);
		assertEquals(24 / 5.0, SetCalc.perTick(bow("Magic shortbow"), player(), baboon, false), DELTA);
		assertEquals(24 / 5.0, SetCalc.perTick(fireSurge("Staff of fire"), player(), baboon, false), DELTA);
		// one attack takes its 10 hitpoints
		assertEquals(4, SetCalc.ticksToKill(blade("Abyssal whip", StyleCalc.SLASH, 56), player(), baboon), DELTA);
		assertEquals(5, SetCalc.ticksToKill(bow("Magic shortbow"), player(), baboon), DELTA);
		assertEquals(5, SetCalc.ticksToKill(fireSurge("Staff of fire"), player(), baboon), DELTA);
		SetCalc.Loadout sanguinesti = new SetCalc.Loadout();
		sanguinesti.weaponName = "Sanguinesti staff";
		sanguinesti.category = "Powered Staff";
		sanguinesti.speed = 4;
		assertEquals(4, SetCalc.ticksToKill(sanguinesti, player(), baboon), DELTA);
	}

	/**
	 * The Brimstone ring: one spell in four meets a defence roll a tenth lower (OSRS Wiki, Brimstone ring), 9,000 of 10,000.
	 * Nothing for an arrow or a blade.
	 */
	@Test
	public void theBrimstoneRing()
	{
		SetCalc.Target t = archeryTarget();
		t.magicLevel = 91;
		t.magic = 36;
		SetCalc.Loadout staff = fireSurge("Staff of fire");
		double without = 6912 / (2 * 10001.0) * 301 / 25 / 5;
		assertEquals(without, SetCalc.perTick(staff, player(), t, false), DELTA);
		SetEffects.wornSets(staff, Arrays.asList("Staff of fire", "Brimstone ring"));
		assertEquals(0.75 * without + 0.25 * 6912 / (2 * 9001.0) * 301 / 25 / 5, SetCalc.perTick(staff, player(), t, false), DELTA);
		for (SetCalc.Loadout other : new SetCalc.Loadout[]{bow("Magic shortbow"), blade("Abyssal whip", StyleCalc.SLASH, 56)})
		{
			double figure = SetCalc.perTick(other, player(), t, false);
			SetEffects.wornSets(other, Collections.singletonList("Brimstone ring"));
			assertEquals(other.weaponName, figure, SetCalc.perTick(other, player(), t, false), 0);
		}
	}

	/**
	 * Shield Bash under the monsters' own limits, with a max hit of 20 and a roll of 11,000 x 6 / 5 = 13,200: on Verzik's first
	 * phase a hit over 10 is rolled again from 0 to 10 (OSRS Wiki, Maximum damage cap), and the Hueycoatl's tail takes 9 at
	 * most and 1 of a miss. On Zulrah, with a max hit of 67, a hit over 50 is rolled again from 45 to 50. The line gives the
	 * most one hit may deal there, not the mean of the second roll.
	 */
	@Test
	public void shieldBashUnderTheMonstersLimits() throws IOException
	{
		SetCalc.Loadout bulwark = blade("Dinh's bulwark", StyleCalc.CRUSH, 56);
		// 29 x 84 = 2,436 of defence
		double[] verzik = SetCalc.bulwarkSpec(bulwark, player(), new StyleData().monster(8370).target());
		assertEquals(lands(13200, 2436) * (1 + 55 + 10 * 5) / 21, verzik[0], DELTA);
		assertEquals(10, verzik[1], 0);
		SetCalc.Target tail = meleeTarget();
		tail.hueycoatlTail = true;
		double[] onTail = SetCalc.bulwarkSpec(bulwark, player(), tail);
		double chance = lands(13200, 5000);
		assertEquals(chance * (1 + 45 + 11 * 9) / 21 + (1 - chance), onTail[0], DELTA);
		assertEquals(9, onTail[1], 0);
		SetCalc.Target zulrah = meleeTarget();
		zulrah.name = "Zulrah";
		double[] onZulrah = SetCalc.bulwarkSpec(blade("Dinh's bulwark", StyleCalc.CRUSH, 336), player(), zulrah);
		assertEquals(chance * (1 + 1275 + 17 * 47.5) / 68, onZulrah[0], DELTA);
		assertEquals(50, onZulrah[1], 0);
		double[] any = SetCalc.bulwarkSpec(bulwark, player(), meleeTarget());
		assertEquals(chance * 211 / 21, any[0], DELTA);
		assertEquals(20, any[1], 0);
	}

	/**
	 * Every ranged attack deals the Judge of Yama its max hit, a ruby bolt's effect included: 22% of his 400 hitpoints with a
	 * Zaryte crossbow, 88 at first and less as they go down. The time is counted from full health, so with ruby bolts (e) it is
	 * not put as chances however few he has left; with no bolt's effect it is.
	 */
	@Test
	public void theTimeWithRubyBolts() throws IOException
	{
		SetCalc.Target judge = new StyleData().monster(14180).target();
		SetCalc.Loadout crossbow = bow("Zaryte crossbow");
		crossbow.category = "Crossbow";
		assertTrue(SetCalc.ticksToKill(crossbow, player(), judge) > 0);
		crossbow.bolt = SetCalc.RUBY;
		for (int left : new int[]{400, 200, 20})
		{
			judge.hitpointsNow = left;
			assertTrue("" + left, Double.isNaN(SetCalc.ticksToKill(crossbow, player(), judge)));
		}
	}

	/**
	 * What a monster does to a crush attack it does to Shield Bash, with a max hit of 20: the husks of Phosani's Nightmare, Ba-Ba's
	 * baboons and an Acidic Araxyte (crush the highest attack bonus) take it every time, the Corporeal Beast half of each hit (0
	 * to 10, 100 over the 21 rolls) and the Slagilith a third (63 over them).
	 */
	@Test
	public void shieldBashAsAnyCrushAttack() throws IOException
	{
		StyleData data = new StyleData();
		SetCalc.Loadout bulwark = blade("Dinh's bulwark", StyleCalc.CRUSH, 56);
		for (int id : new int[]{9466, 9467, 9469, 11781, 13675})
		{
			double[] hit = SetCalc.bulwarkSpec(bulwark, player(), data.monster(id).target());
			assertEquals("npc " + id, 20, hit[0], DELTA);
			assertEquals("npc " + id, 20, hit[1], 0);
		}
		// a hit kills a Flower and Scurrius's Giant rats: their hitpoints
		for (int[] k : new int[][]{{8584, 10}, {7223, 15}})
		{
			double[] hit = SetCalc.bulwarkSpec(bulwark, player(), data.monster(k[0]).target());
			assertEquals("npc " + k[0], k[1], hit[0], DELTA);
			assertEquals("npc " + k[0], k[1], hit[1], 0);
		}
		SetCalc.Target beast = meleeTarget();
		beast.name = "Corporeal Beast";
		double[] halved = SetCalc.bulwarkSpec(bulwark, player(), beast);
		assertEquals(lands(13200, 5000) * 100 / 21, halved[0], DELTA);
		assertEquals(10, halved[1], 0);
		SetCalc.Target slagilith = data.monster(1362).target();
		double[] third = SetCalc.bulwarkSpec(bulwark, player(), slagilith);
		assertEquals(lands(13200, (slagilith.defenceLevel + 9) * (slagilith.crush + 64)) * 63 / 21, third[0], DELTA);
		assertEquals(6, third[1], 0);
	}

	/**
	 * The Royal Titans' elementals take the max hit of a spell that lands (OSRS Wiki, Fire elemental (Royal Titans)): the
	 * magic attack bonus and 30, in percent, and Wind Strike always. A Water Surge's 24 are 48 on a weakness of 100%.
	 */
	@Test
	public void spellsOnTheTitansElementals() throws IOException
	{
		SetCalc.Target elemental = new StyleData().monster(14150).target();
		SetCalc.Loadout staff = fireSurge("Staff of water");
		staff.spell = 1;
		assertEquals("Wind Strike", 8 / 5.0, SetCalc.perTick(staff, player(), elemental, false), DELTA);
		staff.spell = 49;
		assertEquals(0.3 * 48 / 5, SetCalc.perTick(staff, player(), elemental, false), DELTA);
		staff.magic = 40;
		assertEquals(0.7 * 48 / 5, SetCalc.perTick(staff, player(), elemental, false), DELTA);
		staff.magic = 70;
		assertEquals(48 / 5.0, SetCalc.perTick(staff, player(), elemental, false), DELTA);
	}

	/**
	 * The Chaos gauntlets add 3 to the max hit of the bolt spells (OSRS Wiki, Chaos gauntlets), beside the Elemental amulet's 2
	 * (OSRS Wiki, Maximum magic hit): a Fire Bolt's 12 are 15 and 17. Nothing for a strike's 8, a blast's 16 or a trident.
	 * The 3 come before the magic damage and before the weakness: with 15% of the one and 50% of the other, 15 x 1.15 = 17 and
	 * 7 more, a max hit of 24, with a roll of 6,912 + 3,456.
	 */
	@Test
	public void theChaosGauntletsAreForTheBolts()
	{
		double lands = lands(6912, 100 * 50);
		SetCalc.Target t = meleeTarget();
		t.magicLevel = 91;
		t.magic = -14;
		SetCalc.Loadout l = fireSurge("Staff of fire");
		SetEffects.wornSets(l, Collections.singletonList("Chaos gauntlets"));
		for (int spell = 5; spell <= 8; spell++)
		{
			l.spell = spell;
			assertEquals("bolt " + spell, lands * (1 + 120) / 16 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		}
		SetEffects.wornSets(l, Arrays.asList("Chaos gauntlets", "Elemental amulet"));
		assertEquals(lands * (1 + 153) / 18 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		SetEffects.wornSets(l, Collections.singletonList("Chaos gauntlets"));
		l.spell = 8;
		l.magicDamage = 15;
		t.weakness = "fire";
		t.weaknessSeverity = 50;
		assertEquals(lands(6912 + 3456, 100 * 50) * (1 + 300) / 25 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		l.magicDamage = 0;
		t.weaknessSeverity = 0;
		l.spell = 4;
		assertEquals("Fire Strike", lands * (1 + 36) / 9 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		l.spell = 9;
		assertEquals("Wind Blast", lands * (1 + 136) / 17 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		SetCalc.Loadout trident = fireSurge("Trident of the seas");
		trident.category = "Powered Staff";
		trident.speed = 4;
		trident.spell = 8;
		double without = SetCalc.perTick(trident, player(), t, false);
		assertTrue(without > 0);
		SetEffects.wornSets(trident, Collections.singletonList("Chaos gauntlets"));
		assertEquals(without, SetCalc.perTick(trident, player(), t, false), 0);
	}

	/**
	 * The Dragon hunter crossbow on a dragon has 30% more accuracy and 25% more damage, and with an imbued Slayer helmet on a
	 * task the 15% are added to both (OSRS Wiki, Dragon hunter crossbow): 17,548 x 1.45 = 25,444 and 24 x 1.4 = 33. The
	 * calculator multiplies the accuracy instead.
	 */
	@Test
	public void theDragonHunterCrossbowAddsToTheHelmet()
	{
		SetCalc.Loadout l = bow("Dragon hunter crossbow");
		l.category = "Crossbow";
		SetCalc.Target dragon = archeryTarget();
		dragon.heavy = 36;
		dragon.dragon = true;
		dragon.onTask = true;
		assertEquals(lands(22812, 10000) * (1 + 465) / 31 / 5, SetCalc.perTick(l, player(), dragon, false), DELTA);
		l.mask = SetEffects.MASK_IMBUED;
		assertEquals(lands(25444, 10000) * (1 + 561) / 34 / 5, SetCalc.perTick(l, player(), dragon, false), DELTA);
	}

	/**
	 * Ruby bolts (e) on the Corporeal Beast: 6% of the shots deal 20% of its health now, halved before the cap of 100 (OSRS
	 * Wiki, Corporeal Beast/Strategies). At 2,000 that is 400, 200, the cap; at 600 it is 120 and 60, which the calculator
	 * leaves at 100. With a Zaryte crossbow 22%, 132 and 66. The other shots are halved too: of 0 to 24, 0 0 1 1 2 2 ... 11 11
	 * 12 = 144 over 25 hits.
	 */
	@Test
	public void rubyBoltsOnTheCorporealBeast()
	{
		SetCalc.Target corp = archeryTarget();
		corp.name = "Corporeal Beast";
		corp.heavy = 36;
		corp.hitpoints = 2000;
		SetCalc.Player p = player();
		p.hitpoints = 99;
		double shot = lands(17548, 10000) * 144 / 25;
		String[] names = {"Rune crossbow", "Rune crossbow", "Zaryte crossbow", "Zaryte crossbow"};
		int[] health = {2000, 600, 2000, 600};
		int[] effect = {100, 60, 110, 66};
		for (int i = 0; i < names.length; i++)
		{
			SetCalc.Loadout l = bow(names[i]);
			l.category = "Crossbow";
			l.bolt = SetCalc.RUBY;
			corp.hitpointsNow = health[i];
			assertEquals(names[i] + " at " + health[i], (0.06 * effect[i] + 0.94 * shot) / 5, SetCalc.perTick(l, p, corp, false),
				DELTA);
		}
	}

	/**
	 * A smoke staff adds 10% accuracy and damage to the spells of the standard spellbook alone (OSRS Wiki, Smoke battlestaff):
	 * a roll of 6,912 is 7,603 and a max hit of 24 is 26. Ice Barrage has nothing of it.
	 */
	@Test
	public void aSmokeStaffIsForTheStandardSpells()
	{
		SetCalc.Target t = meleeTarget();
		SetCalc.Loadout staff = fireSurge("Smoke battlestaff");
		assertEquals(lands(7603, 9 * 64) * 352 / 27 / 5, SetCalc.perTick(staff, player(), t, false), DELTA);
		staff.spell = 46;
		assertEquals(lands(6912, 9 * 64) * 466 / 31 / 5, SetCalc.perTick(staff, player(), t, false), DELTA);
	}

	/**
	 * The revenant bows in the Wilderness add their 50% to an imbued Slayer helmet's 15% (OSRS Wiki, Maximum ranged hit): a
	 * max hit of 24 is 24 x 1.65 = 39. The accuracy is 17,548 x 1.15 = 20,180, and x 1.5 = 30,270.
	 */
	@Test
	public void aRevenantBowAddsToTheHelmet()
	{
		SetCalc.Loadout l = bow("Craw's bow");
		l.mask = SetEffects.MASK_IMBUED;
		SetCalc.Target t = archeryTarget();
		t.onTask = true;
		t.inWilderness = true;
		assertEquals(lands(30270, 10000) * (1 + 780) / 40 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
	}

	/**
	 * The Amulet of avarice gives 20% more accuracy and damage on the revenants alone (its page on the OSRS Wiki): a roll of
	 * 13,200 and a max hit of 24, where another monster has 11,000 and 20.
	 */
	@Test
	public void avariceOnARevenant()
	{
		SetCalc.Loadout l = blade("Abyssal bludgeon", StyleCalc.CRUSH, 56);
		l.avarice = true;
		SetCalc.Target t = meleeTarget();
		assertEquals(MELEE_LANDS * (1 + 210) / 21 / 4, SetCalc.perTick(l, player(), t, false), DELTA);
		t.name = "Revenant dragon";
		assertEquals(lands(13200, 5000) * (1 + 300) / 25 / 4, SetCalc.perTick(l, player(), t, false), DELTA);
	}

	private static SetCalc.Target vampyre(int tier)
	{
		SetCalc.Target t = meleeTarget();
		t.vampyre = tier;
		return t;
	}

	/**
	 * A vampyre of tier 3 (OSRS Wiki, Vampyre (attribute)): only the silver weaponry of every tier harms it. The Blisterwood
	 * flail deals 25% more with 5% more accuracy (its page), a roll of 11,550; of a max hit of 20, each hit rounded down:
	 * 1 for the 0, 1 2 3 5 6 7 8 10 11 12 13 15 16 17 18 20 21 22 23 25 = 256 over 21 hits. On anything else it is a weapon
	 * like any other.
	 */
	@Test
	public void theBlisterwoodFlailOnAVampyre()
	{
		SetCalc.Loadout flail = blade("Blisterwood flail", StyleCalc.CRUSH, 56);
		assertEquals(lands(11550, 5000) * 256 / 21 / 4, SetCalc.perTick(flail, player(), vampyre(3), false), DELTA);
		assertEquals(MELEE_LANDS * 211 / 21 / 4, SetCalc.perTick(flail, player(), meleeTarget(), false), DELTA);
		SetCalc.Loadout other = blade("Abyssal bludgeon", StyleCalc.CRUSH, 56);
		assertEquals(0, SetCalc.perTick(other, player(), vampyre(3), false), 0);
		other.efaritay = true;
		assertEquals("the aid is for the first two tiers", 0, SetCalc.perTick(other, player(), vampyre(3), false), 0);
	}

	/**
	 * Efaritay's aid (OSRS Wiki, Efaritay's aid): a weapon that is not silver harms tier 2 with it, for half of each hit,
	 * rounded down: 0 0 1 1 2 2 ... 9 9 10 = 100 over 21 hits. With one that is, 15% more accuracy, a roll of 12,650, and 10%
	 * more damage: 1 for the 0, 1 to 9, 11 to 20 and 22 = 223. The same 10% comes to silver weaponry on tier 1 without it.
	 */
	@Test
	public void efaritaysAid()
	{
		SetCalc.Loadout other = blade("Abyssal bludgeon", StyleCalc.CRUSH, 56);
		assertEquals(0, SetCalc.perTick(other, player(), vampyre(2), false), 0);
		other.efaritay = true;
		assertEquals(MELEE_LANDS * 100 / 21 / 4, SetCalc.perTick(other, player(), vampyre(2), false), DELTA);
		SetCalc.Loadout silver = blade("Silver sickle (b)", StyleCalc.SLASH, 56);
		assertEquals(MELEE_LANDS * 211 / 21 / 4, SetCalc.perTick(silver, player(), vampyre(2), false), DELTA);
		assertEquals(MELEE_LANDS * 223 / 21 / 4, SetCalc.perTick(silver, player(), vampyre(1), false), DELTA);
		silver.efaritay = true;
		assertEquals(lands(12650, 5000) * 223 / 21 / 4, SetCalc.perTick(silver, player(), vampyre(2), false), DELTA);
		// the Rod of Ivandis has the 10% on tier 2 without the aid (OSRS Wiki, Rod of ivandis)
		assertEquals(MELEE_LANDS * 223 / 21 / 4,
			SetCalc.perTick(blade("Rod of ivandis (10)", StyleCalc.CRUSH, 56), player(), vampyre(2), false), DELTA);
	}

	/**
	 * The two bonuses together: the wiki does not say whether they are added up or multiplied, and here each multiplies. The
	 * accuracy is 11,000 x 1.05 x 1.15 = 13,282, and the hits 1 for the 0, 1 2 3 5 6 7 8 10 11 13 15 16 17 18 20 21 22 23 25
	 * 27 = 271 over 21.
	 */
	@Test
	public void theWeaponsBonusAndTheAids()
	{
		SetCalc.Loadout flail = blade("Blisterwood flail", StyleCalc.CRUSH, 56);
		flail.efaritay = true;
		assertEquals(lands(13282, 5000) * 271 / 21 / 4, SetCalc.perTick(flail, player(), vampyre(3), false), DELTA);
	}

	/**
	 * Silver bolts with the aid: 15% more accuracy, 17,548 x 1.15 = 20,180, and 10% more damage, of a max hit of 24: 1 for the
	 * 0, 1 to 9, 11 to 20 and 22 to 26 = 321 over 25 hits. Other bolts deal half.
	 */
	@Test
	public void silverBoltsOnAVampyre()
	{
		SetCalc.Loadout l = bow("Rune crossbow");
		l.category = "Crossbow";
		l.ammo = "Silver bolts";
		l.efaritay = true;
		SetCalc.Target t = archeryTarget();
		t.heavy = 36;
		t.vampyre = 2;
		assertEquals(lands(20180, 10000) * 321 / 25 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		l.ammo = "Runite bolts";
		assertEquals(lands(17548, 10000) * 12 * 12 / 25 / 5, SetCalc.perTick(l, player(), t, false), DELTA);
	}

	/** A spell cast with a flail takes nothing of the flail's own bonus (OSRS Wiki, Ivandis flail and Blisterwood flail). */
	@Test
	public void aSpellHasNothingOfTheFlailsBonus()
	{
		SetCalc.Target t = vampyre(3);
		assertEquals(lands(6912, 9 * 64) * 301 / 25 / 5, SetCalc.perTick(fireSurge("Blisterwood flail"), player(), t, false),
			DELTA);
		assertEquals(0, SetCalc.perTick(fireSurge("Staff of fire"), player(), t, false), 0);
	}

	/** No figure against the Wardens of the second phase: the wiki tells how their fight works, not the formula. */
	@Test
	public void noFigureOnTheWardensOfTheSecondPhase() throws IOException
	{
		StyleData data = new StyleData();
		for (int id : new int[]{11753, 11754, 11756, 11757})
		{
			SetCalc.Target warden = data.monster(id).target();
			assertEquals(-1, SetCalc.perTick(blade("Abyssal bludgeon", StyleCalc.CRUSH, 56), player(), warden, true), 0);
			assertEquals(-1, SetCalc.perTick(bow("Twisted bow"), player(), warden, true), 0);
			assertEquals(-1, SetCalc.perTick(fireSurge("Staff of fire"), player(), warden, true), 0);
		}
	}

	/**
	 * A Guardian of the Chambers of Xeric (OSRS Wiki, Guardian (Chambers of Xeric)): with Mining 41 and a Rune pickaxe, which
	 * needs 41, a hit is (50 + 41 + 41) / 150 = 0.88 of the roll, rounded down. The hits of 0 are raised to 1 after it: 1 1 1
	 * 2 3 4 5 6 7 7 8 9 10 11 12 13 14 14 15 16 17 = 176 over 21. A pickaxe with no level known has no figure.
	 */
	@Test
	public void aPickaxeOnAGuardian()
	{
		SetCalc.Target guardian = meleeTarget();
		guardian.immune = "p";
		SetCalc.Player miner = player();
		miner.mining = 41;
		SetCalc.Loadout pickaxe = blade("Rune pickaxe", StyleCalc.STAB, 56);
		pickaxe.category = "Pickaxe";
		assertEquals(MELEE_LANDS * 176 / 21 / 4, SetCalc.perTick(pickaxe, miner, guardian, false), DELTA);
		pickaxe.weaponName = "Pickaxe of tomorrow";
		assertEquals(-1, SetCalc.perTick(pickaxe, miner, guardian, true), 0);
	}

	/**
	 * Dinh's bulwark (OSRS Wiki, Dinh's bulwark): with 1,400 of stab, slash, crush and ranged defence worn, (1,400 - 800) / 12
	 * - 38 = 12 more melee strength: a max hit of (107 x 132 + 320) / 640 = 22, where the 1,400 do nothing for another weapon.
	 */
	@Test
	public void theBulwarksStrengthIsItsOwn()
	{
		SetCalc.Loadout bulwark = blade("Dinh's bulwark", StyleCalc.CRUSH, 56);
		bulwark.defence = 1400;
		assertEquals(MELEE_LANDS * (1 + 253) / 23 / 4, SetCalc.perTick(bulwark, player(), meleeTarget(), false), DELTA);
		SetCalc.Loadout other = blade("Abyssal bludgeon", StyleCalc.CRUSH, 56);
		other.defence = 1400;
		assertEquals(MELEE_LANDS * (1 + 210) / 21 / 4, SetCalc.perTick(other, player(), meleeTarget(), false), DELTA);
	}

	/**
	 * The Elemental amulet adds 2 to the max hit of every elemental spell and the Amulet of fire to the fire ones (OSRS Wiki,
	 * Elemental amulet): a Fire Surge's 24 are 26, and still 24 with the Amulet of air.
	 */
	@Test
	public void theElementalAmulets()
	{
		double lands = lands(6912, 100 * 50);
		String[] names = {"Elemental amulet", "Amulet of fire", "Amulet of air"};
		double[] means = {(1 + 351) / 27.0, (1 + 351) / 27.0, (1 + 300) / 25.0};
		SetCalc.Target t = meleeTarget();
		t.magicLevel = 91;
		t.magic = -14;
		for (int i = 0; i < names.length; i++)
		{
			SetCalc.Loadout l = fireSurge("Staff of fire");
			SetEffects.wornSets(l, Collections.singletonList(names[i]));
			assertEquals(names[i], lands * means[i] / 5, SetCalc.perTick(l, player(), t, false), DELTA);
		}
	}

	/**
	 * A potion or a heart helps an elemental spell to land and does not raise the most it hits: the tier's strongest spell is
	 * the one the level without the boost allows (the wiki's calculator, getSpellMaxHit). At 94 a surge hits up to 23, at 103
	 * with a boost too, and up to 24 from 95.
	 */
	@Test
	public void aBoostDoesNotRaiseTheMostASpellHits()
	{
		SetCalc.Target t = meleeTarget();
		t.magicLevel = 91;
		t.magic = -14;
		SetCalc.Loadout l = fireSurge("Staff of fire");
		SetCalc.Player p = player();
		p.magic = 103;
		p.magicUnboosted = 95;
		double at95 = SetCalc.perTick(l, p, t, false);
		p.magicUnboosted = 94;
		double at94 = SetCalc.perTick(l, p, t, false);
		assertEquals(277 / 24.0 / (301 / 25.0), at94 / at95, DELTA);
		// the boost still helps it to land
		p.magic = 94;
		assertTrue(SetCalc.perTick(l, p, t, false) < at94);
	}

	/**
	 * A weapon or its ammunition in another dress goes by the pages of the plain one: a Rune crossbow fires no dragon bolts
	 * (OSRS Wiki, Rune crossbow), though every one of them has "bolts" in its name.
	 */
	@Test
	public void anotherDressFiresTheSame()
	{
		int ornamented = 26486;
		assertFalse(Ammunition.knownWeapon(ornamented));
		assertFalse(Weapons.canFire(ornamented, "Crossbow", "Rune crossbow (or)", 21944, "Ruby dragon bolts (e)"));
		assertTrue(Weapons.canFire(ornamented, "Crossbow", "Rune crossbow (or)", 9242, "Ruby bolts (e)"));
		int opal = 27192;
		assertFalse(Ammunition.knownAmmunition(opal));
		assertFalse(Weapons.canFire(9185, "Crossbow", "Rune crossbow", opal, "Opal dragon bolts (e)"));
		assertTrue(Weapons.canFire(21902, "Crossbow", "Dragon crossbow", opal, "Opal dragon bolts (e)"));
	}

	/**
	 * Karil's set with the Amulet of the damned: a quarter of the attacks hit again, for half of what the first hit dealt
	 * (OSRS Wiki, Karil's crossbow and Amulet of the Damned), rounded down. On Rapid the max hit is (107 x 119 + 320) / 640 =
	 * 20: 211 over the 21 rolls, and 100 over the halves. The Corporeal Beast takes 100 of the first hits, and their halves
	 * are 45. Where every shot lands at the max, it is 20 and a quarter of 10.
	 */
	@Test
	public void karilsSecondHit()
	{
		SetCalc.Loadout karils = bow("Karil's crossbow");
		karils.category = "Crossbow";
		karils.speed = 4;
		karils.rangedStrength = 55;
		SetCalc.Target t = archeryTarget();
		t.heavy = 36;
		double lands = lands(107 * 164, 10000);
		assertEquals(lands * 211 / 21 / 3, SetCalc.perTick(karils, player(), t, false), DELTA);
		karils.karilsSet = true;
		assertEquals(lands * (211 + 0.25 * 100) / 21 / 3, SetCalc.perTick(karils, player(), t, false), DELTA);
		t.name = "Corporeal Beast";
		assertEquals(lands * (100 + 0.25 * 45) / 21 / 3, SetCalc.perTick(karils, player(), t, false), DELTA);
		t.name = "A target";
		t.alwaysMaxRanged = true;
		assertEquals((20 + 0.25 * 10) / 3, SetCalc.perTick(karils, player(), t, false), DELTA);
		t.alwaysMaxRanged = false;
		t.araxyteMax = true;
		assertEquals((20 + 0.25 * 10) / 3, SetCalc.perTick(karils, player(), t, false), DELTA);
	}

	/** Of the spells, only Magic Dart hurts a leafy monster (OSRS Wiki, Leafy (attribute)), cast with a staff that casts. */
	@Test
	public void magicDartOnALeafyMonster()
	{
		SetCalc.Target kurask = meleeTarget();
		kurask.leafy = true;
		SetCalc.Loadout staff = fireSurge("Slayer's staff");
		assertEquals(0, SetCalc.perTick(staff, player(), kurask, true), 0);
		staff.spell = SetCalc.MAGIC_DART;
		assertTrue(SetCalc.perTick(staff, player(), kurask, true) > 0);
		assertEquals("its max hit is not counted here", -1, SetCalc.perTick(staff, player(), kurask, false), 0);
		staff.weaponName = "Trident of the seas";
		assertEquals(0, SetCalc.perTick(staff, player(), kurask, true), 0);
	}
}
