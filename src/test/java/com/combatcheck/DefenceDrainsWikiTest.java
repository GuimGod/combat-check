/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static net.runelite.client.plugins.specialcounter.SpecialWeapon.ACCURSED_SCEPTRE;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.ARCLIGHT;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.BANDOS_GODSWORD;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.BARRELCHEST_ANCHOR;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.BONE_DAGGER;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.BULWARK;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.DARKLIGHT;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.DORGESHUUN_CROSSBOW;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.DRAGON_WARHAMMER;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.ELDER_MAUL;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.EMBERLIGHT;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.EYE_OF_AYAK;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.SEERCULL;
import static net.runelite.client.plugins.specialcounter.SpecialWeapon.TONALZTICS_OF_RALOS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/**
 * What the OSRS Wiki says of the special attacks that lower a monster's levels, and of the monsters they land on: each test
 * names the page and its revision, read on 2026-12-25.
 */
public class DefenceDrainsWikiTest
{
	private static final StyleData DATA = data();
	private static final int UNKNOWN = StyleData.UNKNOWN_LEVEL;

	/** A Lizardman shaman: no page gives it a rule of its own. */
	private static final int ANY = 6766;
	private static final int BORK = 16640;
	private static final int ARCHIVE_GUARDIAN = 16659;

	/**
	 * The monsters' pages: title, revision, NPC ids, then pairs of a full Defence and the least it can be left with. The
	 * full levels of the pages marked with a star are made up, for the rule holds for any. Some ids are RuneLite's.
	 */
	private static final String[][] LEAST_DEFENCE =
	{
		{"Verzik Vitur*", "15391510", "8369 8370 8371 8372 8373 8374 8375 10830 10831 10832 10833 10834 10835 10836 "
			+ "10847 10848 10849 10850 10851 10852 10853", "20 20", "200 200"},
		{"Vardorvis/Strategies*", "15438601", "12223 12426 12224 12228 12425 13656", "100 100", "250 250"},
		{"Sotetseg*", "15366015", "10864 10865 8387 8388 10867 10868", "200 100", "101 100", "100 100", "80 80"},
		{"The Nightmare*", "15435934", "9425 9426 9427 9428 9429 9430 9431 9432 9433 9460 378", "150 120", "110 110"},
		{"Phosani's Nightmare/Strategies", "15433859",
			"9416 9417 9418 9419 9420 9421 9422 9424 11153 11154 11155 377 9423", "150 120"},
		{"Tombs of Amascut/Strategies (Akkha)", "15434007", "11789 11790 11791 11792 11793 11794 11795 11796", "80 70"},
		{"Ba-Ba", "15200300", "11778 11779 11780", "80 60"},
		{"Kephri", "15200302", "11719 11720 11721", "80 60"},
		{"Zebak", "15398327", "11730 11732 11733", "70 50"},
		{"Obelisk", "15200324", "11751 11750 11752", "100 60"},
		{"Elidinis' Warden", "15423651", "11761 11763", "150 120", "180 120"},
		{"Tumeken's Warden", "15430751", "11762 11764", "150 120", "180 120"},
		{"Nex/Strategies", "15429987", "11278 11279 11280 11281 11282", "260 250"},
		{"Araxxor/Strategies", "15440732", "13668", "135 90", "170 125"},
		{"The Hueycoatl/Strategies", "15423972", "14009 14010 14011 14012 14013 14017 14014 14015", "125 120"},
		{"Yama", "15437789", "14176", "225 145"},
		{"Phantom Muspah/Strategies", "15420397", "12077 12078 12079 12080 12082", "200 125"},
		{"Doom of Mokhaiotl/Strategies", "15434940", "14707 14708 14709", "90 60"},
		{"Fragment of Seren Speed-Trialist*", "15366825", "8917 8918 8919 8920", "150 60"},
		{"Menaphite Akh*", "15383743", "11492", "150 100"},
		{"The Fractured Archive/Strategies (Archive Guardian)", "15440982", "16659 16660", "260 156"},
		{"The Fractured Archive/Strategies (Bork)", "15440982", "16640", "300 180"},
		{"The Fractured Archive/Strategies (Ezekiel)", "15440982", "16652", "200 120"},
		{"The Fractured Archive/Strategies (Moia)", "15440982", "16667", "195 117"},
		{"The Fractured Archive/Strategies (Xarth)", "15440982", "16684", "170 102"},
		{"The Fractured Archive/Strategies (Ocellus, first phase)", "15440982", "16673 16674", "215 129"},
		{"The Fractured Archive/Strategies (Ocellus, third phase)", "15440982", "16677", "250 150", "166 150"},
	};

	/** The monsters with a pace of their own: what the pages call them, NPC ids, the ticks for one level to come back. */
	private static final String[][] RESTORE_TICKS =
	{
		// "Corporeal Beast/Strategies" (15399011), "Phosani's Nightmare/Strategies" (15433859)
		{"Corporeal Beast", "319", "20"},
		{"Phosani's Nightmare", "9416 9417 9418 9419 9420 9421 9422 9424 11153 11154 11155 377 9423", "5"},
		// the Chambers of Xeric: the page of each monster, all with the same list
		{"Guardians", "7569 7570 7571 7572", "8"},
		{"Muttadiles", "7561 7562 7563", "15"},
		{"Vasa Nistirio", "7566 7567", "10"},
		{"Glowing crystal", "7568", "9"},
		{"Tekton", "7540 7541 7542 7543 7544 7545", "15"},
		{"Lizardman shamans", "7573 7574", "20"},
		{"Skeletal Mystics", "7604 7605 7606", "25"},
		{"Jewelled Crabs", "7576 7577 7578 7579", "1"},
		{"Vespula", "7530 7531 7532", "10"},
		{"Abyssal portal", "7533", "45"},
		{"Lux grubs", "7534 7535 7536 7537", "10000"},
		{"Vespine soldier, flying", "7538", "16"},
		{"Vespine soldier, walking", "7539", "10000"},
	};

