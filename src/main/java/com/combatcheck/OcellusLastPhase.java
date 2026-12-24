/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Ocellus's third phase in the two moments his ranged and magic defence fall from +250 to +100: "Ocellus's magic and ranged
 * defensive bonuses will reduce to +100 from +250 while he is airborne and during his enrage phase. Upon entering the final
 * quadrant, his Defence will automatically reset to 166" (OSRS Wiki, Ocellus, 2026-12-22), "which can be lowered to 150"
 * (The Fractured Archive/Strategies). The calculator has the same two ("Phase 3 Untethered" and "Phase 4 Standard", 69eb3b4).
 *
 * <p>Read from what he says and does in front of everyone: in the air from "Untether..." to the landing's animation, 29
 * ticks after it; in the last quadrant from "End...". Only the figures change: no notice of the
 * plugin's tells of either (as for the reach of melee while he is in the air, which is left out), so another weapon or
 * other bolts are pointed at only when they deal more in every moment of the phase ({@link #moments}), through all of it,
 * and the attack style is the best over its Defences together.
 */
final class OcellusLastPhase
{
	/** Ocellus in his third phase (OSRS Wiki, Ocellus). */
	static final int OCELLUS = 16677;
	/** The animations of his landing after "Untether...". */
	private static final int LANDING = 14861;
	private static final int LANDED = 14862;
	/** The longest he is counted in the air, for a landing not seen. */
	static final int AIR_TICKS = 30;
	/** His ranged and magic defence then, and his Defence in the last quadrant. */
	static final int OPEN = 100;
	static final int LAST_DEFENCE = 166;
	/** The least the special attacks leave him. */
	static final int LEAST_DEFENCE = 150;

	/** The game tick each one took off on, while in the air; and the ones in the last quadrant. By the NPC itself. */
	private final Map<Object, Integer> since = new HashMap<>();
	private final Set<Object> last = new HashSet<>();

	/** What he says on game tick {@code tick}. True when it is the last quadrant's: the drains counted on him are gone. */
	boolean says(Object npc, int npcId, String text, int tick)
	{
		if (npcId != OCELLUS || text == null)
		{
			return false;
		}
		if (text.startsWith("Untether"))
		{
			since.put(npc, tick);
		}
		// "End..." alone: "Everything... ends..." and "This end... comes..." are other attacks'
		else if (text.matches("End\\W*"))
		{
			since.remove(npc);
			return last.add(npc);
		}
		return false;
	}

	void animation(Object npc, int npcId, int animation)
	{
		if (npcId == OCELLUS && (animation == LANDING || animation == LANDED))
		{
			since.remove(npc);
		}
	}

	/** True while his ranged and magic defence are +100 on game tick {@code tick}. */
	boolean open(Object npc, int tick)
	{
		Integer start = since.get(npc);
		return last.contains(npc) || start != null && tick - start <= AIR_TICKS;
	}

	/** His levels, with the Defence of the last quadrant once in it. */
	DefenceDrains.Levels levels(Object npc, DefenceDrains.Levels full)
	{
		if (!last.contains(npc))
		{
			return full;
		}
		DefenceDrains.Levels l = full.copy();
		l.defence = LAST_DEFENCE;
		return l;
	}

	/** The Defences of the phase: its start's, the last quadrant's and the least. {@code row} is his. */
	static int[] defences(StyleData.Monster row)
	{
		return new int[]{row.level, LAST_DEFENCE, LEAST_DEFENCE};
	}

	/**
	 * Ocellus in each moment of the phase, for what must not change with them: {@code t} at the most and the least Defence of
	 * the phase and at the last quadrant's, each with his bonuses up ({@code row}'s) and down.
	 */
	static List<SetCalc.Target> moments(StyleData.Monster row, DefenceDrains.Levels full, Consumer<SetCalc.Target> rest)
	{
		List<SetCalc.Target> all = new ArrayList<>();
		for (int defence : defences(row))
		{
			for (int down = 0; down < 2; down++)
			{
				SetCalc.Target t = row.target(full);
				rest.accept(t);
				t.defenceLevel = defence;
				if (down == 1)
				{
					open(t);
				}
				all.add(t);
			}
		}
		return all;
	}

	/** Puts the +100 on the target {@code t}: light, standard and heavy ranged, and magic. */
	static void open(SetCalc.Target t)
	{
		t.light = OPEN;
		t.standard = OPEN;
		t.heavy = OPEN;
		t.magic = OPEN;
	}

	/** Drops this NPC: it died or went away. */
	void forget(Object npc)
	{
		since.remove(npc);
		last.remove(npc);
	}

	void clear()
	{
		since.clear();
		last.clear();
	}
}
