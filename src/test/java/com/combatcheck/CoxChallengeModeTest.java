/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.api.ChatMessageType;
import org.junit.Test;

/**
 * Challenge Mode read from the game's message at the raid's start (the varbit can read 0
 * there), and the Deathly ranger of a big raid, whose Magic level the OSRS Wiki does not give.
 */
public class CoxChallengeModeTest
{
	@Test
	public void theGamesMessagesTellTheMode()
	{
		// the game's messages on the tick the raid begins
		assertEquals(Boolean.FALSE, CoxChallengeMode.read(ChatMessageType.FRIENDSCHATNOTIFICATION,
			"<col=ef20ff>The raid has begun!</col>"));
		assertEquals(Boolean.TRUE, CoxChallengeMode.read(ChatMessageType.FRIENDSCHATNOTIFICATION,
			"Map Layout: Challenge Mode (Full)."));
		assertEquals(Boolean.TRUE, CoxChallengeMode.read(ChatMessageType.GAMEMESSAGE, "Map Layout: Challenge Mode (Full)."));
		// a player typing the same words says nothing, nor do the raid's other messages
		assertNull(CoxChallengeMode.read(ChatMessageType.PUBLICCHAT, "Map Layout: Challenge Mode (Full)."));
		assertNull(CoxChallengeMode.read(ChatMessageType.FRIENDSCHAT, "The raid has begun!"));
		assertNull(CoxChallengeMode.read(ChatMessageType.FRIENDSCHATNOTIFICATION,
			"<col=ef20ff>Your party has entered the dungeons! Come and join them now.</col>"));
		assertNull(CoxChallengeMode.read(ChatMessageType.FRIENDSCHATNOTIFICATION, null));
	}

	/**
	 * The Deathly ranger's Magic level with a party: for one player it is his Defence, and no page of the OSRS Wiki says if it
	 * grows as the Defence or as the other levels do ({@link CoxScaling#known}). Which of the Twisted bow and Tumeken's shadow
	 * is first depends on it, so neither has a figure and neither is pointed at. Melee does not read it.
	 */
	@Test
	public void noFigureByAMagicLevelTheWikiDoesNotGive() throws java.io.IOException
	{
		StyleData data = new StyleData();
		StyleData.Monster ranger = data.monster(7559);

		SetCalc.Player ranged = new SetCalc.Player();
		ranged.ranged = 112;
		ranged.prayerRanged = 120;
		ranged.prayerRangedStrength = 123;
		SetCalc.Player magic = new SetCalc.Player();
		magic.magic = 112;
		magic.prayerMagic = 125;
		magic.prayerMagicDamage = 4;

		SetCalc.Loadout tbow = new SetCalc.Loadout();
		tbow.weaponName = "Twisted bow";
		tbow.category = "Bow";
		tbow.speed = 6;
		tbow.styles = data.styles(20997);
		tbow.stab = -3;
		tbow.slash = -3;
		tbow.crush = -3;
		tbow.magic = 4;
		tbow.ranged = 243;
		tbow.strength = 6;
		tbow.rangedStrength = 104;
		tbow.magicDamage = 2;
		SetCalc.Loadout shadow = new SetCalc.Loadout();
		shadow.weaponName = "Tumeken's shadow";
		shadow.category = "Powered Staff";
		shadow.speed = 5;
		shadow.styles = data.styles(27275);
		shadow.stab = 5;
		shadow.slash = 5;
		shadow.crush = 5;
		shadow.magic = 162;
		shadow.ranged = -6;
		shadow.strength = 6;
		shadow.rangedStrength = 3;
		shadow.magicDamage = 25;

		SetCalc.Loadout scythe = new SetCalc.Loadout();
		scythe.weaponName = "Scythe of vitur";
		scythe.category = "Scythe";
		scythe.speed = 5;
		scythe.styles = data.styles(22325);
		scythe.slash = 210;
		scythe.strength = 138;

		for (boolean challenge : new boolean[]{true, false})
		{
			CoxScaling.Raid raid = new CoxScaling.Raid(23, challenge);
			SetCalc.Target t = ranger.target(CoxScaling.levels(ranger, raid));
			t.levelsUnknown = !CoxScaling.known(ranger, raid, false);
			t.magicUnknown = !CoxScaling.known(ranger, raid, true);
			double bow = SetCalc.perTick(tbow, ranged, t, false);
			double staff = SetCalc.perTick(shadow, magic, t, false);
			assertEquals(-1, bow, 0);
			assertEquals(-1, staff, 0);
			assertTrue(Double.isNaN(SetCalc.gain(bow, staff)) && Double.isNaN(SetCalc.gain(staff, bow)));
			assertTrue(SetCalc.perTick(scythe, new SetCalc.Player(), t, false) > 0);
		}
		// alone his levels are on his page
		CoxScaling.Raid alone = new CoxScaling.Raid(1, true);
		SetCalc.Target t = ranger.target(CoxScaling.levels(ranger, alone));
		t.magicUnknown = !CoxScaling.known(ranger, alone, true);
		assertTrue(SetCalc.perTick(tbow, ranged, t, false) > 0 && SetCalc.perTick(shadow, magic, t, false) > 0);
	}
}
