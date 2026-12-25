/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * The hitpoints of the monsters of the Theatre of Blood by the size of the party; nothing else of them changes with it.
 * Written from the OSRS Wiki: the pages "Theatre of Blood" and "Theatre of Blood/Strategies" and, for Entry Mode, some of
 * the bosses' own. The infoboxes have the hitpoints for a party of five.
 */
final class TobScaling
{
	private static final int FULL_PARTY = 5;

	private TobScaling()
	{
	}

	static final class Raid
	{
		/** The players in it, 1 to 5. */
		final int partySize;

		Raid(int partySize)
		{
			this.partySize = Math.max(1, Math.min(FULL_PARTY, partySize));
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Raid && partySize == ((Raid) o).partySize;
		}

		@Override
		public int hashCode()
		{
			return partySize;
		}

		@Override
		public String toString()
		{
			return "party of " + partySize;
		}
	}

	/**
	 * Whether the wiki gives the monster's hitpoints with that party. In Entry Mode only a party of five's are known: "The
	 * Maiden of Sugadinti", "Pestilent Bloat" and "Nylocas Vasilias" say that with one player they "can scale down to 20%",
	 * "Talk:Xarpus" has about a quarter, and no page has the numbers for two, three or four.
	 */
	static boolean hitpointsKnown(StyleData.Monster m, Raid raid)
	{
		return !entryMode(m) || raid == null || raid.partySize == FULL_PARTY;
	}

	/** One of Entry Mode's. The table has Verzik's first phase there (these three ids) as one of the other modes. */
	private static boolean entryMode(StyleData.Monster m)
	{
		return m.tobScaling == 'e' || m.id >= 10830 && m.id <= 10832;
	}

	/**
	 * The hitpoints with that party, from the infobox's. As they are given for another monster, with no raid, and in Entry
	 * Mode: ask {@link #hitpointsKnown} first.
	 */
	static int hitpoints(StyleData.Monster m, int hitpoints, Raid raid)
	{
		if (m.tobScaling != 'b' || entryMode(m) || raid == null)
		{
			return hitpoints;
		}
		// "Theatre of Blood": 75% with three players or fewer, 87.5% with four, all with five; here in eighths. The page
		// does not give how a fraction is rounded: down, as the wiki's combat pages do at every step.
		int eighths = Math.max(6, raid.partySize + 3);
		return hitpoints * eighths / 8;
	}

	/** Puts the hitpoints with that party in {@code l}: from the ones it has or, when it has none yet, from the table's. */
	static void apply(StyleData.Monster m, Raid raid, Levels l)
	{
		l.hitpoints = hitpoints(m, l.hitpoints > 0 ? l.hitpoints : m.hitpoints, raid);
	}
}
