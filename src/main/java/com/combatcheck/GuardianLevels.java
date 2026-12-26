/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The Archive Guardian's Defence and Magic by the damage it took on the ground: "Once returning to the air, the boss will
 * readjust its base levels depending on the damage dealt whilst grounded; if defence reducing special attacks were used, the
 * boss will take the lower value. Defence = 260 - (130 * damage / grounded_base_hp), Magic = 250 + (125 * damage /
 * grounded_base_hp)" (OSRS Wiki, The Fractured Archive/Strategies, 2026-12-23). They are counted on the
 * ground already, by the health it has left there, which goes on from one landing to the next.
 * <p>
 * And whether it stays in the air to the end: "Once its true health reaches 33%, the enrage phase of the fight begins", in
 * which, its shield broken, "the Guardian will continue to levitate" (the same page), with the form it has on the ground.
 */
final class GuardianLevels
{
	/** On the ground, where it can lose its own health; in its enrage in the air too. */
	static final int GROUND = 16660;
	/** In the air, where it loses only its shield's. */
	static final int FLIGHT = 16659;
	/** Its enrage: so much of its own health, in percent, or less. */
	private static final int ENRAGE = 33;

	/** The health each one has left on the ground, {now, most}, as last seen. */
	private final Map<Object, int[]> left = new HashMap<>();
	/** Those seen in the air, until the health they came back with is known. */
	private final Set<Object> flew = new HashSet<>();
	/** Those that do not land any more. */
	private final Set<Object> aloft = new HashSet<>();

	/** It is in the air, with its shield. */
	void flies(Object npc)
	{
		flew.add(npc);
	}

	/** Whether it is in the air to the end, on its own health: out of reach of melee but a polearm's, as in flight. */
	boolean aloft(Object npc)
	{
		return aloft.contains(npc);
	}

	/**
	 * Its health with the form it has on the ground: {@code now} of {@code most}, 0 or less while it is not shown. The game's
	 * boss health bar ({@code exact}) shows it as soon as the Guardian is back; the bar above it, only after a hit.
	 */
	void health(Object npc, int npcId, int now, int most, boolean exact)
	{
		if (npcId != GROUND)
		{
			return;
		}
		int[] before = left.get(npc);
		int[] seen = now > 0 && most > 0 ? new int[]{Math.min(now, most), most} : null;
		if (seen != null)
		{
			left.put(npc, seen);
		}
		// it can be taken to 33% on the ground too, where it is in reach until it takes off: what tells is the health it came
		// back with or, where that is not shown at once, the one it took off with
		int[] back = seen != null && exact || before == null ? seen : before;
		if (back != null && flew.remove(npc) && back[0] * 100L <= back[1] * (long) ENRAGE)
		{
			aloft.add(npc);
		}
	}

	/** {@code range} times the share of its health lost on the ground, rounded down; 0 before its first landing. */
	private int lost(Object npc, int range)
	{
		int[] health = left.get(npc);
		return health == null ? 0 : (int) ((long) range * (health[1] - health[0]) / health[1]);
	}

	/** The levels before any special attack, with the Magic it has now. The Defence is {@link #lowered}'s. */
	Levels full(Object npc, Levels full)
	{
		if (!left.containsKey(npc))
		{
			return full;
		}
		Levels l = full.copy();
		l.magic += lost(npc, 125);
		return l;
	}

	/** The levels after the special attacks: the lower of the Defence they left and the one the damage gives. */
	Levels lowered(Object npc, Levels after)
	{
		if (!left.containsKey(npc))
		{
			return after;
		}
		Levels l = after.copy();
		l.defence = Math.min(l.defence, 260 - lost(npc, 130));
		return l;
	}

	/** Drops this NPC: it died or went away. */
	void forget(Object npc)
	{
		left.remove(npc);
		flew.remove(npc);
		aloft.remove(npc);
	}

	void clear()
	{
		left.clear();
		flew.clear();
		aloft.clear();
	}
}
