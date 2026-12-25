/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import org.junit.Test;

/**
 * What the OSRS Wiki says of the Tombs of Amascut, on the monsters of the plugin's table: each test names the page and its
 * revision, read on 2026-12-25.
 */
public class ToaScalingWikiTest
{
	private static final StyleData DATA = data();
	/** Everything that can raise hitpoints, at its most. */
	private static final ToaScaling.Raid MOST = new ToaScaling.Raid(600, 8, 6, 6, 6, 6);

	/**
	 * "Tombs of Amascut" (15439241) and "Tombs of Amascut/Strategies" (15434007): 2% for every 5 raid levels, +40% at 100
	 * and +200% at 500, on the defence roll and on the hitpoints. "Zebak" (15398327) has 580.
	 */
	@Test
	public void raidLevel()
	{
		StyleData.Monster zebak = monster(11730, "Zebak", 580);
		assertEquals(100, ToaScaling.invocation(zebak, level(100)));
		assertEquals(10000, ToaScaling.defenceRoll(10000, 0));
		assertEquals(10200, ToaScaling.defenceRoll(10000, 5));
		assertEquals(14000, ToaScaling.defenceRoll(10000, 100));
		assertEquals(30000, ToaScaling.defenceRoll(10000, 500));
		assertEquals("100.98, rounded down", 100, ToaScaling.defenceRoll(99, 5));
		assertEquals(580, ToaScaling.hitpoints(zebak, level(0)));
		assertEquals(812, ToaScaling.hitpoints(zebak, level(100)));
		assertEquals(1740, ToaScaling.hitpoints(zebak, level(500)));
	}

	/**
	 * "Tombs of Amascut" (15439241), changes, "Arcane Scarab" (15267014), "Spitting Scarab" (15200313) and "Soldier Scarab"
	 * (15200314): the Defence of the scarabs in Kephri's encounter does not scale. That is not said of their hitpoints, nor of
	 * Kephri: ids 11719 and 11721. "Tombs of Amascut/Strategies" (15434007), Mass Incubation: the raid level does not affect
	 * the Agile Scarab's stats.
	 */
	@Test
	public void kephrisScarabs()
	{
		int[] hitpoints = {10, 40, 40, 40, 30};
		for (int id = 11723; id <= 11727; id++)
		{
			StyleData.Monster scarab = DATA.monster(id);
			assertTrue(scarab.name, scarab.name.contains("Scarab"));
			assertEquals(hitpoints[id - 11723], scarab.hitpoints);
			assertEquals(0, ToaScaling.invocation(scarab, level(100)));
			assertEquals(id == 11727 ? 30 : hitpoints[id - 11723] * 14 / 10, ToaScaling.hitpoints(scarab, level(100)));
		}
		assertEquals(100, ToaScaling.invocation(monster(11719, "Kephri", 150), level(100)));
		assertEquals(100, ToaScaling.invocation(monster(11721, "Kephri", 80), level(100)));
	}

	/**
	 * "Tumeken's Warden" (15430751) and "Elidinis' Warden" (15423651), changes: the raid level gives the core a quarter of
	 * the hitpoints that it gives the others, so +10% at 100 and +50% at 500. Nothing is said of its defence.
	 */
	@Test
	public void core()
	{
		for (int id : new int[]{11755, 11758, 11770, 11771})
		{
			StyleData.Monster core = DATA.monster(id);
			assertEquals(4500, core.hitpoints);
			assertEquals(4950, ToaScaling.hitpoints(core, level(100)));
			assertEquals(6750, ToaScaling.hitpoints(core, level(500)));
			assertEquals(500, ToaScaling.invocation(core, level(500)));
		}
	}

	/** "Tombs of Amascut" (15439241): 8% for the first path level and 5% for each one after it. Akkha has 400. */
	@Test
	public void pathSteps()
	{
		int[] hitpoints = {400, 432, 452, 472, 492, 512, 532};
		for (int het = 0; het <= 6; het++)
		{
			ToaScaling.Raid raid = new ToaScaling.Raid(0, 1, 0, 0, het, 0);
			assertEquals(hitpoints[het], ToaScaling.hitpoints(monster(11789, "Akkha", 400), raid));
		}
	}

