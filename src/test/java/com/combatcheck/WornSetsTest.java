/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WornSetsTest
{
	private static final String[] OBSIDIAN = {"Obsidian helmet", "Obsidian platebody", "Obsidian platelegs"};

	private static final String[] AHRIMS = {"Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt", "Ahrim's staff"};

	private static final String[] AHRIMS_AND_AMULET =
	{
		"Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt", "Ahrim's staff", "Amulet of the Damned"
	};

	private static final String[] KARILS =
	{
		"Karil's coif", "Karil's leathertop", "Karil's leatherskirt", "Karil's crossbow"
	};

	private static final String[] KARILS_AND_AMULET =
	{
		"Karil's coif", "Karil's leathertop", "Karil's leatherskirt", "Karil's crossbow", "Amulet of the Damned"
	};

	@Test
	public void obsidianArmourNeedsItsThreePieces()
	{
		assertNeedsEveryPiece(WornSets::obsidianArmour, OBSIDIAN);
	}

	@Test
	public void obsidianShieldAndCapeAreNoPartOfTheArmour()
	{
		for (int i = 0; i < OBSIDIAN.length; i++)
		{
			List<String> worn = without(OBSIDIAN, i);
			worn.addAll(Arrays.asList("Toktz-ket-xil", "Obsidian cape", "Berserker necklace"));
			assertFalse("without " + OBSIDIAN[i], WornSets.obsidianArmour(worn));
			worn.add(OBSIDIAN[i]);
			assertTrue(WornSets.obsidianArmour(worn));
		}
	}

	@Test
	public void berserkerNecklacePlainOrDressed()
	{
		assertTrue(WornSets.berserkerNecklace(Collections.singletonList("Berserker necklace")));
		assertTrue(WornSets.berserkerNecklace(Collections.singletonList("Berserker necklace (or)")));
		assertTrue(WornSets.berserkerNecklace(Arrays.asList("Obsidian helmet", null, "Berserker necklace (or)")));
	}

	@Test
	public void otherNamesAreNotTheBerserkerNecklace()
	{
		assertFalse(WornSets.berserkerNecklace(Arrays.asList(OBSIDIAN)));
		assertFalse(WornSets.berserkerNecklace(lookalikes("Berserker necklace")));
		assertFalse(WornSets.berserkerNecklace(lookalikes("Berserker necklace (or)")));
		assertFalse(WornSets.berserkerNecklace(Arrays.asList("Berserker necklace(or)", "Berserker necklace (e)")));
	}

	@Test
	public void chaosGauntletsWornOrNot()
	{
		assertTrue(WornSets.chaosGauntlets(Collections.singletonList("Chaos gauntlets")));
		assertTrue(WornSets.chaosGauntlets(Arrays.asList("Ahrim's hood", null, "Elemental amulet", "Chaos gauntlets")));
		assertFalse(WornSets.chaosGauntlets(Arrays.asList("Ahrim's hood", null, "Elemental amulet", "Ahrim's staff")));
	}

	@Test
	public void otherGlovesAreNotTheChaosGauntlets()
	{
		for (String gloves : new String[]{"Goldsmith gauntlets", "Cooking gauntlets", "Confliction gauntlets", "Gauntlets",
			"Chaos"})
		{
			assertFalse(gloves, WornSets.chaosGauntlets(Collections.singletonList(gloves)));
		}
		assertFalse(WornSets.chaosGauntlets(lookalikes("Chaos gauntlets")));
	}

	@Test
	public void chaosGauntletsInAnyCapitals()
	{
		assertAnyCapitals(WornSets::chaosGauntlets, "Chaos gauntlets");
		assertAnyCapitals(WornSets::chaosGauntlets, "Chaos Gauntlets");
		assertFalse(WornSets.chaosGauntlets(Collections.singletonList("COOKING GAUNTLETS")));
	}

	@Test
	public void chaosGauntletsWithNothingWorn()
	{
		assertFalse(WornSets.chaosGauntlets(null));
		assertFalse(WornSets.chaosGauntlets(Collections.emptyList()));
		assertFalse(WornSets.chaosGauntlets(Arrays.asList(null, null, "")));
	}

	@Test
	public void ahrimsNeedsEveryPieceAndTheAmulet()
	{
		assertNeedsEveryPiece(WornSets::ahrimsWithTheDamned, AHRIMS_AND_AMULET);
	}

	@Test
	public void ahrimsWorksHoweverWornDownItIs()
	{
		for (int i = 0; i < AHRIMS.length; i++)
		{
			for (String wear : new String[]{" 100", " 75", " 50", " 25"})
			{
				String piece = AHRIMS[i] + wear;
				assertTrue(piece, WornSets.ahrimsWithTheDamned(with(AHRIMS_AND_AMULET, i, piece)));
			}
		}
		assertNeedsEveryPiece(WornSets::ahrimsWithTheDamned, "Ahrim's hood 25", "Ahrim's robetop 100",
			"Ahrim's robeskirt 50", "Ahrim's staff 75", "Amulet of the Damned (full)");
	}

	@Test
	public void ahrimsBrokenPieceCountsForNothing()
	{
		for (int i = 0; i < AHRIMS.length; i++)
		{
			String broken = AHRIMS[i] + " 0";
			assertFalse(broken, WornSets.ahrimsWithTheDamned(with(AHRIMS_AND_AMULET, i, broken)));
		}
	}

	@Test
	public void ahrimsNameWithAnyOtherEndingIsNotThePiece()
	{
		for (int i = 0; i < AHRIMS.length; i++)
		{
			for (String ending : new String[]{"100", " 1000", " 10", " 5", " 750", " 025", " (25)", " (broken)", " 25 "})
			{
				String name = AHRIMS[i] + ending;
				assertFalse(name, WornSets.ahrimsWithTheDamned(with(AHRIMS_AND_AMULET, i, name)));
			}
		}
	}

	@Test
	public void ahrimsTakesTheAmuletFullOrNot()
	{
		int amulet = AHRIMS.length;
		for (String name : new String[]{"Amulet of the Damned", "Amulet of the Damned (full)"})
		{
			assertTrue(name, WornSets.ahrimsWithTheDamned(with(AHRIMS_AND_AMULET, amulet, name)));
		}
		for (String name : new String[]{"Amulet of avarice", "Amulet of air", "Salve amulet", "Amulet of the Damned 100"})
		{
			assertFalse(name, WornSets.ahrimsWithTheDamned(with(AHRIMS_AND_AMULET, amulet, name)));
		}
	}

	@Test
	public void karilsNeedsEveryPieceAndTheAmulet()
	{
		assertNeedsEveryPiece(WornSets::karilsWithTheDamned, KARILS_AND_AMULET);
	}

	@Test
	public void karilsWorksHoweverWornDownItIs()
	{
		for (int i = 0; i < KARILS.length; i++)
		{
			for (String wear : new String[]{" 100", " 75", " 50", " 25"})
			{
				String piece = KARILS[i] + wear;
				assertTrue(piece, WornSets.karilsWithTheDamned(with(KARILS_AND_AMULET, i, piece)));
			}
		}
		assertNeedsEveryPiece(WornSets::karilsWithTheDamned, "Karil's coif 75", "Karil's leathertop 25",
			"Karil's leatherskirt 100", "Karil's crossbow 50", "Amulet of the Damned (full)");
	}

	@Test
	public void karilsBrokenPieceCountsForNothing()
	{
		for (int i = 0; i < KARILS.length; i++)
		{
			String broken = KARILS[i] + " 0";
			assertFalse(broken, WornSets.karilsWithTheDamned(with(KARILS_AND_AMULET, i, broken)));
		}
	}

	@Test
	public void karilsNameWithAnyOtherEndingIsNotThePiece()
	{
		for (int i = 0; i < KARILS.length; i++)
		{
			for (String ending : new String[]{"100", " 1000", " 10", " 5", " 750", " 025", " (25)", " (broken)", " 25 "})
			{
				String name = KARILS[i] + ending;
				assertFalse(name, WornSets.karilsWithTheDamned(with(KARILS_AND_AMULET, i, name)));
			}
		}
	}

	@Test
	public void karilsTakesTheAmuletFullOrNot()
	{
		int amulet = KARILS.length;
		for (String name : new String[]{"Amulet of the Damned", "Amulet of the Damned (full)"})
		{
			assertTrue(name, WornSets.karilsWithTheDamned(with(KARILS_AND_AMULET, amulet, name)));
		}
		for (String name : new String[]{"Amulet of avarice", "Amulet of air", "Salve amulet", "Amulet of the Damned 100"})
		{
			assertFalse(name, WornSets.karilsWithTheDamned(with(KARILS_AND_AMULET, amulet, name)));
		}
	}

	@Test
	public void karilsIsNotAhrims()
	{
		assertFalse(WornSets.karilsWithTheDamned(Arrays.asList(AHRIMS_AND_AMULET)));
		assertFalse(WornSets.ahrimsWithTheDamned(Arrays.asList(KARILS_AND_AMULET)));
	}

	@Test
	public void karilsInAnyCapitals()
	{
		assertAnyCapitals(WornSets::karilsWithTheDamned, KARILS_AND_AMULET);
		assertAnyCapitals(WornSets::karilsWithTheDamned, "Karil's Coif 25", "Karil's Leathertop 50",
			"Karil's Leatherskirt 75", "Karil's Crossbow 100", "Amulet of the damned (Full)");
	}

	@Test
	public void karilsWithNothingWorn()
	{
		assertFalse(WornSets.karilsWithTheDamned(null));
		assertFalse(WornSets.karilsWithTheDamned(Collections.emptyList()));
		assertFalse(WornSets.karilsWithTheDamned(Arrays.asList(null, null, "")));
	}

	@Test
	public void karilsSecondHitIsHalfTheFirstOneTimeInFour()
	{
		assertEquals(0, WornSets.karilsSecondHit(0), 0);
		assertEquals(0, WornSets.karilsSecondHit(1), 0); // half is 0.5, down to 0
		assertEquals(0.25, WornSets.karilsSecondHit(2), 0); // half is 1, a quarter of it
		assertEquals(0.25, WornSets.karilsSecondHit(3), 0); // half is 1.5, down to 1
		assertEquals(5, WornSets.karilsSecondHit(40), 0); // half is 20
		assertEquals(4.5, WornSets.karilsSecondHit(37), 0); // half is 18.5, down to 18
	}

	@Test
	public void oneSetIsNotAnother()
	{
		assertFalse(WornSets.obsidianArmour(Arrays.asList(AHRIMS_AND_AMULET)));
		assertFalse(WornSets.ahrimsWithTheDamned(Arrays.asList(OBSIDIAN)));
	}

	@Test
	public void crystalArmourInStepsOfFivePercent()
	{
		assertCrystal(5, 2.5, "Crystal helm");
		assertCrystal(10, 5, "Crystal legs");
		assertCrystal(15, 7.5, "Crystal body");
	}

	@Test
	public void crystalArmourOutOfChargesGivesNothing()
	{
		assertCrystal(0, 0, "Crystal helm (inactive)");
		assertCrystal(0, 0, "Crystal legs (inactive)");
		assertCrystal(0, 0, "Crystal body (inactive)");
	}

	@Test
	public void gauntletArmourGivesNothing()
	{
		for (String material : new String[]{"Crystal", "Corrupted"})
		{
			for (String piece : new String[]{" helm", " legs", " body"})
			{
				for (String tier : new String[]{" (basic)", " (attuned)", " (perfected)"})
				{
					assertCrystal(0, 0, material + piece + tier);
				}
			}
		}
	}

	@Test
	public void otherItemsAreNotCrystalArmour()
	{
		for (String piece : new String[]{"Crystal helm", "Crystal legs", "Crystal body"})
		{
			for (String name : lookalikes(piece))
			{
				assertCrystal(0, 0, name);
			}
		}
		for (String name : new String[]{null, "", "Crystal", "Crystal helmet", "Corrupted body", "Crystal bow"})
		{
			assertCrystal(0, 0, name);
		}
	}

	@Test
	public void crystalBowsThatShoot()
	{
		assertTrue(WornSets.crystalBow("Crystal bow"));
		assertTrue(WornSets.crystalBow("Bow of Faerdhinen"));
		assertTrue(WornSets.crystalBow("Bow of Faerdhinen (c)"));
	}

	@Test
	public void crystalBowsWithoutChargesOrFromTheGauntletAreLeftOut()
	{
		for (String name : new String[]{"Crystal bow (inactive)", "Bow of Faerdhinen (inactive)", "Crystal bow (basic)",
			"Crystal bow (attuned)", "Crystal bow (perfected)"})
		{
			assertFalse(name, WornSets.crystalBow(name));
		}
	}

	@Test
	public void otherItemsAreNotCrystalBows()
	{
		for (String bow : new String[]{"Crystal bow", "Bow of Faerdhinen", "Bow of Faerdhinen (c)"})
		{
			for (String name : lookalikes(bow))
			{
				assertFalse(name, WornSets.crystalBow(name));
			}
		}
		for (String name : new String[]{null, "", "Bow", "Crystal body", "Bow of Faerdhinen(c)", "Bow of Faerdhinen (e)"})
		{
			assertFalse(name, WornSets.crystalBow(name));
		}
	}

	@Test
	public void amuletOfEachElement()
	{
		assertEquals("air", WornSets.amuletElement(Collections.singletonList("Amulet of air")));
		assertEquals("water", WornSets.amuletElement(Collections.singletonList("Amulet of water")));
		assertEquals("earth", WornSets.amuletElement(Collections.singletonList("Amulet of earth")));
		assertEquals("fire", WornSets.amuletElement(Collections.singletonList("Amulet of fire")));
		assertEquals("all", WornSets.amuletElement(Collections.singletonList("Elemental amulet")));
		assertEquals("earth", WornSets.amuletElement(Arrays.asList("Ahrim's hood", null, "Amulet of earth", "")));
	}

	@Test
	public void otherItemsHaveNoElement()
	{
		for (String amulet : new String[]{"Amulet of air", "Amulet of water", "Amulet of earth", "Amulet of fire",
			"Elemental amulet"})
		{
			assertNull(amulet, WornSets.amuletElement(lookalikes(amulet)));
		}
		assertNull(WornSets.amuletElement(Arrays.asList("Amulet of the Damned", "Amulet of the Damned (full)",
			"Amulet of avarice", "Salve amulet", "Berserker necklace", "Amulet of", "Elemental", "air", "all", "")));
	}

	@Test
	public void capitalsMakeNoDifference()
	{
		assertAnyCapitals(WornSets::obsidianArmour, OBSIDIAN);
		assertAnyCapitals(WornSets::berserkerNecklace, "Berserker necklace");
		assertAnyCapitals(WornSets::berserkerNecklace, "Berserker necklace (or)");
		assertAnyCapitals(WornSets::ahrimsWithTheDamned, AHRIMS_AND_AMULET);
		assertAnyCapitals(WornSets::ahrimsWithTheDamned, "Ahrim's hood 25", "Ahrim's robetop 50", "Ahrim's robeskirt 75",
			"Ahrim's staff 100", "Amulet of the damned (Full)");

		assertCrystal(5, 2.5, "crystal helm");
		assertCrystal(10, 5, "CRYSTAL LEGS");
		assertCrystal(15, 7.5, "Crystal Body");
		assertCrystal(0, 0, "CRYSTAL BODY (INACTIVE)");
		assertTrue(WornSets.crystalBow("CRYSTAL BOW"));
		assertTrue(WornSets.crystalBow("BOW OF FAERDHINEN"));
		assertTrue(WornSets.crystalBow("bow of faerdhinen (C)"));
		assertFalse(WornSets.crystalBow("CRYSTAL BOW (INACTIVE)"));

		// the answer is always in small letters
		assertEquals("air", WornSets.amuletElement(Collections.singletonList("AMULET OF AIR")));
		assertEquals("fire", WornSets.amuletElement(Collections.singletonList("Amulet of Fire")));
		assertEquals("all", WornSets.amuletElement(Collections.singletonList("elemental Amulet")));
	}

	@Test
	public void languageOfTheComputerMakesNoDifference()
	{
		// in Turkish, the small letter of "I" is not "i"
		Locale before = Locale.getDefault();
		Locale.setDefault(Locale.forLanguageTag("tr-TR"));
		try
		{
			capitalsMakeNoDifference();
		}
		finally
		{
			Locale.setDefault(before);
		}
	}

	@Test
	public void nothingWorn()
	{
		List<String> empty = Collections.emptyList();
		List<String> blanks = Arrays.asList(null, null, "");
		for (Collection<String> worn : Arrays.asList(null, empty, blanks))
		{
			assertFalse(WornSets.obsidianArmour(worn));
			assertFalse(WornSets.berserkerNecklace(worn));
			assertFalse(WornSets.ahrimsWithTheDamned(worn));
			assertNull(WornSets.amuletElement(worn));
		}
	}

	/** True for the whole set only: not with a piece off, nor with a similar name or another piece again in its place. */
	private static void assertNeedsEveryPiece(Predicate<Collection<String>> set, String... pieces)
	{
		List<String> whole = new ArrayList<>(Arrays.asList(pieces));
		assertTrue(set.test(whole));
		assertTrue(set.test(new HashSet<>(whole)));
		whole.add(0, null);
		assertTrue(set.test(whole));

		for (int i = 0; i < pieces.length; i++)
		{
			assertFalse("without " + pieces[i], set.test(without(pieces, i)));
			assertFalse("without " + pieces[i], set.test(with(pieces, i, null)));
			assertFalse("without " + pieces[i], set.test(with(pieces, i, pieces[(i + 1) % pieces.length])));
			for (String name : lookalikes(pieces[i]))
			{
				assertFalse(name, set.test(with(pieces, i, name)));
			}
		}
	}

	private static void assertAnyCapitals(Predicate<Collection<String>> set, String... pieces)
	{
		List<String> upper = new ArrayList<>();
		List<String> lower = new ArrayList<>();
		for (String piece : pieces)
		{
			upper.add(piece.toUpperCase(Locale.ROOT));
			lower.add(piece.toLowerCase(Locale.ROOT));
		}
		assertTrue(set.test(Arrays.asList(pieces)));
		assertTrue(upper.toString(), set.test(upper));
		assertTrue(lower.toString(), set.test(lower));
	}

	/** The next attack a tick sooner: 33% after one hit that lands, 1 - 0.67 x 0.67 = 55.11% after both. */
	@Test
	public void theBloodMoonArmour()
	{
		assertEquals(0, WornSets.bloodMoonTicks(0), 0);
		assertEquals(0.5511, WornSets.bloodMoonTicks(1), 1e-12);
		// a chance of a half: the first lands alone in a quarter of the attacks, and both do in another
		assertEquals(0.25 * 0.33 + 0.25 * 0.5511, WornSets.bloodMoonTicks(0.5), 1e-12);
	}

	/** By the autocast setting: Ice Rush, Burst, Blitz and Barrage; Ghostly, Skeletal and Undead Grasp; no other. */
	@Test
	public void theBlueMoonArmour()
	{
		List<Integer> ice = Arrays.asList(34, 38, 42, 46);
		List<Integer> grasp = Arrays.asList(56, 57, 58);
		for (int spell = 0; spell < 70; spell++)
		{
			assertEquals("" + spell, ice.contains(spell) ? 0.2 : grasp.contains(spell) ? 0.5 : 0, WornSets.blueMoonAttacks(spell), 0);
		}
	}

	/** One step is 5% accuracy and 2.5% damage. */
	private static void assertCrystal(double accuracy, double damage, String item)
	{
		int steps = WornSets.crystalSteps(item);
		assertEquals(item, accuracy, 5 * steps, 0);
		assertEquals(item, damage, 2.5 * steps, 0);
	}

	private static List<String> without(String[] pieces, int index)
	{
		List<String> worn = new ArrayList<>(Arrays.asList(pieces));
		worn.remove(index);
		return worn;
	}

	/** The pieces, with another item in the place of one of them. */
	private static List<String> with(String[] pieces, int index, String other)
	{
		List<String> worn = new ArrayList<>(Arrays.asList(pieces));
		worn.set(index, other);
		return worn;
	}

	/** Names a letter, a space or a word away from this one, none of which counts. */
	private static List<String> lookalikes(String name)
	{
		return Arrays.asList(
			name + "s",
			name + " ",
			" " + name,
			name.substring(1),
			name.substring(0, name.length() - 1),
			name.replace(" ", ""),
			name.replace(' ', '-'),
			"Broken " + name,
			name + " (basic)",
			name + " (inactive)",
			name + " 0");
	}
}
