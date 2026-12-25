/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.HashMap;
import java.util.Map;

/**
 * Bork of the Fractured Archive hit by the big cannon, read from what the game shows: he says "Oof." and plays the stun's
 * animation ({@link #STUNNED}). What it does to him is counted from there (OSRS Wiki, The Fractured Archive/Strategies,
 * "Big Cannon"): every melee attack on him lands for {@link #MELEE_LANDS_TICKS} ticks, and he has no flat armour for {@link
 * #NO_ARMOUR_TICKS}. He is angry again ("Bork very angry!!") and stomps before either is over: that ends neither.
 *
 * <p>While every melee attack lands, his stab and slash defence count 100 lower and his crush defence 50 lower, as in the
 * OSRS Wiki DPS calculator's phase "Stunned"; his Defence level is not lowered, so ranged and magic roll against it as
 * usual. His magic resistance counts as none in that phase too: how long that lasts no source says, so it is counted until
 * he is angry ({@link #TICKS}) and no longer. Only the figures change: nothing is drawn for the stun, and the Defence line
 * stays as it was.
 */
final class BorkStun
{
	/** Bork's NPC id. */
	static final int BORK = 16640;
	/** The animation of the stun. */
	static final int STUNNED = 14545;
	/** The stun itself, from "Oof." to "Bork very angry!!". */
	static final int TICKS = 14;
	/** Every melee attack on him lands until this many ticks after "Oof." ... */
	static final int MELEE_LANDS_TICKS = 26;
	/** ... and he has no flat armour until this many. */
	static final int NO_ARMOUR_TICKS = 32;
	/** The ticks since the last stun of a Bork that had none. */
	static final int NEVER = Integer.MAX_VALUE;

	/** The game tick each Bork's last stun began on, by the NPC itself. */
	private final Map<Object, Integer> began = new HashMap<>();

	/** Bork playing an animation on game tick {@code tick}: the stun's starts the count where none is running. */
	void animation(Object npc, int npcId, int animation, int tick)
	{
		if (npcId == BORK && animation == STUNNED && since(npc, tick) > NO_ARMOUR_TICKS)
		{
			began.put(npc, tick);
		}
	}

	/** What Bork says on game tick {@code tick}: each "Oof." starts the count again. */
	void says(Object npc, int npcId, String text, int tick)
	{
		if (npcId == BORK && text != null && text.startsWith("Oof"))
		{
			began.put(npc, tick);
		}
	}

	/** The ticks since this Bork's last stun began, on game tick {@code tick}; {@link #NEVER} for none. */
	int since(Object npc, int tick)
	{
		Integer start = began.get(npc);
		return start == null ? NEVER : tick - start;
	}

	/**
	 * Bork's armour and defence on the target {@code t} (his row's, taken once), {@code since} ticks after his last stun
	 * began: the armour his row ({@code base}) and the Smorks' health give ({@link BorkArmour#apply}), less what the stun
	 * still takes off.
	 */
	static void apply(SetCalc.Target t, int base, int quarters, int since)
	{
		BorkArmour.apply(t, base, quarters, since <= TICKS);
		if (since <= NO_ARMOUR_TICKS)
		{
			t.flatArmour = 0;
		}
		if (since <= MELEE_LANDS_TICKS)
		{
			stun(t);
		}
	}

	/** While every melee attack lands: his stab and slash defence 100 lower, his crush defence 50 lower. */
	static void stun(SetCalc.Target t)
	{
		t.meleeLands = true;
		t.stab -= 100;
		t.slash -= 100;
		t.crush -= 50;
	}

	/** Drops this NPC: it died or went away. */
	void forget(Object npc)
	{
		began.remove(npc);
	}

	void clear()
	{
		began.clear();
	}
}
