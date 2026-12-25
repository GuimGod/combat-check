/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import org.junit.Test;

public class FightPhasesTest
{
	/** Only the 1,020 hitpoints are Araxxor's (OSRS Wiki, Araxxor); the levels are round numbers, all different. */
	private static Levels levels()
	{
		Levels levels = new Levels();
		levels.attack = 10;
		levels.strength = 20;
		levels.defence = 100;
		levels.magic = 200;
		levels.ranged = 300;
		levels.magicDefence = 40;
		levels.hitpoints = 1020;
		return levels;
	}

	private static void assertLevels(int attack, int strength, int defence, int magic, int ranged, int magicDefence,
		int hitpoints, Levels levels)
	{
		assertEquals("attack", attack, levels.attack);
		assertEquals("strength", strength, levels.strength);
		assertEquals("defence", defence, levels.defence);
		assertEquals("magic", magic, levels.magic);
		assertEquals("ranged", ranged, levels.ranged);
		assertEquals("magic defence", magicDefence, levels.magicDefence);
		assertEquals("hitpoints", hitpoints, levels.hitpoints);
	}

	@Test
	public void copyIsAnotherObject()
	{
		Levels levels = levels();
		Levels copy = levels.copy();
		assertNotSame(levels, copy);
		assertLevels(10, 20, 100, 200, 300, 40, 1020, copy);

		copy.defence = 1;
		assertEquals(100, levels.defence);
		levels.magic = 2;
		assertEquals(200, copy.magic);
	}

	/** A quarter of 1,020 is 255. */
	@Test
	public void araxxorIsNotEnragedOverAQuarter()
	{
		Levels levels = levels();
		assertSame(levels, FightPhases.araxxor(levels, 1020));
		assertSame(levels, FightPhases.araxxor(levels, 256));
		assertLevels(10, 20, 100, 200, 300, 40, 1020, levels);
	}

	/** OSRS Wiki, Araxxor/Strategies: Defence + 35, Magic + 28 and Ranged + 31; nothing else changes. */
	@Test
	public void araxxorIsEnragedFromAQuarterDown()
	{
		assertLevels(10, 20, 135, 228, 331, 40, 1020, FightPhases.araxxor(levels(), 255));
		assertLevels(10, 20, 135, 228, 331, 40, 1020, FightPhases.araxxor(levels(), 254));
		assertLevels(10, 20, 135, 228, 331, 40, 1020, FightPhases.araxxor(levels(), 1));
	}

	@Test
	public void theLevelsGivenAreNotChanged()
	{
		Levels levels = levels();
		assertNotSame(levels, FightPhases.araxxor(levels, 100));
		assertLevels(10, 20, 100, 200, 300, 40, 1020, levels);
		// asked again, the rise is not added twice
		assertLevels(10, 20, 135, 228, 331, 40, 1020, FightPhases.araxxor(levels, 100));
	}

	@Test
	public void araxxorKeepsWhatWasDrained()
	{
		Levels levels = levels();
		levels.defence -= 60;
		levels.magic -= 50;
		levels.ranged -= 10;
		// 40 + 35, 150 + 28 and 290 + 31
		assertLevels(10, 20, 75, 178, 321, 40, 1020, FightPhases.araxxor(levels, 255));

		levels.defence = 0;
		assertEquals(35, FightPhases.araxxor(levels, 255).defence);
	}

	@Test
	public void araxxorWithAHealthNotKnown()
	{
		Levels levels = levels();
		assertSame(levels, FightPhases.araxxor(levels, 0));
		assertSame(levels, FightPhases.araxxor(levels, -1));

		levels.hitpoints = 0;
		assertSame(levels, FightPhases.araxxor(levels, 1));
	}