	/**
	 * Each boss grows with its own path: "Zebak" (15398327), "Kephri" (15200302), "Akkha" (15440299), "Akkha's Shadow"
	 * (15258628) and "Ba-Ba" (15200300). By "Tombs of Amascut" (15439241) the Wardens are of no path; nor is their Obelisk,
	 * "Obelisk (Tombs of Amascut)" (15200324).
	 */
	@Test
	public void pathOfEachBoss()
	{
		assertPaths("626 580 580 580", "Zebak", 580, 11730, 11732);
		assertPaths("150 162 150 150", "Kephri", 150, 11719);
		assertPaths("80 86 80 80", "Kephri", 80, 11721);
		assertPaths("400 400 432 400", "Akkha", 400, 11789, 11790, 11791, 11792, 11793, 11794, 11795, 11796);
		assertPaths("70 70 75 70", "Akkha's Shadow", 70, 11797, 11798, 11799);
		assertPaths("380 380 380 410", "Ba-Ba", 380, 11778, 11779, 11780);
		assertPaths("260 260 260 260", "Obelisk (Tombs of Amascut)", 260, 11751);
		assertPaths("140 140 140 140", "Elidinis' Warden", 140, 11753, 11754);
		assertPaths("140 140 140 140", "Tumeken's Warden", 140, 11756, 11757);
		assertPaths("4500 4500 4500 4500", "Elidinis' Warden", 4500, 11755, 11771);
		assertPaths("4500 4500 4500 4500", "Tumeken's Warden", 4500, 11758, 11770);
		assertPaths("880 880 880 880", "Elidinis' Warden", 880, 11761, 11763);
		assertPaths("880 880 880 880", "Tumeken's Warden", 880, 11762, 11764);
	}

	/** "Tombs of Amascut" (15439241): 90% for the second and the third member, 60% for each one after them. */
	@Test
	public void partySteps()
	{
		int[] hitpoints = {400, 400, 760, 1120, 1360, 1600, 1840, 2080, 2320};
		for (int size = 0; size <= 8; size++)
		{
			assertEquals(hitpoints[size], ToaScaling.hitpoints(monster(11789, "Akkha", 400), party(size)));
		}
	}

	/**
	 * "Tombs of Amascut" (15439241): the party raises the bosses. No page says that it raises the rooms' monsters, nor which
	 * of them a path does: here only the raid level.
	 */
	@Test
	public void partyOfEachBoss()
	{
		assertEquals(1102, ToaScaling.hitpoints(monster(11730, "Zebak", 580), party(2)));
		assertEquals(285, ToaScaling.hitpoints(monster(11719, "Kephri", 150), party(2)));
		assertEquals(133, ToaScaling.hitpoints(monster(11797, "Akkha's Shadow", 70), party(2)));
		assertEquals(722, ToaScaling.hitpoints(monster(11778, "Ba-Ba", 380), party(2)));
		assertEquals(494, ToaScaling.hitpoints(monster(11751, "Obelisk (Tombs of Amascut)", 260), party(2)));
		assertEquals(266, ToaScaling.hitpoints(monster(11753, "Elidinis' Warden", 140), party(2)));
		assertEquals(266, ToaScaling.hitpoints(monster(11756, "Tumeken's Warden", 140), party(2)));
		assertEquals(8550, ToaScaling.hitpoints(monster(11770, "Tumeken's Warden", 4500), party(2)));
		assertEquals(102, ToaScaling.hitpoints(monster(11705, "Crocodile (Tombs of Amascut)", 30), MOST));
	}

	/** The hitpoints that no page gives in a raid: the scarabs', the eggs' and the crocodiles'. */
	@Test
	public void hitpointsNotKnown()
	{
		for (int id : new int[]{11723, 11724, 11725, 11726, 11727, 11729, 11705})
		{
			assertFalse(DATA.monster(id).name, ToaScaling.hitpointsKnown(DATA.monster(id)));
		}
		for (int id : new int[]{11730, 11719, 11721, 11789, 11797, 11778, 11751, 11753, 11756, 11762, 11770, 11771, 11709, 11781, 2215})
		{
			assertTrue(DATA.monster(id).name, ToaScaling.hitpointsKnown(DATA.monster(id)));
		}
	}