	/**
	 * "Araxxor/Strategies" (15440732): enraged, his Defence is 35 higher, his Magic 28 and his Ranged 31, and "drained stats
	 * will carry over". A Dragon warhammer leaves him 95 of 135 and then 130 of 170; more of them 90 and then 125.
	 */
	@Test
	public void araxxorsEnrage()
	{
		StyleData.Monster araxxor = DATA.monster(13668);
		Levels calm = CoxScaling.levels(araxxor, null);
		Levels enraged = FightPhases.araxxor(calm, calm.hitpoints / 4);
		assertEquals("135 170", calm.defence + " " + enraged.defence);
		DefenceDrains one = drains(DRAGON_WARHAMMER, 40);
		assertEquals(95, DefenceDrains.left(araxxor, 13668, calm, one, 0).defence);
		Levels left = DefenceDrains.left(araxxor, 13668, enraged, one, 0);
		assertEquals(130, left.defence);
		assertEquals(enraged.magic, left.magic);
		assertEquals(enraged.ranged, left.ranged);
		assertEquals(131, DefenceDrains.left(araxxor, 13668, enraged, one, 100).defence);
		assertEquals(170, DefenceDrains.left(araxxor, 13668, enraged, one, 10000).defence);
		DefenceDrains three = drains(DRAGON_WARHAMMER, 40, DRAGON_WARHAMMER, 40, SEERCULL, 20);
		assertEquals(90, DefenceDrains.left(araxxor, 13668, calm, three, 0).defence);
		assertEquals(125, DefenceDrains.left(araxxor, 13668, enraged, three, 0).defence);
		assertEquals(calm.magic - 20 + 28, DefenceDrains.left(araxxor, 13668, enraged, three, 0).magic);
	}

	/** "Dragon warhammer" (15435628): 75 Defence, 22 taken, 53 left; then 15 taken, 38 left. */
	@Test
	public void dragonWarhammer()
	{
		assertEquals(53, defence(75, drains(DRAGON_WARHAMMER, 40)));
		assertEquals(38, defence(75, drains(DRAGON_WARHAMMER, 40, DRAGON_WARHAMMER, 1)));
	}

	/** "Elder maul" (15240979): 75 Defence, 26 taken, 49 left; then 17 taken, 32 left. */
	@Test
	public void elderMaul()
	{
		assertEquals(49, defence(75, drains(ELDER_MAUL, 1)));
		assertEquals(32, defence(75, drains(ELDER_MAUL, 1, ELDER_MAUL, 1)));
	}

	/**
	 * "Darklight" (15414370), "Arclight" (15438686): Strength, Attack and Defence lose 5% of their full level and 1, and two
	 * take 10% and 2; on a demon 10% and 1, and 20% and 2.
	 */
	@Test
	public void darklightAndArclight()
	{
		for (SpecialWeapon weapon : new SpecialWeapon[]{DARKLIGHT, ARCLIGHT})
		{
			assertEquals("94 94 94 100 100", stats(drains(weapon, 9).apply(all(100), false, 0)));
			assertEquals("88 88 88 100 100", stats(drains(weapon, 9, weapon, 9).apply(all(100), false, 0)));
			assertEquals("89 89 89 100 100", stats(drains(weapon, 9).apply(all(100), true, 0)));
			assertEquals("78 78 78 100 100", stats(drains(weapon, 9, weapon, 9).apply(all(100), true, 0)));
		}
	}

	/** "Emberlight" (15423820): the same, but 15% and 1 on a demon. */
	@Test
	public void emberlight()
	{
		assertEquals("94 94 94 100 100", stats(drains(EMBERLIGHT, 9).apply(all(100), false, 0)));
		assertEquals("84 84 84 100 100", stats(drains(EMBERLIGHT, 9).apply(all(100), true, 0)));
		assertEquals("68 68 68 100 100", stats(drains(EMBERLIGHT, 9, EMBERLIGHT, 9).apply(all(100), true, 0)));
	}

	/** Not from a page: the 5% of 75 is 3.75, rounded down before the 1. It is of the full level, whatever is left of it. */
	@Test
	public void demonbaneShare()
	{
		assertEquals(71, defence(75, drains(ARCLIGHT, 9)));
		assertEquals(67, defence(75, drains(ARCLIGHT, 9, ARCLIGHT, 9)));
		assertEquals(70 - 6, defence(100, drains(DRAGON_WARHAMMER, 40, ARCLIGHT, 9)));
	}

	/**
	 * "Bandos godsword" (15364757): as many levels as the damage, in the order Defence, Strength, Prayer, Attack, Magic and
	 * Ranged, each once the one before is at 0.
	 */
	@Test
	public void bandosGodsword()
	{
		String[][] left =
		{
			{"49", "20 30 1 10 5"}, {"50", "20 30 0 10 5"}, {"51", "20 29 0 10 5"}, {"80", "20 0 0 10 5"},
			{"85", "15 0 0 10 5"}, {"100", "0 0 0 10 5"}, {"104", "0 0 0 6 5"}, {"110", "0 0 0 0 5"}, {"113", "0 0 0 0 2"},
			{"200", "0 0 0 0 0"},
		};
		for (String[] damage : left)
		{
			DefenceDrains drains = drains(BANDOS_GODSWORD, Integer.valueOf(damage[0]));
			assertEquals(damage[0], damage[1], stats(drains.apply(levels(20, 30, 50, 10, 5), false, 0)));
		}
		DefenceDrains two = drains(BANDOS_GODSWORD, 30, BANDOS_GODSWORD, 30);
		assertEquals("20 20 0 10 5", stats(two.apply(levels(20, 30, 50, 10, 5), false, 0)));
	}

