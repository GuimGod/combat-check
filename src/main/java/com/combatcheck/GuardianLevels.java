/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.HashMap;
import java.util.Map;

/**
 * The Archive Guardian's Defence and Magic by the damage it took on the ground: "Once returning to the air, the boss will
 * readjust its base levels depending on the damage dealt whilst grounded; if defence reducing special attacks were used, the
 * boss will take the lower value. Defence = 260 - (130 * damage / grounded_base_hp), Magic = 250 + (125 * damage /
 * grounded_base_hp)" (OSRS Wiki, The Fractured Archive/Strategies, 2026-12-23). They are counted on the
 * ground already, by the health it has left there, which goes on from one landing to the next.
 */
final class GuardianLevels
{
	/** On the ground, where it can lose its own health (in the air, 16659, only its shield's). */
	static final int GROUND = 16660;

	/** The health each one has left on the ground, {now, most}, as last seen. */
	private final Map<Object, int[]> left = new HashMap<>();

	/** Its health seen on the ground: {@code now} of {@code most}; nothing when the bar is not known (0). */
	void health(Object npc, int npcId, int now, int most)
	{
		if (npcId == GROUND && now > 0 && most > 0)
		{
			left.put(npc, new int[]{Math.min(now, most), most});
		}
	}

	/** {@code range} times the share of its health lost on the ground, rounded down; 0 before its first landing. */
	private int lost(Object npc, int range)
	{
		int[] health = left.get(npc);
		return health == null ? 0 : (int) ((long) range * (health[1] - health[0]) / health[1]);
	}

	/** The levels before any special attack, with the Magic it has now. The Defence is {@link #lowered}'s. */
	DefenceDrains.Levels full(Object npc, DefenceDrains.Levels full)
	{
		if (!left.containsKey(npc))
		{
			return full;
		}
		DefenceDrains.Levels l = full.copy();
		l.magic += lost(npc, 125);
		return l;
	}

	/** The levels after the special attacks: the lower of the Defence they left and the one the damage gives. */
	DefenceDrains.Levels lowered(Object npc, DefenceDrains.Levels after)
	{
		if (!left.containsKey(npc))
		{
			return after;
		}
		DefenceDrains.Levels l = after.copy();
		l.defence = Math.min(l.defence, 260 - lost(npc, 130));
		return l;
	}

	/** Drops this NPC: it died or went away. */
	void forget(Object npc)
	{
		left.remove(npc);
	}

	void clear()
	{
		left.clear();
	}
}
