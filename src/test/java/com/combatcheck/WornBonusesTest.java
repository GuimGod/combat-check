/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Arrays;
import java.util.Locale;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WornBonusesTest
{
	private static final String[] CLASSES = {"melee", "ranged", "magic"};
	private static final int[] MASKS = {WornBonuses.MASK, WornBonuses.IMBUED_MASK};
	private static final int[] SALVES =
	{
		WornBonuses.SALVE, WornBonuses.SALVE_E, WornBonuses.SALVE_I, WornBonuses.SALVE_EI
	};

	private static final int[] NOTHING = {1, 1, 0};
	private static final double SIXTH_MORE = 7 / 6.0;

	/** The attack bonuses, in the order in which highestAttackBonus takes them. */
	private static final String[] ATTACK_BONUSES = {"stab", "slash", "crush", "ranged", "magic"};

	@Test
	public void kindsAreNumberedFromOne()
	{
		assertArrayEquals(new int[]{1, 2}, MASKS);
		assertArrayEquals(new int[]{1, 2, 3, 4}, SALVES);
	}

	@Test
	public void chaosGauntletsAddThree()
	{
		assertEquals(3, WornBonuses.CHAOS_GAUNTLETS);
	}

	@Test
	public void maskWorksInMeleeOnly()
	{
		assertBonus(SIXTH_MORE, 0, onTask("melee", WornBonuses.MASK));
		assertArrayEquals(NOTHING, onTask("ranged", WornBonuses.MASK));
		assertArrayEquals(NOTHING, onTask("magic", WornBonuses.MASK));
	}

	@Test
	public void imbuedMaskWorksInAllThree()
	{
		assertBonus(SIXTH_MORE, 0, onTask("melee", WornBonuses.IMBUED_MASK));
		assertBonus(1.15, 0, onTask("ranged", WornBonuses.IMBUED_MASK));
		assertBonus(1.15, 0, onTask("magic", WornBonuses.IMBUED_MASK));
	}

	@Test
	public void maskDoesNothingOffTask()
	{
		for (String combatClass : CLASSES)
		{
			for (int mask : MASKS)
			{
				assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, mask, 0, false, false, false, false));
				assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, mask, 0, false, false, true, true));
			}
		}
	}

	@Test
	public void salveAgainstTheUndead()
	{
		assertBonus(SIXTH_MORE, 0, undead("melee", WornBonuses.SALVE));
		assertArrayEquals(NOTHING, undead("ranged", WornBonuses.SALVE));
		assertArrayEquals(NOTHING, undead("magic", WornBonuses.SALVE));

		assertBonus(1.2, 0, undead("melee", WornBonuses.SALVE_E));
		assertArrayEquals(NOTHING, undead("ranged", WornBonuses.SALVE_E));
		assertArrayEquals(NOTHING, undead("magic", WornBonuses.SALVE_E));

		assertBonus(SIXTH_MORE, 0, undead("melee", WornBonuses.SALVE_I));
		assertBonus(SIXTH_MORE, 0, undead("ranged", WornBonuses.SALVE_I));
		assertBonus(1, 15, undead("magic", WornBonuses.SALVE_I));

		assertBonus(1.2, 0, undead("melee", WornBonuses.SALVE_EI));
		assertBonus(1.2, 0, undead("ranged", WornBonuses.SALVE_EI));
		assertBonus(1, 20, undead("magic", WornBonuses.SALVE_EI));
	}

	@Test
	public void salveDoesNothingAgainstOthers()
	{
		for (String combatClass : CLASSES)
		{
			for (int salve : SALVES)
			{
				assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, salve, false, false, false, false));
				assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, salve, false, true, false, true));
			}
		}
	}

	@Test
	public void avariceAgainstRevenants()
	{
		assertBonus(1.2, 0, WornBonuses.headOrNeck("melee", 0, 0, true, false, false, true));
		assertBonus(1.2, 0, WornBonuses.headOrNeck("ranged", 0, 0, true, false, false, true));
		assertBonus(1, 20, WornBonuses.headOrNeck("magic", 0, 0, true, false, false, true));
	}

	@Test
	public void avariceDoesNothingAgainstOthers()
	{
		for (String combatClass : CLASSES)
		{
			assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, 0, true, false, false, false));
			assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, 0, true, true, true, false));
		}
	}

	@Test
	public void onlyTheSalveCountsWithTheHelmetWornToo()
	{
		for (int mask : MASKS)
		{
			assertBonus(SIXTH_MORE, 0, undeadOnTask("melee", mask, WornBonuses.SALVE));
			assertBonus(1.2, 0, undeadOnTask("melee", mask, WornBonuses.SALVE_E));

			assertBonus(SIXTH_MORE, 0, undeadOnTask("melee", mask, WornBonuses.SALVE_I));
			assertBonus(SIXTH_MORE, 0, undeadOnTask("ranged", mask, WornBonuses.SALVE_I));
			assertBonus(1, 15, undeadOnTask("magic", mask, WornBonuses.SALVE_I));

			assertBonus(1.2, 0, undeadOnTask("melee", mask, WornBonuses.SALVE_EI));
			assertBonus(1.2, 0, undeadOnTask("ranged", mask, WornBonuses.SALVE_EI));
			assertBonus(1, 20, undeadOnTask("magic", mask, WornBonuses.SALVE_EI));
		}
	}

	@Test
	public void onlyTheAvariceCountsWithTheHelmetWornToo()
	{
		for (int mask : MASKS)
		{
			assertBonus(1.2, 0, WornBonuses.headOrNeck("melee", mask, 0, true, true, true, true));
			assertBonus(1.2, 0, WornBonuses.headOrNeck("ranged", mask, 0, true, true, true, true));
			assertBonus(1, 20, WornBonuses.headOrNeck("magic", mask, 0, true, true, true, true));
		}
	}

	@Test
	public void salveThatIsNotImbuedLeavesTheHelmetsBonusOutsideMelee()
	{
		for (int salve : new int[]{WornBonuses.SALVE, WornBonuses.SALVE_E})
		{
			assertBonus(1.15, 0, undeadOnTask("ranged", WornBonuses.IMBUED_MASK, salve));
			assertBonus(1.15, 0, undeadOnTask("magic", WornBonuses.IMBUED_MASK, salve));
			assertArrayEquals(NOTHING, undeadOnTask("ranged", WornBonuses.MASK, salve));
			assertArrayEquals(NOTHING, undeadOnTask("magic", WornBonuses.MASK, salve));
		}
	}

	@Test
	public void amuletAgainstTheWrongMonsterLeavesTheHelmetsBonus()
	{
		int imbued = WornBonuses.IMBUED_MASK;
		for (int salve : SALVES)
		{
			assertBonus(SIXTH_MORE, 0, WornBonuses.headOrNeck("melee", imbued, salve, false, true, false, false));
			assertBonus(1.15, 0, WornBonuses.headOrNeck("ranged", imbued, salve, false, true, false, false));
			assertBonus(1.15, 0, WornBonuses.headOrNeck("magic", imbued, salve, false, true, false, false));
		}
		assertBonus(SIXTH_MORE, 0, WornBonuses.headOrNeck("melee", imbued, 0, true, true, true, false));
		assertBonus(1.15, 0, WornBonuses.headOrNeck("ranged", imbued, 0, true, true, true, false));
		assertBonus(1.15, 0, WornBonuses.headOrNeck("magic", imbued, 0, true, true, true, false));
	}

	@Test
	public void helmetAndAmuletNeverStack()
	{
		for (String combatClass : CLASSES)
		{
			// whether the monster is of the task, undead and a revenant, in every combination
			for (int monster = 0; monster < 8; monster++)
			{
				boolean task = (monster & 1) != 0;
				boolean undead = (monster & 2) != 0;
				boolean revenant = (monster & 4) != 0;
				for (int mask : MASKS)
				{
					int[] helmet = WornBonuses.headOrNeck(combatClass, mask, 0, false, task, undead, revenant);
					for (int salve : SALVES)
					{
						int[] amulet = WornBonuses.headOrNeck(combatClass, 0, salve, false, task, undead, revenant);
						int[] both = WornBonuses.headOrNeck(combatClass, mask, salve, false, task, undead, revenant);
						assertArrayEquals(Arrays.equals(NOTHING, amulet) ? helmet : amulet, both);
					}
					int[] amulet = WornBonuses.headOrNeck(combatClass, 0, 0, true, task, undead, revenant);
					int[] both = WornBonuses.headOrNeck(combatClass, mask, 0, true, task, undead, revenant);
					assertArrayEquals(Arrays.equals(NOTHING, amulet) ? helmet : amulet, both);
				}
			}
		}
	}

	@Test
	public void nothingWorn()
	{
		for (String combatClass : CLASSES)
		{
			assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, 0, false, false, false, false));
			assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, 0, false, true, true, true));
		}
	}

	@Test
	public void unknownCombatClass()
	{
		for (String combatClass : new String[]{null, "", "prayer"})
		{
			assertArrayEquals(NOTHING, onTask(combatClass, WornBonuses.IMBUED_MASK));
			assertArrayEquals(NOTHING, undead(combatClass, WornBonuses.SALVE_EI));
			assertArrayEquals(NOTHING, WornBonuses.headOrNeck(combatClass, 0, 0, true, false, false, true));
		}
	}

	@Test
	public void bulwarkGivesNothingUnderAnAverageOf314()
	{
		for (int defence : new int[]{Integer.MIN_VALUE, -1256, -1, 0, 799, 800, 812, 1255})
		{
			assertEquals(0, WornBonuses.bulwarkStrength(defence));
		}
		// at 314 the formula has just reached 0: (1256 - 800) / 12 - 38
		assertEquals(0, WornBonuses.bulwarkStrength(1256));
	}

	@Test
	public void bulwarkRoundsDown()
	{
		assertEquals(0, WornBonuses.bulwarkStrength(1267)); // 0.92
		assertEquals(1, WornBonuses.bulwarkStrength(1268)); // 1
		assertEquals(1, WornBonuses.bulwarkStrength(1279)); // 1.92
		assertEquals(2, WornBonuses.bulwarkStrength(1280)); // 2
		assertEquals(62, WornBonuses.bulwarkStrength(2000)); // 100 - 38
	}

	@Test
	public void bulwarkFollowsTheFormula()
	{
		for (int defence = -500; defence <= 3000; defence++)
		{
			double strength = defence / 4.0 < 314 ? 0 : Math.max(0, (defence - 800) / 12.0 - 38);
			assertEquals("defence " + defence, (int) Math.floor(strength), WornBonuses.bulwarkStrength(defence));
		}
	}

	@Test
	public void quiverCountsForArrowsAndBolts()
	{
		for (String name : new String[]{"Dragon arrow", "Rune arrow(p++)", "Broad arrows", "Seeking amethyst arrow",
			"Ogre arrow", "Rune brutal", "Brutal arrows", "Ruby dragon bolts (e)", "Kebbit bolts", "Moonlight antler bolts"})
		{
			assertTrue(name, WornBonuses.quiverCounts(name));
			assertTrue(name, WornBonuses.quiverCounts(name.toUpperCase(Locale.ROOT)));
			assertTrue(name, WornBonuses.quiverCounts(name.toLowerCase(Locale.ROOT)));
		}
	}

	@Test
	public void quiverDoesNotCountForOtherAmmunition()
	{
		for (String name : new String[]{"Dragon javelin", "Atlatl dart", "Dragon dart", "Chinchompa"})
		{
			assertFalse(name, WornBonuses.quiverCounts(name));
			assertFalse(name, WornBonuses.quiverCounts(name.toUpperCase(Locale.ROOT)));
		}
		assertFalse(WornBonuses.quiverCounts(null));
		assertFalse(WornBonuses.quiverCounts(""));
	}

	@Test
	public void quiverLeavesBoltRacksOut()
	{
		assertFalse(WornBonuses.quiverCounts("Bolt rack"));
		assertFalse(WornBonuses.quiverCounts("Bolt racks"));
		assertFalse(WornBonuses.quiverCounts("BOLT RACK"));
	}

	@Test
	public void quiverNeedsTheWholeWordAtTheEnd()
	{
		// made-up names: the word is in them, but not as the last one before the brackets
		for (String name : new String[]{"Arrow of a dragon", "Dragon arrowless", "Dragon crossarrow", "Dragon crossarrows",
			"Bolts of a dragon", "Dragon boltsman", "Dragon crossbolts", "Brutal dart", "Rune brutality", "Rune unbrutal",
			"Dragon dart (arrow)", "(arrow)", "(", " ("})
		{
			assertFalse(name, WornBonuses.quiverCounts(name));
		}
	}

	@Test
	public void highestIsTheOneAboveAllOthers()
	{
		assertEquals("stab", WornBonuses.highestAttackBonus(5, 4, 3, 2, 1));
		assertEquals("slash", WornBonuses.highestAttackBonus(1, 5, 4, 3, 2));
		assertEquals("crush", WornBonuses.highestAttackBonus(2, 1, 5, 4, 3));
		assertEquals("ranged", WornBonuses.highestAttackBonus(3, 2, 1, 5, 4));
		assertEquals("magic", WornBonuses.highestAttackBonus(4, 3, 2, 1, 5));
	}

	@Test
	public void highestCanBeNegativeOrExtreme()
	{
		int least = Integer.MIN_VALUE;
		int most = Integer.MAX_VALUE;
		assertEquals("ranged", WornBonuses.highestAttackBonus(-20, -20, -20, -3, -40));
		assertEquals("magic", WornBonuses.highestAttackBonus(-1, -1, -1, -1, 0));
		assertEquals("stab", WornBonuses.highestAttackBonus(most, least, 0, -1, least));
		assertEquals("slash", WornBonuses.highestAttackBonus(least, least + 1, least, least, least));
	}

	@Test
	public void tieAtTheTopHasNoHighest()
	{
		for (int i = 0; i < ATTACK_BONUSES.length; i++)
		{
			for (int j = i + 1; j < ATTACK_BONUSES.length; j++)
			{
				int[] bonus = {10, 20, 30, 40, 50};
				bonus[i] = 90;
				bonus[j] = 90;
				assertNull(ATTACK_BONUSES[i] + " and " + ATTACK_BONUSES[j], highest(bonus));
			}
		}
		assertNull(WornBonuses.highestAttackBonus(0, 0, 0, 0, 0));
		assertNull(WornBonuses.highestAttackBonus(-5, -5, -5, -5, -5));
		assertNull(WornBonuses.highestAttackBonus(70, 70, 70, 1, 1));
	}

	@Test
	public void tieBelowTheTopDoesNotMatter()
	{
		for (int i = 0; i < ATTACK_BONUSES.length; i++)
		{
			int[] bonus = {89, 89, 89, 89, 89};
			bonus[i] = 90;
			assertEquals(ATTACK_BONUSES[i], highest(bonus));
		}
	}

	/** With only the head piece, against a monster of the task that is neither undead nor a revenant. */
	private static int[] onTask(String combatClass, int mask)
	{
		return WornBonuses.headOrNeck(combatClass, mask, 0, false, true, false, false);
	}

	/** With only the Salve amulet, off task. */
	private static int[] undead(String combatClass, int salve)
	{
		return WornBonuses.headOrNeck(combatClass, 0, salve, false, false, true, false);
	}

	/** With the head piece and the Salve amulet, against an undead monster of the task. */
	private static int[] undeadOnTask(String combatClass, int mask, int salve)
	{
		return WornBonuses.headOrNeck(combatClass, mask, salve, false, true, true, false);
	}

	private static void assertBonus(double multiplier, int magicPercent, int[] bonus)
	{
		assertEquals(3, bonus.length);
		assertEquals(multiplier, bonus[0] / (double) bonus[1], 1e-12);
		assertEquals(magicPercent, bonus[2]);
	}

	private static String highest(int[] bonus)
	{
		return WornBonuses.highestAttackBonus(bonus[0], bonus[1], bonus[2], bonus[3], bonus[4]);
	}
}