	/** "Bandos godsword" (15364757): "the current stat that is being drained must hit 0", and a cap keeps it over that. */
	@Test
	public void bandosGodswordAndACap()
	{
		DefenceDrains drains = drains(BANDOS_GODSWORD, 60, BANDOS_GODSWORD, 60);
		assertEquals("20 30 40 10 5", stats(drains.apply(levels(20, 30, 50, 10, 5), false, 40)));
	}

	/**
	 * "Tonalztics of Ralos" (15430236): an eighth of the Magic level off the Defence for each hit that landed. Not from the
	 * page: the 12.5 of 100 is rounded down, and it is of the Magic level that is left.
	 */
	@Test
	public void tonalzticsOfRalos()
	{
		assertEquals("100 100 88 100 100", stats(drains(TONALZTICS_OF_RALOS, 1).apply(all(100), false, 0)));
		assertEquals("100 100 76 100 100", stats(drains(TONALZTICS_OF_RALOS, 2).apply(all(100), false, 0)));
		assertEquals(80, drains(TONALZTICS_OF_RALOS, 2).apply(all(100), false, 80).defence);
		assertEquals(90, defence(100, drains(SEERCULL, 20, TONALZTICS_OF_RALOS, 1)));
		assertEquals(100, drains(TONALZTICS_OF_RALOS, 2).apply(100, 7, 0, false, 0).defence);
	}

	/**
	 * "Yama/Strategies" (15438195): 225 Defence to 191 and 250 Magic to 212. "Accursed sceptre" (15316849): a target of 80
	 * cannot be taken under 68, whatever the damage and however many times.
	 */
	@Test
	public void accursedSceptre()
	{
		Levels yama = levels(100, 100, 225, 250, 100);
		assertEquals("100 100 191 212 100", stats(drains(ACCURSED_SCEPTRE, 1).apply(yama, false, 0)));
		assertEquals("100 100 191 212 100", stats(drains(ACCURSED_SCEPTRE, 40, ACCURSED_SCEPTRE, 40).apply(yama, false, 0)));
		assertEquals("80 80 68 68 80", stats(drains(ACCURSED_SCEPTRE, 40, ACCURSED_SCEPTRE, 1).apply(all(80), false, 0)));
	}

	/** "Accursed sceptre" (15316849): "to a total de-buff of 15%". A level already lower stays; one between goes there. */
	@Test
	public void accursedSceptreAfterAnother()
	{
		assertEquals(158, defence(225, drains(DRAGON_WARHAMMER, 40)));
		assertEquals(158, defence(225, drains(DRAGON_WARHAMMER, 40, ACCURSED_SCEPTRE, 40)));
		assertEquals(191, defence(225, drains(BANDOS_GODSWORD, 20, ACCURSED_SCEPTRE, 40)));
		assertEquals(191 - 57, defence(225, drains(ACCURSED_SCEPTRE, 40, DRAGON_WARHAMMER, 40)));
	}

	/** "Seercull" (15322353): the damage off the Magic level, but only when it is not reduced already. */
	@Test
	public void seercull()
	{
		assertEquals("100 100 100 80 100", stats(drains(SEERCULL, 20).apply(all(100), false, 0)));
		assertEquals("100 100 100 80 100", stats(drains(SEERCULL, 20, SEERCULL, 30).apply(all(100), false, 0)));
		// reduced by another weapon
		assertEquals(85, drains(ACCURSED_SCEPTRE, 40, SEERCULL, 30).apply(all(100), false, 0).magic);
		// lowered Defence is no matter
		assertEquals(70, drains(DRAGON_WARHAMMER, 40, SEERCULL, 30).apply(all(100), false, 0).magic);
	}

	/** "Bone dagger" (15320268), "Dorgeshuun crossbow" (15395091): off the Defence, only when it is at its full level. */
	@Test
	public void boneDaggerAndDorgeshuunCrossbow()
	{
		for (SpecialWeapon weapon : new SpecialWeapon[]{BONE_DAGGER, DORGESHUUN_CROSSBOW})
		{
			assertEquals("100 100 92 100 100", stats(drains(weapon, 8).apply(all(100), false, 0)));
			assertEquals(92, defence(100, drains(weapon, 8, weapon, 8)));
			assertEquals(70, defence(100, drains(DRAGON_WARHAMMER, 40, weapon, 8)));
		}
	}

	/**
	 * "Barrelchest anchor" (15419327): 10% of the damage off one stat, Defence or, if it is at 1 already, Attack, then
	 * Ranged, then Magic. Not from the page: the 10% is rounded down.
	 */
	@Test
	public void barrelchestAnchor()
	{
		DefenceDrains drains = drains(BARRELCHEST_ANCHOR, 35);
		assertEquals("10 20 27 40 50", stats(drains.apply(levels(10, 20, 30, 40, 50), false, 0)));
		assertEquals("7 20 1 40 50", stats(drains.apply(levels(10, 20, 1, 40, 50), false, 0)));
		assertEquals("1 20 1 40 47", stats(drains.apply(levels(1, 20, 1, 40, 50), false, 0)));
		assertEquals("1 20 1 37 1", stats(drains.apply(levels(1, 20, 1, 40, 1), false, 0)));
		assertEquals("1 20 1 1 1", stats(drains.apply(levels(1, 20, 1, 1, 1), false, 0)));
		// lowered to 0 by another weapon
		assertEquals("7 20 0 40 50",
			stats(drains(BANDOS_GODSWORD, 30, BARRELCHEST_ANCHOR, 35).apply(levels(10, 20, 30, 40, 50), false, 0)));
	}

