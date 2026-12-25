/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import org.junit.Test;

/**
 * What the OSRS Wiki says of the Chambers of Xeric, on the monsters of the plugin's table: each test names the page and its
 * revision, read on 2026-12-25.
 */
public class CoxScalingWikiTest
{
	private static final StyleData DATA = data();
	private static final boolean NORMAL = false;
	private static final boolean CHALLENGE = true;

	/**
	 * The monsters' pages: title, revision, NPC ids, then the stats for one player in a normal raid and in Challenge Mode,
	 * in the order hitpoints, Attack, Strength, Defence, Magic, Ranged. The table has a row less of the Scavenger beast (7549):
	 * the plugin finds that one by its name.
	 */
	private static final String[][] PAGES =
	{
		{"Tekton", "15395603", "7540 7541 7542 7543 7544 7545", "300 390 390 205 205 1", "450 585 585 246 246 1"},
		{"Great Olm", "15439672", "7551 7554", "800 250 250 150 250 250", "800 375 375 225 375 375"},
		{"Great Olm (Left claw)", "15439672", "7552 7555", "600 250 250 175 175 250", "600 375 375 262 262 375"},
		{"Great Olm (Right claw)", "15439672", "7550 7553", "600 250 250 175 87 250", "600 375 375 262 130 375"},
		{"Guardian (Chambers of Xeric)", "15315357", "7569 7570 7571 7572", "250 140 140 100 1 1", "375 210 210 150 1 1"},
		{"Skeletal Mystic", "15315352", "7604 7605 7606", "160 140 140 187 140 1", "240 210 210 280 210 1"},
		{"Deathly ranger", "15199986", "7559", "120 1 1 155 155 210", "180 1 1 232 232 315"},
		{"Deathly mage", "15199987", "7560", "120 1 1 155 210 1", "180 1 1 232 315 1"},
		{"Muttadile", "15387644", "7562", "250 150 150 138 1 150", "375 225 225 207 1 225"},
		{"Muttadile", "15387644", "7561 7563", "250 250 250 220 250 250", "375 375 375 330 375 375"},
		{"Vasa Nistirio", "15420277", "7566 7567", "300 1 1 175 230 230", "450 1 1 262 345 345"},
		{"Glowing crystal", "15315326", "7568", "120 1 1 100 100 1", "120 1 1 100 150 1"},
		// The next three have 288, 370 and 280 hitpoints on their pages. Here they follow the +50% of the page
		// "Chambers of Xeric/Challenge Mode" (15432782).
		{"Vespula", "15387648", "7530 7531 7532", "200 150 150 88 88 150", "300 225 225 132 132 225"},
		{"Abyssal portal", "15363203", "7533", "250 1 1 176 176 1", "375 1 1 264 264 1"},
		{"Vanguard", "15402259", "7527 7528 7529", "180 150 150 160 150 150", "270 225 225 240 225 225"},
		{"Ice demon", "15362927", "7584 7585", "140 1 1 160 390 390", "210 1 1 240 585 585"},
		{"Lizardman shaman (Chambers of Xeric)", "15408842", "7573 7574", "190 130 130 210 130 130",
			"285 195 195 315 195 195"},
		{"Scavenger beast", "15399360", "7548", "30 120 120 45 1 1", "45 180 180 67 1 1"},
		{"Vespine soldier", "15315334", "7538 7539", "100 150 150 40 40 1", "150 225 225 60 60 1"},
	};

	/** The pages of the monsters. */
	@Test
	public void onePlayer()
	{
		for (String[] page : PAGES)
		{
			for (String id : page[2].split(" "))
			{
				StyleData.Monster m = DATA.monster(Integer.parseInt(id));
				String message = page[0] + " (" + page[1] + "), id " + id;
				assertEquals(message, page[0], m.name);
				assertEquals(message, page[3], stats(m, 1, NORMAL));
				assertEquals(message, page[4], stats(m, 1, CHALLENGE));
			}
		}
	}

	/** "Talk:Chambers of Xeric/Strategies" (15438265), section "Scaling": Tekton and the small Muttadile. */
	@Test
	public void twoPlayers()
	{
		assertEquals("600 421 421 207 207 1", stats(monster("Tekton"), 2, NORMAL));
		assertEquals("500 162 162 139 1 162", stats(monster("Muttadile"), 2, NORMAL));
	}

