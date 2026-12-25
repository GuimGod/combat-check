/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * A monster's levels before the special attacks' drains: as the raid scales them ({@link CoxScaling}, {@link TobScaling},
 * {@link ToaScaling}), then as the phase it is in changes them ({@link FightPhases}). The drains come last ({@link
 * DefenceDrains#apply}).
 */
final class MonsterLevels
{
	private MonsterLevels()
	{
	}

	/**
	 * The monster's levels scaled for the raid it is in. Each raid only touches the monsters of its own (the last two
	 * change only the hitpoints); a null raid leaves them as the table has them.
	 */
	static Levels scaled(StyleData.Monster monster, CoxScaling.Raid cox, TobScaling.Raid tob, ToaScaling.Raid toa)
	{
		Levels l = CoxScaling.levels(monster, cox);
		TobScaling.apply(monster, tob, l);
		if (toa != null && monster.toa)
		{
			l.hitpoints = ToaScaling.hitpoints(monster, toa);
		}
		return l;
	}

	/**
	 * A boss of the Fractured Archive with the most hitpoints the game's boss health bar shows for it ({@code barMax}, 0
	 * when the bar shows none): the raid gives its bosses more hitpoints with a bigger party (the formula is not
	 * published), and the bar has them already
	 * scaled, so they are taken from it as they are; without the bar the plugin passes the OSRS Wiki's table for the team
	 * ({@link ArchiveScaling}). With neither (0), and for any other monster, it is left as it is.
	 */
	static Levels fromBar(StyleData.Monster monster, Levels l, int barMax)
	{
		if (!monster.fracturedArchive || barMax <= 0)
		{
			return l;
		}
		Levels b = l.copy();
		b.hitpoints = barMax;
		return b;
	}

	/** Araxxor as his health has him, enraged or not ({@link FightPhases#araxxor}); any other monster is left as it is. */
	static Levels enraged(StyleData.Monster monster, Levels l, int health)
	{
		return monster.araxxorEnrage ? FightPhases.araxxor(l, health) : l;
	}

	/** Vardorvis with the Defence his health leaves him ({@link FightPhases#vardorvisDefence}); any other monster as it is. */
	static Levels vardorvis(StyleData.Monster monster, Levels l, int health)
	{
		if (!"Vardorvis".equals(monster.name))
		{
			return l;
		}
		Levels e = l.copy();
		e.defence = FightPhases.vardorvisDefence(monster.level, health, l.hitpoints);
		return e;
	}

	/**
	 * The Wardens of the Tombs of Amascut's third phase once enraged: Defence 180 instead of 150 (the calculator's Enraged
	 * version; OSRS Wiki: below 5% of its hitpoints for the first time, the Warden heals 20% and its Defence is set to
	 * 180, which the drains can take down to 120 again). Any other monster, or a Warden not enraged, is left as it is.
	 */
	static Levels wardenEnraged(StyleData.Monster monster, Levels l, boolean enraged)
	{
		if (!enraged || monster.enragedDefence <= 0)
		{
			return l;
		}
		Levels e = l.copy();
		e.defence = monster.enragedDefence;
		return e;
	}
}
