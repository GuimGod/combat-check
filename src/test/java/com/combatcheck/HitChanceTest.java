/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class HitChanceTest
{
	private interface Chance
	{
		double of(long attackRoll, long defenceRoll);
	}

	/** From the fewest rolls to the most. */
	private static final Chance[] ALL = {
		HitChance::standard, HitChance::confliction, HitChance::fang, HitChance::fangInTheTombs
	};

	private static final double CLOSE = 1e-12;

	/** The counts go through every roll of both sides up to this greatest one. */
	private static final int COUNTED = 8;

	@Test
	public void standardHasTheValuesOfTheFormula()
	{
		// the greater attack roll: 1 - 6 / 20, 1 - 11 / 22
		assertEquals(0.7, HitChance.standard(9, 4), CLOSE);
		assertEquals(0.5, HitChance.standard(10, 9), CLOSE);
		// equal rolls, 9 / 20, and a greater defence roll: 9 / 22, 4 / 20
		assertEquals(0.45, HitChance.standard(9, 9), CLOSE);
		assertEquals(9 / 22.0, HitChance.standard(9, 10), CLOSE);
		assertEquals(0.2, HitChance.standard(4, 9), CLOSE);
	}

	@Test
	public void standardIsTheShareOfTheRollsWhereTheAttackerIsGreater()
	{
		// up to 2 against up to 1: of 0-0, 0-1, 1-0, 1-1, 2-0 and 2-1 it is 1-0, 2-0 and 2-1
		assertEquals(3 / 6.0, HitChance.standard(2, 1), CLOSE);
		// up to 1 against up to 2: of 0-0, 0-1, 0-2, 1-0, 1-1 and 1-2 it is 1-0
		assertEquals(1 / 6.0, HitChance.standard(1, 2), CLOSE);

		for (int attack = 0; attack <= COUNTED; attack++)
		{
			for (int defence = 0; defence <= COUNTED; defence++)
			{
				int landed = 0;
				int rolls = 0;
				for (int a = 0; a <= attack; a++)
				{
					for (int d = 0; d <= defence; d++)
					{
						rolls++;
						landed += a > d ? 1 : 0;
					}
				}
				assertEquals(attack + " against " + defence,
					(double) landed / rolls, HitChance.standard(attack, defence), CLOSE);
			}
		}
	}

	@Test
	public void fangHasTheValuesOfTheFormula()
	{
		// the greater attack roll and equal rolls: 1 - 6 x 11 / 600, 1 - 11 x 21 / 600
		assertEquals(0.89, HitChance.fang(9, 4), CLOSE);
		assertEquals(0.615, HitChance.fang(9, 9), CLOSE);
		// a greater defence roll: 9 x 41 / 660, 4 x 21 / 300
		assertEquals(369 / 660.0, HitChance.fang(9, 10), CLOSE);
		assertEquals(0.28, HitChance.fang(4, 9), CLOSE);
	}

	@Test
	public void fangIsTheShareOfTheRollsWhereEitherAttackRollIsGreater()
	{
		// up to 1 against up to 1: 0 and 1, 1 and 0, 1 and 1, only against a 0; 4 x 2 ways to roll
		assertEquals(3 / 8.0, HitChance.fang(1, 1), CLOSE);
		// up to 2 against up to 1: against a 0 all nine pairs but 0 and 0, against a 1 the five with a 2; 9 x 2 ways
		assertEquals(13 / 18.0, HitChance.fang(2, 1), CLOSE);
		// up to 1 against up to 2: the three pairs with a 1, only against a 0; 4 x 3 ways
		assertEquals(3 / 12.0, HitChance.fang(1, 2), CLOSE);

		for (int attack = 0; attack <= COUNTED; attack++)
		{
			for (int defence = 0; defence <= COUNTED; defence++)
			{
				int landed = 0;
				int rolls = 0;
				for (int a = 0; a <= attack; a++)
				{
					for (int otherA = 0; otherA <= attack; otherA++)
					{
						for (int d = 0; d <= defence; d++)
						{
							rolls++;
							landed += a > d || otherA > d ? 1 : 0;
						}
					}
				}
				assertEquals(attack + " against " + defence,
					(double) landed / rolls, HitChance.fang(attack, defence), CLOSE);
			}
		}
	}

	@Test
	public void tombsGiveAFailedCheckASecondOne()
	{
		// the standard check lands 0.7, 0.45 and 0.2 of the time
		assertEquals(0.91, HitChance.fangInTheTombs(9, 4), CLOSE);
		assertEquals(0.6975, HitChance.fangInTheTombs(9, 9), CLOSE);
		assertEquals(0.36, HitChance.fangInTheTombs(4, 9), CLOSE);
	}

	@Test
	public void tombsAreTheShareOfTheRollsWhereEitherCheckLands()
	{
		// up to 1 against up to 1: a check fails in 3 of 4 ways, both in 9 of 16
		assertEquals(7 / 16.0, HitChance.fangInTheTombs(1, 1), CLOSE);
		// up to 2 against up to 1: 3 of 6, both in 9 of 36
		assertEquals(27 / 36.0, HitChance.fangInTheTombs(2, 1), CLOSE);
		// up to 1 against up to 2: 5 of 6, both in 25 of 36
		assertEquals(11 / 36.0, HitChance.fangInTheTombs(1, 2), CLOSE);

		for (int attack = 0; attack <= COUNTED; attack++)
		{
			for (int defence = 0; defence <= COUNTED; defence++)
			{
				int landed = 0;
				int rolls = 0;
				for (int a = 0; a <= attack; a++)
				{
					for (int d = 0; d <= defence; d++)
					{
						for (int secondA = 0; secondA <= attack; secondA++)
						{
							for (int secondD = 0; secondD <= defence; secondD++)
							{
								rolls++;
								landed += a > d || secondA > secondD ? 1 : 0;
							}
						}
					}
				}
				assertEquals(attack + " against " + defence,
					(double) landed / rolls, HitChance.fangInTheTombs(attack, defence), CLOSE);
			}
		}
	}

	@Test
	public void conflictionHasTheValuesOfTheFormula()
	{
		// one roll 1/4, two rolls 3/8: 3/8 over 9/8
		assertEquals(1 / 3.0, HitChance.confliction(1, 1), CLOSE);
		// 0.7 and 0.89, 0.45 and 0.615, 0.2 and 0.28
		assertEquals(0.89 / 1.19, HitChance.confliction(9, 4), CLOSE);
		assertEquals(0.615 / 1.165, HitChance.confliction(9, 9), CLOSE);
		assertEquals(0.28 / 1.08, HitChance.confliction(4, 9), CLOSE);
	}

	@Test
	public void conflictionIsWhereALongFightSettles()
	{
		assertEquals(farIntoAFight(0.7, 0.89), HitChance.confliction(9, 4), CLOSE);
		assertEquals(farIntoAFight(0.45, 0.615), HitChance.confliction(9, 9), CLOSE);
		assertEquals(farIntoAFight(0.2, 0.28), HitChance.confliction(4, 9), CLOSE);
	}

	/** Goes through a fight where an attack has two accuracy rolls after a miss and one after a hit. */
	private static double farIntoAFight(double oneRoll, double twoRolls)
	{
		double lands = oneRoll;
		for (int attack = 0; attack < 1000; attack++)
		{
			lands = lands * oneRoll + (1 - lands) * twoRolls;
		}
		return lands;
	}

	/** OSRS Wiki, Confliction gauntlets: next to no effect from 95% on, about 30% more of the base under 10%. */
	@Test
	public void conflictionHelpsTheMostWhenTheBaseChanceIsLow()
	{
		// 1 - 1,000 / 20,000
		assertEquals(0.95, HitChance.standard(9_999, 998), CLOSE);
		assertEquals(1, HitChance.confliction(9_999, 998) / 0.95, 0.005);
		// 1,000 / 10,000
		assertEquals(0.1, HitChance.standard(1_000, 4_999), CLOSE);
		assertEquals(1.3, HitChance.confliction(1_000, 4_999) / 0.1, 0.02);
	}

	@Test
	public void anAttackRollOfZeroNeverBeatsADefenceRoll()
	{
		for (Chance chance : ALL)
		{
			assertEquals(0, chance.of(0, 0), 0);
			assertEquals(0, chance.of(0, 1), 0);
			assertEquals(0, chance.of(0, 20_000), 0);
		}
	}

	@Test
	public void aDefenceRollOfZeroIsBeatenByAnythingButAZero()
	{
		// one of the ten numbers up to 9 is 0; two of them are both 0 in 1 of 100
		assertEquals(0.9, HitChance.standard(9, 0), CLOSE);
		assertEquals(0.99, HitChance.fang(9, 0), CLOSE);
		assertEquals(0.99, HitChance.fangInTheTombs(9, 0), CLOSE);
		assertEquals(0.99 / 1.09, HitChance.confliction(9, 0), CLOSE);
	}

	/** OSRS Wiki, Splashing: with a magic attack bonus of -64 or lower no spell deals damage. */
	@Test
	public void aNegativeAttackRollNeverLands()
	{
		for (Chance chance : ALL)
		{
			for (long defenceRoll : new long[]{0, 1, 20_000, 3_000_000})
			{
				assertEquals(0, chance.of(roll(99, -64), defenceRoll), 0);
				assertEquals(0, chance.of(roll(99, -65), defenceRoll), 0);
				assertEquals(0, chance.of(-1, defenceRoll), 0);
				assertEquals(0, chance.of(-3_000_000, defenceRoll), 0);
			}
			// both below 0: it can land, and how often is not said
			for (long defenceRoll : new long[]{-1, -20_000})
			{
				assertUnknown(chance.of(-1, defenceRoll));
				assertUnknown(chance.of(-20_000, defenceRoll));
			}
		}
	}

	/** OSRS Wiki, Zombified Spawn: a magic defence bonus of -100, and casts can splash from an attack bonus of -64 down. */
	@Test
	public void aNegativeDefenceRollIsHitByAPositiveAttackRollOnly()
	{
		long spawn = roll(50, -100);
		for (Chance chance : ALL)
		{
			assertEquals(1, chance.of(roll(99, 0), spawn), 0);
			assertEquals(1, chance.of(roll(99, -63), spawn), 0);
			assertUnknown(chance.of(roll(99, -64), spawn));
			assertUnknown(chance.of(roll(99, -65), spawn));

			assertEquals(1, chance.of(1, -1), 0);
			assertUnknown(chance.of(0, -1));
		}
	}

	/** A roll is a level times a bonus + 64. */
	private static long roll(int level, int bonus)
	{
		return level * (bonus + 64L);
	}

	@Test
	public void rollsOfMillionsDoNotOverflow()
	{
		// up to 9,999,999 against up to 4,999,998: 1 - 5,000,000 / 20,000,000
		assertEquals(0.75, HitChance.standard(9_999_999, 4_999_998), CLOSE);
		// 1 - 5,000,000 x 9,999,999 / (6 x 10,000,000^2)
		assertEquals(0.916666675, HitChance.fang(9_999_999, 4_999_998), CLOSE);
		assertEquals(0.9375, HitChance.fangInTheTombs(9_999_999, 4_999_998), CLOSE);
		assertEquals(0.916666675 / 1.166666675, HitChance.confliction(9_999_999, 4_999_998), CLOSE);

		// up to 5,000,000 against up to 9,999,999: 5,000,000 / 20,000,000
		assertEquals(0.25, HitChance.standard(5_000_000, 9_999_999), CLOSE);
		// 5,000,000 x 20,000,005 / (6 x 5,000,001 x 10,000,000)
		assertEquals(20_000_005 / 60_000_012.0, HitChance.fang(5_000_000, 9_999_999), CLOSE);
		assertEquals(0.4375, HitChance.fangInTheTombs(5_000_000, 9_999_999), CLOSE);
	}

	@Test
	public void theChanceGrowsWithTheAttackRollAndFallsWithTheDefenceRoll()
	{
		for (Chance chance : ALL)
		{
			for (int attack = 0; attack <= 60; attack++)
			{
				for (int defence = 0; defence <= 60; defence++)
				{
					double lands = chance.of(attack, defence);
					assertTrue(lands >= 0 && lands < 1);
					assertTrue(chance.of(attack + 1, defence) > lands);
					assertTrue(attack == 0 || chance.of(attack, defence + 1) < lands);
				}
			}
		}
	}

	@Test
	public void moreRollsNeverLowerTheChance()
	{
		long[] rolls = {0, 1, 2, 10, 500, 20_000, 3_000_000};
		for (long attackRoll : rolls)
		{
			for (long defenceRoll : rolls)
			{
				for (int i = 1; i < ALL.length; i++)
				{
					assertTrue(ALL[i].of(attackRoll, defenceRoll) >= ALL[i - 1].of(attackRoll, defenceRoll) - CLOSE);
				}
			}
		}
	}

	/** OSRS Wiki, Nylocas Matomenos: a freeze is guaranteed from a roll of 108 x 204 = 22,032 on at 99 Magic. */
	@Test
	public void freezeIsGuaranteedFromTheRollOfTheMonsterOn()
	{
		assertEquals(1, HitChance.freeze(22_032, 99, 140), 0);
		assertEquals(1, HitChance.freeze(22_033, 99, 140), 0);
		assertEquals(1, HitChance.freeze(3_000_000, 99, 140), 0);
		// the Corpse (Xarth): 108 x 139
		assertEquals(1, HitChance.freeze(15_012, 99, 75), 0);
		// a base level of 75: 84 x 204
		assertEquals(1, HitChance.freeze(17_136, 75, 140), 0);
	}

	@Test
	public void freezeUnderTheGuaranteedRollHasNoKnownChance()
	{
		assertUnknown(HitChance.freeze(22_031, 99, 140));
		assertUnknown(HitChance.freeze(15_011, 99, 75));
		assertUnknown(HitChance.freeze(17_135, 75, 140));
		assertUnknown(HitChance.freeze(0, 99, 140));
		assertUnknown(HitChance.freeze(-1, 99, 140));
	}

	private static void assertUnknown(double chance)
	{
		assertEquals(Double.NaN, chance, 0);
	}

	/** The mean of a hit rolled evenly between two numbers, a landed 0 being a 1: the hits added up one by one. */
	@Test
	public void theMeanOfAHitIsThatOfItsRolls()
	{
		for (int min = -3; min < 40; min++)
		{
			for (int max = min; max < 160; max++)
			{
				double sum = 0;
				for (int hit = min; hit <= max; hit++)
				{
					sum += Math.max(1, hit);
				}
				assertEquals(min + " to " + max, sum / (max - min + 1), StyleCalc.averageBetween(min, max), 0);
			}
		}
		assertEquals(0, StyleCalc.averageBetween(5, 4), 0);
	}
}
