/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/** Bosses whose levels change with the health they have left. Each rule names the OSRS Wiki page it is on. */
final class FightPhases
{
	private FightPhases()
	{
	}

	/**
	 * Araxxor's levels at this health: levels itself while he is not enraged or his health is not known (0), another
	 * object once he is. levels.hitpoints is his full health.
	 *
	 * <p>He is enraged at a quarter of it or less (OSRS Wiki, Araxxor; at exactly a quarter, the Araxxor/Strategies
	 * page says not yet). The levels rise from what they are at that moment, so what was drained stays drained (OSRS
	 * Wiki, Araxxor/Strategies).
	 */
	static Levels araxxor(Levels levels, int health)
	{
		if (health <= 0 || health > levels.hitpoints / 4)
		{
			return levels;
		}
		Levels enraged = levels.copy();
		enraged.defence += 35;
		enraged.magic += 28;
		enraged.ranged += 31;
		return enraged;
	}

	/**
	 * Vardorvis's Defence at this health (OSRS Wiki, Vardorvis): a straight line from fullDefence, at full health, to a
	 * lower level at none, rounded to the nearest level (a half goes up). It is fullDefence for a health that is not
	 * known (0) or a fight the page has no numbers for.
	 */
	static int vardorvisDefence(int fullDefence, int health, int hitpoints)
	{
		// the second check also keeps hitpoints that are not known (0) out of the division
		if (health <= 0 || health >= hitpoints)
		{
			return fullDefence;
		}
		int lowest = vardorvisLowestDefence(fullDefence);
		return lowest + (int) Math.round((double) (fullDefence - lowest) * health / hitpoints);
	}

	/** Where the line ends. The level it starts from is different in each fight, and so tells which fight it is. */
	private static int vardorvisLowestDefence(int fullDefence)
	{
		switch (fullDefence)
		{
			case 215: // after the quest
				return 145;
			case 268: // awakened
				return 181;
			case 180: // during the quest
				return 130;
			default: // not known: the level stays as it is
				return fullDefence;
		}
	}
}
