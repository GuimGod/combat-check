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
 * What the OSRS Wiki says of the hitpoints of the Theatre of Blood by the size of the party, on the monsters of the plugin's
 * table: each test names the page and its revision, read on 2026-12-25.
 */
public class TobScalingWikiTest
{
	private static final StyleData DATA = data();

	/** Sotetseg in the three modes, by the ids of his page (15366015). */
	private static final StyleData.Monster NORMAL = DATA.monster(8388);
	private static final StyleData.Monster HARD = DATA.monster(10868);
	private static final StyleData.Monster ENTRY = DATA.monster(10865);
	private static final StyleData.Monster OUTSIDE = DATA.monster(6766);

	@Test
	public void theMonstersOfTheseTests()
	{
		assertEquals("b b e", NORMAL.tobScaling + " " + HARD.tobScaling + " " + ENTRY.tobScaling);
		assertEquals(0, OUTSIDE.tobScaling);
	}

	/** "Theatre of Blood" (15432778): 75% with three players or fewer, 87.5% with four, all with five. Hard Mode too. */
	@Test
	public void shares()
	{
		for (StyleData.Monster monster : new StyleData.Monster[]{NORMAL, HARD})
		{
			assertEquals("750 750 750 875 1000", byParty(monster, 1000));
		}
	}

	/** "Theatre of Blood/Strategies" (15434605): the Nylocas Matomenos, 200 with five players, 175 with four, else 150. */
	@Test
	public void nylocasMatomenos()
	{
		assertEquals("150 150 150 175 200", byParty(NORMAL, 200));
	}

	/** Not from a page: a half is rounded down, as "Damage per second/Melee" (15391121) does at every step. */
	@Test
	public void roundedDown()
	{
		assertEquals("2625 2625 2625 3062 3500", byParty(NORMAL, 3500));
		assertEquals("0 0 0 0 1", byParty(NORMAL, 1));
	}

	/**
	 * "The Maiden of Sugadinti" (15383115) has a fifth for one player in Entry Mode and "Talk:Xarpus" (15263621) a quarter;
	 * no page has the numbers for two to four. They stay as the infobox has them, for a party of five, and are not known.
	 */
	@Test
	public void entryMode()
	{
		// Sotetseg, and Verzik in each of her phases
		for (int id : new int[]{10865, 10830, 10831, 10832, 10833, 10834, 10835})
		{
			StyleData.Monster entry = DATA.monster(id);
			assertEquals("" + id, "3400 3400 3400 3400 3400", byParty(entry, 3400));
			for (int partySize = 1; partySize <= 4; partySize++)
			{
				assertFalse("" + id, TobScaling.hitpointsKnown(entry, new TobScaling.Raid(partySize)));
			}
			assertTrue("" + id, TobScaling.hitpointsKnown(entry, new TobScaling.Raid(5)));
			assertTrue("" + id, TobScaling.hitpointsKnown(entry, null));
		}
		// her first phase in the other two modes
		for (int id : new int[]{8369, 8370, 8371, 10847, 10848, 10849})
		{
			assertEquals("" + id, "750 750 750 875 1000", byParty(DATA.monster(id), 1000));
		}
	}

	@Test
	public void knownForTheOthers()
	{
		for (StyleData.Monster monster : new StyleData.Monster[]{NORMAL, HARD, OUTSIDE})
		{
			for (int partySize = 1; partySize <= 5; partySize++)
			{
				assertTrue(TobScaling.hitpointsKnown(monster, new TobScaling.Raid(partySize)));
			}
			assertTrue(TobScaling.hitpointsKnown(monster, null));
		}
	}

	/** Not from a page: another monster, and a player who is not in the raid. */
	@Test
	public void notScaled()
	{
		assertEquals("150 150 150 150 150", byParty(OUTSIDE, 150));
		assertEquals(4000, TobScaling.hitpoints(NORMAL, 4000, null));
		assertEquals(4000, TobScaling.hitpoints(ENTRY, 4000, null));
	}

	/** Only the hitpoints change: "Theatre of Blood" (15432778). */
	@Test
	public void apply()
	{
		Levels l = CoxScaling.levels(NORMAL, null);
		int defence = l.defence;
		int full = l.hitpoints;
		assertTrue(full > 0);
		TobScaling.apply(NORMAL, new TobScaling.Raid(3), l);
		assertEquals(full * 3 / 4, l.hitpoints);
		assertEquals(defence, l.defence);

		// from the hitpoints that are there, or the table's when there are none
		Levels own = new Levels();
		own.hitpoints = 200;
		TobScaling.apply(NORMAL, new TobScaling.Raid(4), own);
		assertEquals(175, own.hitpoints);
		Levels empty = new Levels();
		TobScaling.apply(NORMAL, new TobScaling.Raid(5), empty);
		assertEquals(NORMAL.hitpoints, empty.hitpoints);

		// what another raid did stays
		Levels scaled = CoxScaling.levels(DATA.monster(7573), new CoxScaling.Raid(4, false));
		assertEquals(570, scaled.hitpoints);
		TobScaling.apply(DATA.monster(7573), null, scaled);
		assertEquals(570, scaled.hitpoints);
	}

	/** Not from a page: a party of none counts as one player, and more than five as five. */
	@Test
	public void raid()
	{
		assertEquals(1, new TobScaling.Raid(0).partySize);
		assertEquals(5, new TobScaling.Raid(8).partySize);
		assertEquals(750, TobScaling.hitpoints(NORMAL, 1000, new TobScaling.Raid(0)));
		assertEquals(1000, TobScaling.hitpoints(NORMAL, 1000, new TobScaling.Raid(8)));
		TobScaling.Raid raid = new TobScaling.Raid(4);
		assertEquals(raid, new TobScaling.Raid(4));
		assertEquals(raid.hashCode(), new TobScaling.Raid(4).hashCode());
		assertNotEquals(raid, new TobScaling.Raid(3));
		assertEquals("party of 4", raid.toString());
	}

	/** With one player, two, and so on up to five. */
	private static String byParty(StyleData.Monster monster, int hitpoints)
	{
		StringBuilder all = new StringBuilder();
		for (int partySize = 1; partySize <= 5; partySize++)
		{
			all.append(partySize > 1 ? " " : "")
				.append(TobScaling.hitpoints(monster, hitpoints, new TobScaling.Raid(partySize)));
		}
		return all.toString();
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
}