	/** OSRS Wiki, Vardorvis: 215 to 145 is 70 levels over 700 hitpoints, one for every 10. */
	@Test
	public void vardorvisAfterTheQuest()
	{
		assertEquals(215, FightPhases.vardorvisDefence(215, 700, 700));
		assertEquals(205, FightPhases.vardorvisDefence(215, 600, 700));
		assertEquals(180, FightPhases.vardorvisDefence(215, 350, 700));
		assertEquals(155, FightPhases.vardorvisDefence(215, 100, 700));
		assertEquals(146, FightPhases.vardorvisDefence(215, 10, 700));
		// 145.1
		assertEquals(145, FightPhases.vardorvisDefence(215, 1, 700));
	}

	@Test
	public void vardorvisIsRoundedToTheNearest()
	{
		// 214.6, 214.5 and 214.4
		assertEquals(215, FightPhases.vardorvisDefence(215, 696, 700));
		assertEquals(215, FightPhases.vardorvisDefence(215, 695, 700));
		assertEquals(214, FightPhases.vardorvisDefence(215, 694, 700));
		// 145.6, 145.5 and 145.4
		assertEquals(146, FightPhases.vardorvisDefence(215, 6, 700));
		assertEquals(146, FightPhases.vardorvisDefence(215, 5, 700));
		assertEquals(145, FightPhases.vardorvisDefence(215, 4, 700));

		// the last digit of the health, from 5 up, takes the next level
		for (int health = 1; health <= 700; health++)
		{
			int expected = 145 + health / 10 + (health % 10 >= 5 ? 1 : 0);
			assertEquals("health " + health, expected, FightPhases.vardorvisDefence(215, health, 700));
		}
	}

	/** 268 to 181 is 87 levels; 870 hitpoints, taken only for the sums, make it one for every 10. */
	@Test
	public void vardorvisAwakened()
	{
		assertEquals(268, FightPhases.vardorvisDefence(268, 870, 870));
		assertEquals(267, FightPhases.vardorvisDefence(268, 860, 870));
		assertEquals(225, FightPhases.vardorvisDefence(268, 440, 870));
		assertEquals(191, FightPhases.vardorvisDefence(268, 100, 870));
		// 181.1
		assertEquals(181, FightPhases.vardorvisDefence(268, 1, 870));
	}

	/** 180 to 130 is 50 levels; 500 hitpoints, taken only for the sums, make it one for every 10. */
	@Test
	public void vardorvisDuringTheQuest()
	{
		assertEquals(180, FightPhases.vardorvisDefence(180, 500, 500));
		assertEquals(179, FightPhases.vardorvisDefence(180, 490, 500));
		assertEquals(155, FightPhases.vardorvisDefence(180, 250, 500));
		assertEquals(140, FightPhases.vardorvisDefence(180, 100, 500));
		// 130.1
		assertEquals(130, FightPhases.vardorvisDefence(180, 1, 500));
	}

	@Test
	public void vardorvisInAnotherFightKeepsHisLevel()
	{
		for (int fullDefence : new int[]{0, 1, 179, 181, 200, 214, 216, 267, 269})
		{
			assertEquals(fullDefence, FightPhases.vardorvisDefence(fullDefence, 700, 700));
			assertEquals(fullDefence, FightPhases.vardorvisDefence(fullDefence, 350, 700));
			assertEquals(fullDefence, FightPhases.vardorvisDefence(fullDefence, 1, 700));
		}
	}

	@Test
	public void vardorvisWithAHealthNotKnown()
	{
		assertEquals(215, FightPhases.vardorvisDefence(215, 0, 700));
		assertEquals(268, FightPhases.vardorvisDefence(268, 0, 870));
		assertEquals(180, FightPhases.vardorvisDefence(180, 0, 500));
		assertEquals(215, FightPhases.vardorvisDefence(215, -1, 700));
		// nor his full health
		assertEquals(215, FightPhases.vardorvisDefence(215, 0, 0));
		assertEquals(215, FightPhases.vardorvisDefence(215, 350, 0));
	}

	/** The line starts at his full health: nothing over it raises the level. */
	@Test
	public void vardorvisOverHisFullHealth()
	{
		assertEquals(215, FightPhases.vardorvisDefence(215, 701, 700));
		assertEquals(215, FightPhases.vardorvisDefence(215, 900, 700));
	}
}