	/**
	 * "User:MoistAnchovy/CoX megascale guide" (15315571), its formula by hand. Defence grows 3% for 4 players, 4% for 5 and
	 * 78% for 100; the other levels 10%, 18% and 162%.
	 */
	@Test
	public void guide()
	{
		StyleData.Monster shaman = monster("Lizardman shaman (Chambers of Xeric)");
		assertEquals("570 143 143 216 143 143", stats(shaman, 4, NORMAL));
		assertEquals("570 153 153 218 153 153", stats(shaman, 5, NORMAL));
		assertEquals("9690 340 340 373 340 340", stats(shaman, 100, NORMAL));
		assertEquals("2400 295 295 156 295 295", stats(monster("Great Olm"), 5, NORMAL));
	}

	/**
	 * "Chambers of Xeric/Challenge Mode" (15432782): half more for a party too. These numbers are the same in any order of
	 * the party and the mode. The crystals keep their Defence and hitpoints: "Glowing crystal" (15315326).
	 */
	@Test
	public void partyInChallengeMode()
	{
		assertEquals("480 165 165 194 165 1", stats(monster("Skeletal Mystic"), 5, NORMAL));
		assertEquals("720 247 247 291 247 1", stats(monster("Skeletal Mystic"), 5, CHALLENGE));
		assertEquals("360 1 1 104 100 1", stats(monster("Glowing crystal"), 5, NORMAL));
		assertEquals("360 1 1 104 150 1", stats(monster("Glowing crystal"), 5, CHALLENGE));
	}

	/**
	 * "Guardian (Chambers of Xeric)" (15315357), figure 2, with 99 Mining for everyone. Half more in Challenge Mode, by the
	 * page of the mode (15432782).
	 */
	@Test
	public void guardianHitpoints()
	{
		int[][] sizes = {{1, 250}, {2, 500}, {3, 599}, {4, 849}, {5, 948}, {100, 17601}};
		StyleData.Monster guardian = monster("Guardian (Chambers of Xeric)");
		for (int[] size : sizes)
		{
			assertEquals(size[1], levels(guardian, size[0], NORMAL).hitpoints);
		}
		assertEquals(750, levels(guardian, 2, CHALLENGE).hitpoints);
	}

	/**
	 * "User:MoistAnchovy/CoX megascale guide" (15315571): party size, then the hitpoints of the head and of a claw. They are
	 * the same in Challenge Mode: "Chambers of Xeric/Challenge Mode" (15432782).
	 */
	@Test
	public void olmHitpoints()
	{
		int[][] sizes =
		{
			{1, 800, 600}, {2, 1200, 900}, {3, 1600, 1200}, {7, 3200, 2400}, {8, 2400, 1800}, {16, 4400, 3300},
			{50, 13200, 9900}, {51, 13600, 10200}, {52, 13600, 10200}, {100, 13600, 10200},
		};
		for (int[] size : sizes)
		{
			for (boolean mode : new boolean[]{NORMAL, CHALLENGE})
			{
				assertEquals(size[1], levels(monster("Great Olm"), size[0], mode).hitpoints);
				assertEquals(size[2], levels(monster("Great Olm (Left claw)"), size[0], mode).hitpoints);
				assertEquals(size[2], levels(monster("Great Olm (Right claw)"), size[0], mode).hitpoints);
			}
		}
	}

	/** "Ice demon" (15362927) and "Guardian (Chambers of Xeric)" (15315357): a level of 1 stays 1, here for any party. */
	@Test
	public void levelOfOne()
	{
		for (int size = 1; size <= 100; size++)
		{
			for (boolean mode : new boolean[]{NORMAL, CHALLENGE})
			{
				Levels demon = levels(monster("Ice demon"), size, mode);
				Levels guardian = levels(monster("Guardian (Chambers of Xeric)"), size, mode);
				assertEquals("1 1 1 1", demon.attack + " " + demon.strength + " " + guardian.magic + " " + guardian.ranged);
			}
		}
	}

	/** The pages of the monsters give everything for one player. */
	@Test
	public void knownForOnePlayer()
	{
		for (String[] page : PAGES)
		{
			assertKnown(true, true, 1, NORMAL, page[0]);
			assertKnown(true, true, 1, CHALLENGE, page[0]);
		}
	}

	/** "User:MoistAnchovy/CoX megascale guide" (15315571) says how these grow. */
	@Test
	public void knownForAParty()
	{
		String[] titles = {"Great Olm", "Guardian (Chambers of Xeric)", "Skeletal Mystic", "Deathly mage", "Muttadile",
			"Vasa Nistirio", "Vanguard", "Ice demon", "Lizardman shaman (Chambers of Xeric)"};
		assertKnown(true, true, 2, NORMAL, titles);
		assertKnown(true, true, 100, CHALLENGE, titles);
	}