	/** Not from the page: 1 is the least it leaves, what is over goes to no other stat, and one at a cap is not at 1. */
	@Test
	public void barrelchestAnchorOnOneStat()
	{
		assertEquals("10 20 1 40 50",
			stats(drains(BARRELCHEST_ANCHOR, 80).apply(levels(10, 20, 3, 40, 50), false, 0)));
		assertEquals("10 20 30 40 50",
			stats(drains(BARRELCHEST_ANCHOR, 80).apply(levels(10, 20, 30, 40, 50), false, 30)));
	}

	/**
	 * "Eye of Ayak" (15414522): the damage off the magic defence bonus and no level, adding up, not below 0. "As Magic
	 * Defence is not a stat, NPCs cannot restore it".
	 */
	@Test
	public void eyeOfAyak()
	{
		assertEquals(30, magicDefence(50, ANY, drains(EYE_OF_AYAK, 20)));
		assertEquals(10, magicDefence(50, ANY, drains(EYE_OF_AYAK, 20, EYE_OF_AYAK, 20)));
		assertEquals(0, magicDefence(50, ANY, drains(EYE_OF_AYAK, 20, EYE_OF_AYAK, 20, EYE_OF_AYAK, 20)));
		assertEquals(0, magicDefence(0, ANY, drains(EYE_OF_AYAK, 20)));
		assertEquals(-15, magicDefence(-15, ANY, drains(EYE_OF_AYAK, 20)));
		assertEquals("100 100 100 100 100", stats(drains(EYE_OF_AYAK, 20).apply(all(100), false, 0)));

		Levels full = all(100);
		full.magicDefence = 50;
		assertEquals(30, drains(EYE_OF_AYAK, 20).apply(full, false, 0, ANY, 100000).magicDefence);
	}

	/**
	 * "Archive Guardian" (15435392): immune to the Eye of Ayak "if the damage dealt is less than half of its magic
	 * defence". In flight and on the ground, by the NPC's id or by the row it uses.
	 */
	@Test
	public void eyeOfAyakOnTheArchiveGuardian()
	{
		for (int id : new int[]{16659, 16660})
		{
			assertEquals(100, magicDefence(100, id, drains(EYE_OF_AYAK, 49)));
			assertEquals(50, magicDefence(100, id, drains(EYE_OF_AYAK, 50)));
			assertEquals(50, magicDefence(100, id, drains(EYE_OF_AYAK, 50, EYE_OF_AYAK, 24)));
			assertEquals(25, magicDefence(100, id, drains(EYE_OF_AYAK, 50, EYE_OF_AYAK, 25)));
		}
		assertEquals(51, magicDefence(100, ANY, drains(EYE_OF_AYAK, 49)));

		Levels full = all(100);
		full.magicDefence = 100;
		DefenceDrains drains = drains(EYE_OF_AYAK, 49);
		assertEquals(100, DefenceDrains.left(row(ARCHIVE_GUARDIAN), ANY, full, drains, 0).magicDefence);
		assertEquals(100, DefenceDrains.left(row(ANY), ARCHIVE_GUARDIAN, full, drains, 0).magicDefence);
		assertEquals(51, DefenceDrains.left(row(ANY), ANY, full, drains, 0).magicDefence);
	}

	/**
	 * "Damage per second/Melee" (15391121): one that lands deals 1 or more, so one of 0 failed. "Dinh's bulwark" (15428547)
	 * lowers nothing that is counted. Neither is kept, nor an anchor whose tenth is nothing.
	 */
	@Test
	public void notKept()
	{
		for (SpecialWeapon weapon : SpecialWeapon.values())
		{
			assertTrue(weapon.toString(), drains(weapon, 0).none());
			assertEquals(weapon.toString(), weapon == BULWARK, drains(weapon, 50).none());
			assertEquals(weapon.toString(), weapon == BULWARK || weapon == BARRELCHEST_ANCHOR, drains(weapon, 1).none());
		}
		assertTrue(drains(BARRELCHEST_ANCHOR, 9).none());
		assertFalse(drains(BARRELCHEST_ANCHOR, 10).none());
		assertTrue(drains(null, 50).none());
	}

	/** Each lands on what the ones before left: 30% of 100 and then 20, or 20 and then 30% of 80. */
	@Test
	public void order()
	{
		assertEquals(50, defence(100, drains(DRAGON_WARHAMMER, 40, BANDOS_GODSWORD, 20)));
		assertEquals(56, defence(100, drains(BANDOS_GODSWORD, 20, DRAGON_WARHAMMER, 40)));
	}

	/**
	 * "Dragon warhammer" (15435628), "Elder maul" (15240979): one that fails on Tekton still takes 5% of his Defence. Not
	 * from a page: of the level he has then, rounded down. His 205 is from "Tekton" (15395603).
	 */
	@Test
	public void hammersOnTekton()
	{
		DefenceDrains drains = new DefenceDrains();
		drains.add(DRAGON_WARHAMMER, 0, true);
		assertEquals(195, defence(205, drains));
		drains.add(ELDER_MAUL, 0, true);
		assertEquals(186, defence(205, drains));
		assertEquals(144, defence(205, onTekton(DRAGON_WARHAMMER, 40)));
		assertEquals(134, defence(205, onTekton(ELDER_MAUL, 1)));
	}