	/**
	 * "Tombs of Amascut" (15439241), changes: the hitpoints of the baboons are static. "Tombs of Amascut/Strategies"
	 * (15434007): the ones Ba-Ba calls have 10.
	 */
	@Test
	public void baboons()
	{
		assertEquals(10, ToaScaling.hitpoints(DATA.monster(11781), MOST));
		for (int id = 11709; id <= 11718; id++)
		{
			StyleData.Monster baboon = DATA.monster(id);
			assertTrue(baboon.name, baboon.name.contains("Baboon"));
			assertEquals(baboon.name, baboon.hitpoints, ToaScaling.hitpoints(baboon, MOST));
			assertEquals(600, ToaScaling.invocation(baboon, MOST));
		}
	}

	/**
	 * "Maximum ranged hit" (15402785): 17,350 for the last Warden, raid level 600 and eight players. No page says how it is
	 * rounded: the formula gives 17,353.6, here 17,353, and the difference is accepted.
	 */
	@Test
	public void lastWarden()
	{
		assertEquals(17350, ToaScaling.hitpoints(monster(11762, "Tumeken's Warden", 880), MOST), 3);
	}

	/** Not from a page: what is not scaled. */
	@Test
	public void ownStats()
	{
		StyleData.Monster outside = monster(2215, "General Graardor", 255);
		assertEquals(255, ToaScaling.hitpoints(outside, MOST));
		assertEquals(0, ToaScaling.invocation(outside, MOST));
		assertEquals(580, ToaScaling.hitpoints(monster(11730, "Zebak", 580), null));
		assertEquals(0, ToaScaling.invocation(monster(11730, "Zebak", 580), null));
	}

	/** Not from a page: raids are compared by their numbers. */
	@Test
	public void raid()
	{
		ToaScaling.Raid raid = new ToaScaling.Raid(300, 4, 1, 2, 3, 5);
		assertEquals(raid, new ToaScaling.Raid(300, 4, 1, 2, 3, 5));
		assertEquals(raid.hashCode(), new ToaScaling.Raid(300, 4, 1, 2, 3, 5).hashCode());
		assertNotEquals(raid, new ToaScaling.Raid(305, 4, 1, 2, 3, 5));
		assertNotEquals(raid, new ToaScaling.Raid(300, 3, 1, 2, 3, 5));
		assertNotEquals(raid, new ToaScaling.Raid(300, 4, 0, 2, 3, 5));
		assertNotEquals(raid, new ToaScaling.Raid(300, 4, 1, 0, 3, 5));
		assertNotEquals(raid, new ToaScaling.Raid(300, 4, 1, 2, 0, 5));
		assertNotEquals(raid, new ToaScaling.Raid(300, 4, 1, 2, 3, 0));
		assertEquals("raid level 300, party of 4, Crondis 1, Scabaras 2, Het 3, Apmeken 5", raid.toString());
	}

	/** The table's monster with this id, which has the name and the hitpoints of its page. */
	private static StyleData.Monster monster(int id, String title, int hitpoints)
	{
		StyleData.Monster m = DATA.monster(id);
		assertEquals(title, m.name);
		assertEquals(title + " " + id, hitpoints, m.hitpoints);
		return m;
	}

	private static StyleData data()
	{
		try
		{
			return new StyleData();
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	private static ToaScaling.Raid level(int raidLevel)
	{
		return new ToaScaling.Raid(raidLevel, 1, 0, 0, 0, 0);
	}

	private static ToaScaling.Raid party(int size)
	{
		return new ToaScaling.Raid(0, size, 0, 0, 0, 0);
	}

	/** The hitpoints with the first level of only one path: Crondis, Scabaras, Het, then Apmeken. */
	private static void assertPaths(String expected, String title, int hitpoints, int... ids)
	{
		for (int id : ids)
		{
			StyleData.Monster m = monster(id, title, hitpoints);
			assertEquals(title + ", id " + id, expected, ToaScaling.hitpoints(m, new ToaScaling.Raid(0, 1, 1, 0, 0, 0))
				+ " " + ToaScaling.hitpoints(m, new ToaScaling.Raid(0, 1, 0, 1, 0, 0))
				+ " " + ToaScaling.hitpoints(m, new ToaScaling.Raid(0, 1, 0, 0, 1, 0))
				+ " " + ToaScaling.hitpoints(m, new ToaScaling.Raid(0, 1, 0, 0, 0, 1)));
		}
	}
}
