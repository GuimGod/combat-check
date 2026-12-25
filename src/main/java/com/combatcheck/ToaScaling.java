/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * The defence rolls and the hitpoints of the monsters of the Tombs of Amascut in a raid. Written from the OSRS Wiki: the
 * pages "Tombs of Amascut", "Tombs of Amascut/Strategies" and the monsters' own.
 */
final class ToaScaling
{
	/** The titles of the bosses' pages, each with the level of its path. The Wardens and their Obelisk are of no path. */
	private static final Map<String, ToIntFunction<Raid>> BOSSES = Map.of(
		"Zebak", r -> r.crondis,
		"Kephri", r -> r.scabaras,
		"Akkha", r -> r.het,
		"Akkha's Shadow", r -> r.het,
		"Ba-Ba", r -> r.apmeken,
		"Tumeken's Warden", r -> 0,
		"Elidinis' Warden", r -> 0,
		"Obelisk (Tombs of Amascut)", r -> 0);
	/** The Wardens' core. The last two ids are not on the pages. */
	private static final Set<Integer> CORE = Set.of(11755, 11758, 11770, 11771);
	/** "Tombs of Amascut/Strategies": the Agile Scarab's stats are not affected by the raid level. */
	private static final int AGILE_SCARAB = 11727;

	static final class Raid
	{
		final int raidLevel;
		/** 0 when it is not known: nothing is added for it. */
		final int partySize;
		/** The level of each path, 0 to 6. */
		final int crondis;
		final int scabaras;
		final int het;
		final int apmeken;

		Raid(int raidLevel, int partySize, int crondis, int scabaras, int het, int apmeken)
		{
			this.raidLevel = raidLevel;
			this.partySize = partySize;
			this.crondis = crondis;
			this.scabaras = scabaras;
			this.het = het;
			this.apmeken = apmeken;
		}

		@Override
		public boolean equals(Object o)
		{
			if (!(o instanceof Raid))
			{
				return false;
			}
			Raid r = (Raid) o;
			return raidLevel == r.raidLevel && partySize == r.partySize && crondis == r.crondis && scabaras == r.scabaras
				&& het == r.het && apmeken == r.apmeken;
		}

		@Override
		public int hashCode()
		{
			return Objects.hash(raidLevel, partySize, crondis, scabaras, het, apmeken);
		}

		@Override
		public String toString()
		{
			return "raid level " + raidLevel + ", party of " + partySize + ", Crondis " + crondis + ", Scabaras " + scabaras
				+ ", Het " + het + ", Apmeken " + apmeken;
		}
	}

	/** The raid level that the monster's defence roll grows with: 0 for Kephri's scarabs, which no longer scale. */
	static int invocation(StyleData.Monster m, Raid raid)
	{
		boolean kephrisScarab = m.id >= 11723 && m.id <= 11727;
		return raid == null || !m.toa || kephrisScarab ? 0 : raid.raidLevel;
	}

	/** The raid level raises the roll, not the Defence level: 2% for every 5. */
	static long defenceRoll(long roll, int invocation)
	{
		return roll * (250 + invocation) / 250;
	}

	/** The baboons of the Path of Apmeken and the ones Ba-Ba calls: their hitpoints are the same in every raid. */
	private static boolean baboon(int npcId)
	{
		return npcId >= 11709 && npcId <= 11718 || npcId == 11781;
	}

	/**
	 * Whether the pages give what {@link #hitpoints} needs: they do for the bosses, the Wardens, the Obelisk and the baboons.
	 * Which of the raid level, a path and the party raise the hitpoints of the others (Kephri's scarabs and eggs, the
	 * crocodiles) no page says.
	 */
	static boolean hitpointsKnown(StyleData.Monster m)
	{
		return !m.toa || baboon(m.id) || CORE.contains(m.id) || BOSSES.containsKey(m.name);
	}

	/**
	 * The monster's hitpoints in the raid. No page says how they are rounded: here down, at the end. The ones that are not
	 * known ({@link #hitpointsKnown}) only grow with the raid level here.
	 */
	static int hitpoints(StyleData.Monster m, Raid raid)
	{
		if (raid == null || !m.toa || baboon(m.id) || m.id == AGILE_SCARAB)
		{
			return m.hitpoints;
		}
		boolean core = CORE.contains(m.id);
		// in thousandths: the core gets a quarter of what the raid level gives the others
		int level = 1000 + raid.raidLevel * (core ? 1 : 4);
		int path = BOSSES.getOrDefault(m.name, r -> 0).applyAsInt(raid);
		int pathPercent = path == 0 ? 100 : 103 + 5 * path;
		int members = core || BOSSES.containsKey(m.name) ? raid.partySize : 1;
		int partyPercent = 100;
		for (int member = 2; member <= members; member++)
		{
			partyPercent += member <= 3 ? 90 : 60;
		}
		return (int) ((long) m.hitpoints * level * pathPercent * partyPercent / 10_000_000);
	}
}