	/**
	 * "Tekton" (15395603): the Bandos godsword takes "a minimum of 10 defence levels, regardless of whether it hits".
	 * "Bandos godsword" (15364757): "following the stat drain order".
	 */
	@Test
	public void bandosGodswordOnTekton()
	{
		int[][] damages = {{0, 195}, {1, 195}, {10, 195}, {11, 194}, {30, 175}};
		for (int[] damage : damages)
		{
			assertEquals(damage[1], defence(205, onTekton(BANDOS_GODSWORD, damage[0])));
		}
		assertEquals("20 24 0 10 5", stats(onTekton(BANDOS_GODSWORD, 0).apply(levels(20, 30, 4, 10, 5), false, 0)));
	}

	/** Only those three take something from Tekton when they fail, and he takes the others as any monster. */
	@Test
	public void othersOnTekton()
	{
		for (SpecialWeapon weapon : SpecialWeapon.values())
		{
			boolean takes = weapon == DRAGON_WARHAMMER || weapon == ELDER_MAUL || weapon == BANDOS_GODSWORD;
			assertEquals(weapon.toString(), takes, !onTekton(weapon, 0).none());
			assertEquals(weapon.toString(), weapon != BULWARK, !onTekton(weapon, 50).none());
		}
		assertTrue(onTekton(BARRELCHEST_ANCHOR, 9).none());
		assertTrue(onTekton(null, 50).none());
		assertEquals(192, defence(205, onTekton(BONE_DAGGER, 13)));
		for (int id = 7539; id <= 7546; id++)
		{
			assertEquals(id >= 7540 && id <= 7545, DefenceDrains.tekton(id));
		}
	}

	/** The pages of the table, for every id: the number, and what a fight's worth of godswords leaves. */
	@Test
	public void leastDefence()
	{
		DefenceDrains drains = drains(BANDOS_GODSWORD, 150, BANDOS_GODSWORD, 150, BANDOS_GODSWORD, 150);
		for (String[] page : LEAST_DEFENCE)
		{
			for (int id : ids(page[2]))
			{
				for (int i = 3; i < page.length; i++)
				{
					int[] pair = ids(page[i]);
					String message = page[0] + " (" + page[1] + "), id " + id + " from " + pair[0];
					assertEquals(message, pair[1], DefenceDrains.floor(id, pair[0]));
					Levels left = DefenceDrains.left(row(ANY), id, levels(90, 90, pair[0], 90, 90), drains, 0);
					// and none of it goes on to the other levels
					assertEquals(message, "90 90 " + pair[1] + " 90 90", stats(left));
				}
			}
		}
		assertEquals(60, DefenceDrains.ARCHIVE_CAP_PERCENT);
	}

	/**
	 * "Temporary skill drain" (15419686): most monsters have no cap. "The Fractured Archive/Strategies" (15440982): neither
	 * has the Blade of Ocellus's second phase.
	 */
	@Test
	public void noLeastDefence()
	{
		for (int id : new int[]{ANY, 16675, 16676, 7542, 319, -1})
		{
			assertEquals(0, DefenceDrains.floor(id, 250));
		}
		assertEquals(0, DefenceDrains.left(row(ANY), ANY, all(250), drains(BANDOS_GODSWORD, 400), 0).defence);
	}

	/** Not from a page: never under 0 with few levels, nor up to the least Defence when the level is under it already. */
	@Test
	public void leastDefenceOfALowLevel()
	{
		assertEquals(0, DefenceDrains.floor(11278, 6));
		assertEquals(30, drains(DRAGON_WARHAMMER, 40).apply(all(30), false, 60).defence);
	}

	/** An NPC can use the row of another id: the higher of the two least Defences. Bork's is 180 of 300 (15440982). */
	@Test
	public void leastDefenceOfTheRowOrTheNpc()
	{
		DefenceDrains drains = drains(BANDOS_GODSWORD, 250);
		assertEquals(180, DefenceDrains.left(row(BORK), BORK, all(300), drains, 0).defence);
		assertEquals(180, DefenceDrains.left(row(BORK), ANY, all(300), drains, 0).defence);
		assertEquals(180, DefenceDrains.left(row(ANY), BORK, all(300), drains, 0).defence);
		// Nex 10 at most, Sotetseg 100 at least
		assertEquals(290, DefenceDrains.left(row(11278), 8388, all(300), drains, 0).defence);
		assertEquals(290, DefenceDrains.left(row(8388), 11278, all(300), drains, 0).defence);
	}

	/** Whether the monster is a demon is its row's to say, as Yama's does. */
	@Test
	public void demonByItsRow()
	{
		assertTrue(row(14176).demon);
		assertFalse(row(ANY).demon);
		assertEquals(225 - 23, DefenceDrains.left(row(14176), 14176, all(225), drains(ARCLIGHT, 9), 0).defence);
		assertEquals(225 - 12, DefenceDrains.left(row(ANY), ANY, all(225), drains(ARCLIGHT, 9), 0).defence);
	}

	/** "Awakener's orb" (15239080): the awakened bosses of Desert Treasure II "are now immune to stat drains". */
	@Test
	public void awakened()
	{
		StyleData.Monster awakened = DATA.monster(-12223);
		StyleData.Monster afterTheQuest = row(12223);
		assertTrue(awakened.awakened);
		assertTrue(DefenceDrains.immune(awakened));
		assertFalse(DefenceDrains.immune(afterTheQuest));
		Levels full = all(200);
		DefenceDrains drains = drains(ARCLIGHT, 9);
		assertSame(full, DefenceDrains.left(awakened, 12223, full, drains, 0));
		// "Vardorvis/Strategies" (15438601): after the quest only his Defence is not lowered
		assertEquals("189 189 200 200 200", stats(DefenceDrains.left(afterTheQuest, 12223, full, drains, 0)));
	}

