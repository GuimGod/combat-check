/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * The chance that an attack lands, from 0 to 1, given the greatest attack roll and the greatest defence roll. NaN stands
 * for a chance that no page gives: it is unknown, not 0, and whatever is worked out from it is NaN too.
 */
final class HitChance
{
	private HitChance()
	{
	}

	/**
	 * One accuracy roll against one defence roll. Each side rolls a whole number evenly from 0 to its greatest one, and the
	 * attack lands when the attacker's is the greater of the two (OSRS Wiki, Accuracy and Damage per second/Melee, /Ranged
	 * and /Magic). NaN: no page gives the chance for these rolls.
	 */
	static double standard(long attackRoll, long defenceRoll)
	{
		if (attackRoll < 0 || defenceRoll < 0)
		{
			return withRollBelowZero(attackRoll, defenceRoll);
		}
		if (attackRoll > defenceRoll)
		{
			return 1 - (defenceRoll + 2.0) / (2 * (attackRoll + 1.0));
		}
		return attackRoll / (2 * (defenceRoll + 1.0));
	}

	/**
	 * Osmumten's fang on a stab style, outside the Tombs of Amascut: two accuracy rolls are made against the same defence
	 * roll, and it is enough that one of them beats it (OSRS Wiki, Osmumten's fang).
	 */
	static double fang(long attackRoll, long defenceRoll)
	{
		if (attackRoll < 0 || defenceRoll < 0)
		{
			return withRollBelowZero(attackRoll, defenceRoll);
		}
		// in double, where the squares of rolls in the millions have room to spare
		double a = attackRoll;
		double d = defenceRoll;
		if (a >= d)
		{
			return 1 - (d + 2) * (2 * d + 3) / (6 * (a + 1) * (a + 1));
		}
		return a * (4 * a + 5) / (6 * (a + 1) * (d + 1));
	}

	/**
	 * The same inside the Tombs of Amascut: the standard check is made, and when it fails it is made once more, with a new
	 * defence roll as well. The attack misses only when both fail.
	 */
	static double fangInTheTombs(long attackRoll, long defenceRoll)
	{
		double miss = 1 - standard(attackRoll, defenceRoll);
		return 1 - miss * miss;
	}

	/**
	 * The average of a fight with the Confliction gauntlets, unarmed or with a one-handed weapon: after a missed magic
	 * attack the next one on the same enemy rolls its accuracy twice (OSRS Wiki, Confliction gauntlets).
	 */
	static double confliction(long attackRoll, long defenceRoll)
	{
		double oneRoll = standard(attackRoll, defenceRoll);
		// two accuracy rolls against one defence roll, as with the fang
		double twoRolls = fang(attackRoll, defenceRoll);
		return twoRolls / (1 + twoRolls - oneRoll);
	}

	/**
	 * The chance of a freeze on one of the few monsters where it grows with the magic accuracy roll, whatever the monster's
	 * defence, until it is guaranteed: 1 from that roll on. Under it NaN, as no page gives the chance (OSRS Wiki, Nylocas
	 * Matomenos and Corpse (Xarth)).
	 *
	 * @param baseMagicLevel the player's own Magic level, without a boost
	 * @param guaranteedBonus the magic attack bonus set for the monster: 140 on the Nylocas Matomenos, 75 on the Corpse
	 */
	static double freeze(long attackRoll, int baseMagicLevel, int guaranteedBonus)
	{
		long guaranteedRoll = (baseMagicLevel + 9L) * (guaranteedBonus + 64L);
		return attackRoll >= guaranteedRoll ? 1 : Double.NaN;
	}

	/**
	 * The chance when one of the rolls is below 0, as a bonus under -64 makes it. An attack roll of 0 or less never lands
	 * where the defence roll is not below 0 too: with a magic attack bonus of -64 or lower no spell deals damage (OSRS Wiki,
	 * Splashing). A positive attack roll hardly ever misses against a negative defence roll, which is taken as never. With
	 * both of them 0 or less it can miss, and how often is not said (OSRS Wiki, Zombified Spawn).
	 */
	private static double withRollBelowZero(long attackRoll, long defenceRoll)
	{
		return attackRoll > 0 ? 1 : defenceRoll >= 0 ? 0 : Double.NaN;
	}
}