	/**
	 * On "Talk:Chambers of Xeric/Strategies" (15438265) Tekton's Magic, equal to his Defence, grows as his Defence does. No
	 * page says if the Magic of these does too: it is equal to their Defence, or half of it.
	 */
	@Test
	public void magicNotKnownForAParty()
	{
		String[] titles = {"Vespula", "Abyssal portal", "Deathly ranger", "Glowing crystal", "Great Olm (Left claw)",
			"Great Olm (Right claw)"};
		assertKnown(true, false, 2, NORMAL, titles);
		assertKnown(true, false, 100, CHALLENGE, titles);
	}

	/** "User:MoistAnchovy/CoX megascale guide" (15315571) does not cover them. */
	@Test
	public void nothingKnownForAParty()
	{
		assertKnown(false, false, 2, NORMAL, "Scavenger beast", "Vespine soldier");
		assertKnown(false, false, 100, CHALLENGE, "Scavenger beast", "Vespine soldier");
	}

	/** "Tekton" (15395603): his Defence and Magic in Challenge Mode are only there for one player. */
	@Test
	public void tektonNotKnownForAPartyInChallengeMode()
	{
		assertKnown(true, true, 2, NORMAL, "Tekton");
		assertKnown(false, false, 2, CHALLENGE, "Tekton");
	}

	/** What is not known for a party stays as the pages of the monsters have it for one player in that mode. */
	@Test
	public void notKnownStaysAsForOnePlayer()
	{
		assertEquals("30 120 120 45 1 1", stats(monster("Scavenger beast"), 5, NORMAL));
		assertEquals("45 180 180 67 1 1", stats(monster("Scavenger beast"), 5, CHALLENGE));
		assertEquals("150 225 225 60 60 1", stats(monster("Vespine soldier"), 5, CHALLENGE));
		assertEquals("450 585 585 246 246 1", stats(monster("Tekton"), 5, CHALLENGE));
		assertEquals(88, levels(monster("Vespula"), 5, NORMAL).magic);
		assertEquals(130, levels(monster("Great Olm (Right claw)"), 5, CHALLENGE).magic);
	}

	/** Not from a page: what is not scaled. */
	@Test
	public void ownStats()
	{
		StyleData.Monster outside = DATA.monster(6766);
		assertEquals("Lizardman shaman", outside.name);
		assertEquals("150 120 120 140 130 120", stats(outside, 5, CHALLENGE));
		assertEquals("300 390 390 205 205 1", stats(CoxScaling.levels(monster("Tekton"), null)));
		assertEquals(40, levels(monster("Ice demon"), 5, CHALLENGE).magicDefence);
		assertTrue(CoxScaling.known(outside, new CoxScaling.Raid(5, CHALLENGE), true));
		assertTrue(CoxScaling.known(monster("Scavenger beast"), null, true));
	}

	/** "Chambers of Xeric" (15438805): up to 100 players. */
	@Test
	public void raid()
	{
		assertEquals(1, new CoxScaling.Raid(0, NORMAL).partySize);
		assertEquals(100, new CoxScaling.Raid(101, NORMAL).partySize);
		CoxScaling.Raid raid = new CoxScaling.Raid(5, CHALLENGE);
		assertEquals(raid, new CoxScaling.Raid(5, CHALLENGE));
		assertEquals(raid.hashCode(), new CoxScaling.Raid(5, CHALLENGE).hashCode());
		assertNotEquals(raid, new CoxScaling.Raid(5, NORMAL));
		assertNotEquals(raid, new CoxScaling.Raid(4, CHALLENGE));
		assertEquals("party of 5, Challenge Mode", raid.toString());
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

	/** The first monster with that title: of the two Muttadiles, the small one. */
	private static StyleData.Monster monster(String title)
	{
		String[] page = Arrays.stream(PAGES).filter(p -> p[0].equals(title)).findFirst().orElseThrow();
		return DATA.monster(Integer.parseInt(page[2].split(" ")[0]));
	}

	private static Levels levels(StyleData.Monster m, int partySize, boolean mode)
	{
		return CoxScaling.levels(m, new CoxScaling.Raid(partySize, mode));
	}

	private static String stats(StyleData.Monster m, int partySize, boolean mode)
	{
		return stats(levels(m, partySize, mode));
	}

	/** In the order of the table of pages. */
	private static String stats(Levels l)
	{
		return l.hitpoints + " " + l.attack + " " + l.strength + " " + l.defence + " " + l.magic + " " + l.ranged;
	}

	private static void assertKnown(boolean withoutMagic, boolean withMagic, int partySize, boolean mode, String... titles)
	{
		CoxScaling.Raid raid = new CoxScaling.Raid(partySize, mode);
		for (String title : titles)
		{
			assertEquals(title + ", " + raid, withoutMagic, CoxScaling.known(monster(title), raid, false));
			assertEquals(title + ", " + raid + ", Magic", withMagic, CoxScaling.known(monster(title), raid, true));
		}
	}
}