	/**
	 * "Demonic Brutus" (15436678): "immune to stat drains". "Moons of Peril/Strategies" (15425462): no effect on the Blood,
	 * Eclipse and Blue Moon. "Yama" (15437789): the drains act on him.
	 */
	@Test
	public void immune()
	{
		Levels full = all(100);
		DefenceDrains drains = drains(DRAGON_WARHAMMER, 40);
		for (int id : new int[]{15628, 15629, 13011, 13012, 13013})
		{
			assertTrue("id " + id, DefenceDrains.immune(id));
			assertSame("id " + id, full, DefenceDrains.left(row(ANY), id, full, drains, 0));
		}
		assertTrue(DefenceDrains.immune(row(13011)));
		assertSame(full, DefenceDrains.left(row(13011), ANY, full, drains, 0));
		for (int id : new int[]{14176, ANY, 12223, -1})
		{
			assertFalse("id " + id, DefenceDrains.immune(id));
		}
		assertFalse(DefenceDrains.immune(row(14176)));
		assertFalse(DefenceDrains.immune((StyleData.Monster) null));
	}

	/** With nothing that lowered it, the levels are the same object; else another, and the full ones are not touched. */
	@Test
	public void fullLevelsAreNotTouched()
	{
		Levels full = all(100);
		full.magicDefence = 50;
		full.hitpoints = 700;
		assertSame(full, DefenceDrains.left(row(ANY), ANY, full, null, 0));
		assertSame(full, DefenceDrains.left(row(ANY), ANY, full, new DefenceDrains(), 0));
		Levels left = DefenceDrains.left(row(ANY), ANY, full, drains(BANDOS_GODSWORD, 130, EYE_OF_AYAK, 20), 0);
		assertEquals("100 70 0 100 100 30 700", stats(left) + " " + left.magicDefence + " " + left.hitpoints);
		assertEquals("100 100 100 100 100 50 700", stats(full) + " " + full.magicDefence + " " + full.hitpoints);
		assertNotSame(full, new DefenceDrains().apply(full, false, 0));
	}

	/** "Stat restoration" (15153239), "Temporary skill drain" (15419686): a level every 60 seconds, 100 ticks. */
	@Test
	public void standardRestore()
	{
		assertEquals(100, DefenceDrains.STANDARD_RESTORE_TICKS);
		// "Tombs of Amascut/Strategies" (15434007) has no number for Akkha (11789-11796), and the Ice demon (7584, 7585) is
		// not on the list of the Chambers of Xeric
		for (int id : new int[]{ANY, 7584, 7585, 11789, 11790, 11791, 11792, 11793, 11794, 11795, 11796})
		{
			assertRestores(id, 1, 100);
		}
	}

	@Test
	public void otherRestores()
	{
		for (String[] monster : RESTORE_TICKS)
		{
			for (int id : ids(monster[1]))
			{
				assertRestores(id, 1, Integer.parseInt(monster[2]));
			}
		}
	}

	/** "The Nightmare" (15435934): "20 per minute"; by "Phosani's Nightmare/Strategies" (15433859), once every minute. */
	@Test
	public void nightmareRestore()
	{
		for (int id : new int[]{9425, 9426, 9427, 9428, 9429, 9430, 9431, 9432, 9433, 9460, 378})
		{
			assertRestores(id, 20, 100);
		}
	}

	@Test
	public void nothingComesBack()
	{
		assertEquals(0, DefenceDrains.recovered(-1, 100000));
		assertEquals(0, DefenceDrains.recovered(ANY, 0));
		assertEquals(0, DefenceDrains.recovered(ANY, -500));
		assertEquals(53, drains(DRAGON_WARHAMMER, 40).apply(all(75), false, 0, -1, 100000).defence);
	}

	/** "Temporary skill drain" (15419686): a level of each drained stat, up to its own. 22 taken from 75 are 22 minutes. */
	@Test
	public void comesBackUpToTheFullLevel()
	{
		DefenceDrains drains = new DefenceDrains();
		drains.add(DRAGON_WARHAMMER, 40, false, 5000);
		int[][] defences =
			{{0, 53}, {99, 53}, {100, 54}, {199, 54}, {200, 55}, {2199, 74}, {2200, 75}, {2300, 75}, {90000, 75}};
		for (int[] defence : defences)
		{
			Levels left = drains.apply(all(75), false, 0, ANY, defence[0]);
			assertEquals("after " + defence[0], "75 75 " + defence[1] + " 75 75", stats(left));
		}
		assertEquals("95 95 95 100 100", stats(drains(ARCLIGHT, 9).apply(all(100), false, 0, ANY, 100)));
	}

	/**
	 * What is back by the tick of a special attack is back before it lands. The 5 that a Bone dagger took are back after 500
	 * ticks: only then does a second one find the full Defence that it needs.
	 */
	@Test
	public void comesBackBeforeTheNext()
	{
		int[][] seconds = {{499, 99}, {500, 92}, {501, 92}};
		for (int[] second : seconds)
		{
			DefenceDrains drains = new DefenceDrains();
			drains.add(BONE_DAGGER, 5, false, 2000);
			drains.add(BONE_DAGGER, 8, false, 2000 + second[0]);
			assertEquals("after " + second[0], second[1], drains.apply(all(100), false, 0, ANY, 0).defence);
		}
	}

