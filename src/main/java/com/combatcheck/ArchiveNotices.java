/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * Two reminders of the Fractured Archive, each about what the player does, told after it is done:
 * <ul>
 * <li>Dreadnoth's Jellies (no other weapon is pointed at on them): a chinchompa on Short fuse, where the Medium fuse is the
 * one, and the Ancient Magicks cast on them, where a chinchompa is the one.</li>
 * <li>The special attack bar left unused: half of it or more for 50 ticks with a melee weapon in hand against a monster
 * of the raid melee reaches, and the Crimson kisten (50%) carried.</li>
 * </ul>
 */
final class ArchiveNotices
{
	/** Dreadnoth's Jelly. */
	static final int JELLY = 16666;
	/** How long a reminder told after the fact stays (a cast on a Jelly): 8 ticks, about 5 s. */
	static final int NOTICE_TICKS = 8;
	/** A Jelly attacked this tick or up to this many before: the game shows no target between two attacks in the raid. */
	static final int JELLY_TICKS = 5;
	/** The casting animations: 10092 in the Fractured Archive for the Ancient Magicks, 1978 and 1979 the older ones. */
	private static final int[] CAST_ANIMATIONS = {1978, 1979, 10092};
	/** The fuse to throw with on the Jellies. */
	static final String MEDIUM_FUSE = "Medium fuse";
	/** Half the bar, the Crimson kisten's special attack, in the game's tenths of a percent. */
	static final int KISTEN_COST = 500;
	/** The ticks the bar is left at half or more before the reminder: the 30 seconds that give back 10% of it. */
	static final int UNUSED_TICKS = 50;
	/** The item the reminder of the bar names. */
	static final String KISTEN = "Crimson kisten";

	/** A reminder: the item it shows, 0 for none, and its words. */
	static final class Notice
	{
		final int itemId;
		final String text;

		Notice(int itemId, String text)
		{
			this.itemId = itemId;
			this.text = text;
		}
	}

	private ArchiveNotices()
	{
	}

	/** True for a chinchompa on Short fuse thrown at a Jelly. */
	static boolean shortFuseOnJelly(boolean onJelly, String category, String styleName)
	{
		return onJelly && "Chinchompas".equals(category) && "Short fuse".equals(styleName);
	}

	/** True for one of the casting animations. */
	static boolean castAnimation(int animation)
	{
		for (int a : CAST_ANIMATIONS)
		{
			if (a == animation)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * True for the Ancient Magicks on a Jelly: a cast at it on the Ancient spellbook, or a burst or a barrage on autocast
	 * while attacking it.
	 */
	static boolean ancientsOnJelly(boolean onJelly, boolean ancientSpellbook, int animation, int autocastSpell)
	{
		return onJelly && (ancientSpellbook && castAnimation(animation) || SetEffects.isManyTargetSpell(autocastSpell));
	}

	/**
	 * True when the bar is left unused: {@code energy} (tenths of a percent) at half or more since {@code since} for 50
	 * ticks, with a melee weapon in hand against a monster of the raid melee reaches, and the Crimson kisten carried.
	 */
	static boolean specUnused(boolean archiveMonster, boolean meleeReaches, boolean meleeInHand, boolean kistenCarried,
		int energy, int since, int tick)
	{
		return archiveMonster && meleeReaches && meleeInHand && kistenCarried && energy >= KISTEN_COST && since >= 0
			&& tick - since >= UNUSED_TICKS;
	}

	/**
	 * The tick the bar has been at half or more since: kept while it stays there without being used, the tick of now
	 * when it gets there or is used and stays there, -1 under half.
	 */
	static int unusedSince(int since, int energyBefore, int energy, int tick)
	{
		if (energy < KISTEN_COST)
		{
			return -1;
		}
		return since < 0 || energyBefore >= 0 && energy < energyBefore ? tick : since;
	}
}