	/**
	 * A Dragon warhammer takes 100 to 70. 400 ticks later the second takes 22 of 74, and 52 are left (it would be 53 if the
	 * fourth level came back after it). A tick sooner it takes 21 of 73, and the fourth is back on the next tick.
	 */
	@Test
	public void shareOfWhatCameBack()
	{
		DefenceDrains with = new DefenceDrains();
		with.add(DRAGON_WARHAMMER, 40, false, 1);
		with.add(DRAGON_WARHAMMER, 40, false, 401);
		assertEquals(52, with.apply(all(100), false, 0, ANY, 0).defence);
		assertEquals(52, with.apply(all(100), false, 0, ANY, 99).defence);
		assertEquals(53, with.apply(all(100), false, 0, ANY, 100).defence);

		DefenceDrains before = new DefenceDrains();
		before.add(DRAGON_WARHAMMER, 40, false, 1);
		before.add(DRAGON_WARHAMMER, 40, false, 400);
		assertEquals(52, before.apply(all(100), false, 0, ANY, 0).defence);
		assertEquals(53, before.apply(all(100), false, 0, ANY, 1).defence);
	}

	/** Not from a page: the minutes are counted from the first special attack, for every level. */
	@Test
	public void minutesFromTheFirst()
	{
		DefenceDrains drains = new DefenceDrains();
		drains.add(DRAGON_WARHAMMER, 40, false, 1000);
		drains.add(SEERCULL, 20, false, 1060);
		assertEquals(1060, drains.lastTick());
		String[][] levels = {{"0", "70 80"}, {"39", "70 80"}, {"40", "71 81"}, {"139", "71 81"}, {"140", "72 82"}};
		for (String[] level : levels)
		{
			Levels left = drains.apply(all(100), false, 0, ANY, Integer.parseInt(level[0]));
			assertEquals("after " + level[0], level[1], left.defence + " " + left.magic);
		}
	}

	/** The Nightmare (15435934) from 120 of 150, 20 at a time; the Corporeal Beast (15399011) a level every 20 ticks. */
	@Test
	public void comesBackAtItsOwnPace()
	{
		int[][] nightmare = {{99, 120}, {100, 140}, {199, 140}, {200, 150}};
		for (int[] defence : nightmare)
		{
			Levels left = DefenceDrains.left(row(ANY), 9425, all(150), drains(BANDOS_GODSWORD, 50), defence[0]);
			assertEquals("after " + defence[0], defence[1], left.defence);
		}
		assertEquals(240, DefenceDrains.left(row(ANY), 319, all(300), drains(BANDOS_GODSWORD, 60), 19).defence);
		assertEquals(255, DefenceDrains.left(row(ANY), 319, all(300), drains(BANDOS_GODSWORD, 60), 300).defence);
	}

	/** The tick of the last one that lowered something; one with no tick is on that same one. */
	@Test
	public void lastTick()
	{
		DefenceDrains drains = new DefenceDrains();
		assertTrue(drains.none());
		assertEquals(0, drains.lastTick());
		drains.add(DRAGON_WARHAMMER, 40, false);
		assertFalse(drains.none());
		assertEquals(0, drains.lastTick());
		drains.add(DRAGON_WARHAMMER, 40, false, 150);
		drains.add(DRAGON_WARHAMMER, 0, false, 170);
		assertEquals(150, drains.lastTick());
		drains.add(SEERCULL, 10, false);
		assertEquals(150, drains.lastTick());
		// all but the first landed after a level had come back
		assertEquals("100 100 50 90 100", stats(drains.apply(all(100), false, 0, ANY, 0)));
		assertEquals("100 100 50 90 100", stats(drains.apply(all(100), false, 0, ANY, -120)));
	}

	/**
	 * Not from a page: a level that the table does not give takes what comes to it and stays as not given. So the damage of
	 * a godsword or an anchor goes no further than it, and a Tonalztics takes nothing without the Magic level.
	 */
	@Test
	public void unknownLevel()
	{
		Levels left = drains(BANDOS_GODSWORD, 80, ARCLIGHT, 9).apply(50, 100, 10, false, 0);
		assertEquals(UNKNOWN + " " + UNKNOWN + " 0 100 " + UNKNOWN, stats(left));
		assertEquals(10, left.magicDefence);
		DefenceDrains drains = drains(BANDOS_GODSWORD, 80, BARRELCHEST_ANCHOR, 50);
		assertEquals(UNKNOWN + " 0 0 60 60", stats(drains.apply(levels(UNKNOWN, 60, 0, 60, 60), false, 0)));
		assertEquals(100, drains(TONALZTICS_OF_RALOS, 2).apply(100, UNKNOWN, 0, false, 0).defence);
		for (SpecialWeapon weapon : SpecialWeapon.values())
		{
			assertEquals(stats(all(UNKNOWN)), stats(drains(weapon, 50).apply(all(UNKNOWN), true, 0, ANY, 1000)));
		}
	}

	/** "Phantom Muspah/Strategies" (15420397): "until the shielded phase, where Muspah's defence resets to 200". */
	@Test
	public void phantomMuspahResets()
	{
		assertResets("12077 12078 12080 12082", "12079");
		assertKeeps("12077 12078 12080 12082", "12077 12078 12080 12082");
		assertKeeps("12079", "12077 12078 12079 12080 12082");
	}

	/** "Galvek" (15440443): "he will reset his Defence to its original level after every phase". Fire, air, water, earth. */
	@Test
	public void galvekResets()
	{
		assertPhases("8094 8095 8177", "8097", "8096", "8098 8178 8179");
	}

	/** "Ocellus" (15422202), "The Fractured Archive/Strategies" (15440982): each phase has its own Defence. */
	@Test
	public void ocellusResets()
	{
		assertPhases("16673 16674", "16675 16676", "16677");
	}

	/** "Sotetseg" (15366015): each time players are taken to the shadow realm, in Entry, normal and Hard Mode. */
	@Test
	public void sotetsegResets()
	{
		assertResets("10865", "10864");
		assertResets("8388", "8387");
		assertResets("10868", "10867");
		assertKeeps("10864 8387 10867", "10865 8388 10868");
	}

	/** "Kephri" (15200302): "the defence level is reset for the final phase". */
	@Test
	public void kephriResets()
	{
		assertResets("11719 11720", "11721");
		assertKeeps("11719 11720 11721", "11719 11720");
	}

	/** "Vet'ion" (15360817), "Calvar'ion" (15397210): going into the second form. Nothing is said of the way back. */
	@Test
	public void vetionResets()
	{
		assertResets("6611", "6612");
		assertResets("11993", "11994");
		assertKeeps("6612 11994", "6611 11993");
	}

	/** Two monsters are not two forms of one. */
	@Test
	public void otherMonstersDoNotReset()
	{
		assertKeeps("6611 8388 11719 8094 12077 -1 " + ANY, "11994 10864 16677 -1 " + ANY);
		assertKeeps("6611 8388 11719 8094 16673 -1 " + ANY, "12079");
	}

	/**
	 * "Theatre of Blood/Strategies" (15434605): the Bloat stomps "on the 30th tick of inactivity". When it shuts down on
	 * tick 100, that is the first and 129 the 30th. The ids are of "Pestilent Bloat" (15436624), the animation RuneLite's.
	 */
	@Test
	public void bloat()
	{
		for (int id : new int[]{10812, 8359, 10813})
		{
			assertTrue(DefenceDrains.bloat(id));
		}
		assertFalse(DefenceDrains.bloat(ANY));
		assertEquals(8082, DefenceDrains.BLOAT_SLEEP_ANIMATION);
		assertEquals(29, DefenceDrains.BLOAT_STOMP_TICKS);
		assertFalse(DefenceDrains.bloatStomps(100, 100));
		assertFalse(DefenceDrains.bloatStomps(100, 128));
		assertTrue(DefenceDrains.bloatStomps(100, 129));
		assertTrue(DefenceDrains.bloatStomps(100, 131));
	}

	/** "Corporeal Beast/Strategies" (15399011): "will fully heal after three minutes if no one has attacked it". */
	@Test
	public void corporealBeastOutOfSight()
	{
		assertEquals(319, DefenceDrains.CORPOREAL_BEAST);
		assertEquals(300, DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS);
		assertTrue(DefenceDrains.keptOutOfSight(319));
		assertFalse(DefenceDrains.keptOutOfSight(ANY));
		assertFalse(DefenceDrains.keptOutOfSight(-1));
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

	private static StyleData.Monster row(int id)
	{
		return DATA.monster(id);
	}

	private static int[] ids(String ids)
	{
		return Arrays.stream(ids.split(" ")).mapToInt(Integer::parseInt).toArray();
	}

	private static Levels levels(int attack, int strength, int defence, int magic, int ranged)
	{
		Levels l = new Levels();
		l.attack = attack;
		l.strength = strength;
		l.defence = defence;
		l.magic = magic;
		l.ranged = ranged;
		return l;
	}

	private static Levels all(int level)
	{
		return levels(level, level, level, level, level);
	}

	/** Attack, Strength, Defence, Magic, Ranged. */
	private static String stats(Levels l)
	{
		return l.attack + " " + l.strength + " " + l.defence + " " + l.magic + " " + l.ranged;
	}

	/** Each weapon with its damage, one after the other on the same tick. */
	private static DefenceDrains drains(Object... specials)
	{
		DefenceDrains drains = new DefenceDrains();
		for (int i = 0; i < specials.length; i += 2)
		{
			drains.add((SpecialWeapon) specials[i], (Integer) specials[i + 1], false);
		}
		return drains;
	}

	private static DefenceDrains onTekton(SpecialWeapon weapon, int hit)
	{
		DefenceDrains drains = new DefenceDrains();
		drains.add(weapon, hit, true);
		return drains;
	}

	/** What is left of a Defence with no cap, on a monster with all its levels the same that is no demon. */
	private static int defence(int full, DefenceDrains drains)
	{
		return drains.apply(all(full), false, 0).defence;
	}

	private static int magicDefence(int bonus, int npcId, DefenceDrains drains)
	{
		Levels full = all(100);
		full.magicDefence = bonus;
		return drains.apply(full, false, 0, npcId, 0).magicDefence;
	}

	private static void assertRestores(int id, int levels, int ticks)
	{
		String message = "id " + id;
		assertEquals(message, 0, DefenceDrains.recovered(id, ticks - 1));
		assertEquals(message, levels, DefenceDrains.recovered(id, ticks));
		assertEquals(message, levels, DefenceDrains.recovered(id, 2 * ticks - 1));
		assertEquals(message, 3 * levels, DefenceDrains.recovered(id, 3 * ticks));
	}

	private static void assertResets(String from, String to)
	{
		assertReset(true, from, to);
	}

	private static void assertKeeps(String from, String to)
	{
		assertReset(false, from, to);
	}

	private static void assertReset(boolean expected, String from, String to)
	{
		for (int oldId : ids(from))
		{
			for (int newId : ids(to))
			{
				assertEquals(oldId + " to " + newId, expected, DefenceDrains.resets(oldId, newId));
			}
		}
	}

	/** Full again from any phase to another, and not between the ids of one phase. */
	private static void assertPhases(String... phases)
	{
		for (String from : phases)
		{
			for (String to : phases)
			{
				assertReset(!from.equals(to), from, to);
			}
		}
	}
}
