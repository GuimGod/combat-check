/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** An attack is written here as two names: the weapon, and what it shoots or null. */
public class VampyresTest
{
	/** Not silver: it is held where what counts is the ammunition. */
	private static final String CROSSBOW = "Rune crossbow";

	/** OSRS Wiki, Silver weaponry: what harms every tier. */
	private static final List<String[]> EVERY_TIER = held(
		"Ivandis flail", "Blisterwood sickle", "Blisterwood sickle (e)", "Blisterwood flail", "Hallowed flail", "Sunspear",
		"Blisterwood stake");

	/** OSRS Wiki, Silver weaponry and Rod of Ivandis: it harms only tiers 1 and 2. */
	private static final List<String[]> ROD_OF_IVANDIS = held(
		"Rod of Ivandis (10)", "Rod of Ivandis (9)", "Rod of Ivandis (8)", "Rod of Ivandis (7)", "Rod of Ivandis (6)",
		"Rod of Ivandis (5)", "Rod of Ivandis (4)", "Rod of Ivandis (3)", "Rod of Ivandis (2)", "Rod of Ivandis (1)");

	/** OSRS Wiki, Silver weaponry: what else harms only tiers 1 and 2. */
	private static final List<String[]> OTHER_SILVER = held(
		"Blessed axe",
		"Silver sickle", "Silver sickle (b)", "Emerald sickle (b)", "Enchanted emerald sickle (b)", "Ruby sickle (b)",
		"Enchanted ruby sickle (b)", "Diamond sickle (b)", "Enchanted diamond sickle (b)",
		"Silverlight", "Darklight", "Arclight", "Arclight (inactive)", "Emberlight",
		"Wolfbane");

	/** Both of the above. */
	private static final List<String[]> TIERS_1_AND_2 = new ArrayList<>();

	/** Any other attack, with names that look like a silver one, and the bare hand. */
	private static final List<String[]> NOT_SILVER = held(
		"Abyssal whip", "Dragon spear", "Blue moon spear", "Zamorakian spear", "Zamorakian hasta", "Leaf-bladed sword",
		"Burning claws", "Scorching bow", "Rod of Ivandis (0)", "Rod of Ivandis (11)", "Broken silverlight",
		"Sunspear handle", "Silver bolts", CROSSBOW, "");

	static
	{
		OTHER_SILVER.addAll(shot("Silver bolts", "Silver bolts (p)", "Silver bolts (p+)", "Silver bolts (p++)"));
		TIERS_1_AND_2.addAll(ROD_OF_IVANDIS);
		TIERS_1_AND_2.addAll(OTHER_SILVER);
		NOT_SILVER.addAll(shot("Broad bolts", "Amethyst broad bolts", "Broad arrows", "Broken silver bolts", "Silver", ""));
		NOT_SILVER.add(new String[]{null, null});
	}

	@Test
	public void silverWeaponry()
	{
		for (String[] attack : EVERY_TIER)
		{
			assertTrue(text(attack), Vampyres.silver(attack[0], attack[1]));
		}
		for (String[] attack : TIERS_1_AND_2)
		{
			assertTrue(text(attack), Vampyres.silver(attack[0], attack[1]));
		}
		for (String[] attack : NOT_SILVER)
		{
			assertFalse(text(attack), Vampyres.silver(attack[0], attack[1]));
		}
	}

	@Test
	public void silverBoltsCountOnlyWhenShot()
	{
		assertTrue(Vampyres.silver(CROSSBOW, "Silver bolts"));
		assertFalse(Vampyres.silver(CROSSBOW, "Broad bolts"));
		assertFalse(Vampyres.silver(CROSSBOW, null));
		assertFalse(Vampyres.silver("Silver bolts", null));
	}

	@Test
	public void anyWeaponHarmsTier1()
	{
		assertHarms(1, false, EVERY_TIER, true);
		assertHarms(1, false, TIERS_1_AND_2, true);
		assertHarms(1, false, NOT_SILVER, true);
		assertHarms(1, true, EVERY_TIER, true);
		assertHarms(1, true, TIERS_1_AND_2, true);
		assertHarms(1, true, NOT_SILVER, true);
	}

	@Test
	public void onlySilverHarmsTier2()
	{
		assertHarms(2, false, EVERY_TIER, true);
		assertHarms(2, false, TIERS_1_AND_2, true);
		assertHarms(2, false, NOT_SILVER, false);
	}

	@Test
	public void withTheAidAnyWeaponHarmsTier2()
	{
		assertHarms(2, true, EVERY_TIER, true);
		assertHarms(2, true, TIERS_1_AND_2, true);
		assertHarms(2, true, NOT_SILVER, true);
	}

	@Test
	public void onlySevenWeaponsHarmTier3AndTheAidOpensNoOther()
	{
		assertHarms(3, false, EVERY_TIER, true);
		assertHarms(3, false, TIERS_1_AND_2, false);
		assertHarms(3, false, NOT_SILVER, false);
		assertHarms(3, true, EVERY_TIER, true);
		assertHarms(3, true, TIERS_1_AND_2, false);
		assertHarms(3, true, NOT_SILVER, false);
	}

	@Test
	public void onlyWhatHarmsTier2ThanksToTheAidIsHalved()
	{
		for (int tier = 1; tier <= 3; tier++)
		{
			assertHalved(tier, false, EVERY_TIER, false);
			assertHalved(tier, false, TIERS_1_AND_2, false);
			assertHalved(tier, false, NOT_SILVER, false);
			assertHalved(tier, true, EVERY_TIER, false);
			assertHalved(tier, true, TIERS_1_AND_2, false);
			assertHalved(tier, true, NOT_SILVER, tier == 2);
		}
	}

	/** OSRS Wiki, the page of each weapon. On tier 1 no 10% for silver weaponry comes on top. */
	@Test
	public void theSevenWeaponsAddTheirDamageOnEveryTier()
	{
		for (int tier = 1; tier <= 3; tier++)
		{
			assertEquals(20, Vampyres.damageBonus(tier, "Ivandis flail", null));
			assertEquals(15, Vampyres.damageBonus(tier, "Blisterwood sickle", null));
			assertEquals(15, Vampyres.damageBonus(tier, "Blisterwood sickle (e)", null));
			assertEquals(25, Vampyres.damageBonus(tier, "Blisterwood flail", null));
			assertEquals(25, Vampyres.damageBonus(tier, "Hallowed flail", null));
			assertEquals(25, Vampyres.damageBonus(tier, "Blisterwood stake", null));
			assertEquals(50, Vampyres.damageBonus(tier, "Sunspear", null));
			assertEquals(50, Vampyres.damageBonus(tier, "SUNSPEAR", null));
			assertEquals(50, Vampyres.damageBonus(tier, "sunspear", null));
		}
	}

	/** OSRS Wiki, Rod of Ivandis and Vampyrebane weapons. Tier 3 is not harmed by it. */
	@Test
	public void theRodOfIvandisAddsDamageOnTiers1And2()
	{
		assertDamageBonus(1, ROD_OF_IVANDIS, 10);
		assertDamageBonus(2, ROD_OF_IVANDIS, 10);
		assertDamageBonus(3, ROD_OF_IVANDIS, 0);
	}

	@Test
	public void otherSilverWeaponryAddsDamageOnTier1Only()
	{
		assertDamageBonus(1, OTHER_SILVER, 10);
		assertDamageBonus(2, OTHER_SILVER, 0);
		assertDamageBonus(3, OTHER_SILVER, 0);
	}

	@Test
	public void whatIsNotSilverAddsNoDamage()
	{
		assertDamageBonus(1, NOT_SILVER, 0);
		assertDamageBonus(2, NOT_SILVER, 0);
		assertDamageBonus(3, NOT_SILVER, 0);
	}

	/** OSRS Wiki, the page of each weapon. */
	@Test
	public void accuracyOfTheSevenWeapons()
	{
		assertEquals(0, Vampyres.accuracyBonus("Ivandis flail"));
		assertEquals(5, Vampyres.accuracyBonus("Blisterwood sickle"));
		assertEquals(5, Vampyres.accuracyBonus("Blisterwood sickle (e)"));
		assertEquals(5, Vampyres.accuracyBonus("Blisterwood flail"));
		assertEquals(25, Vampyres.accuracyBonus("Hallowed flail"));
		assertEquals(25, Vampyres.accuracyBonus("Blisterwood stake"));
		assertEquals(25, Vampyres.accuracyBonus("Sunspear"));
		assertEquals(25, Vampyres.accuracyBonus("SUNSPEAR"));
		assertEquals(25, Vampyres.accuracyBonus("sunspear"));
	}

	@Test
	public void noOtherWeaponAddsAccuracy()
	{
		for (String[] attack : TIERS_1_AND_2)
		{
			assertEquals(text(attack), 0, Vampyres.accuracyBonus(attack[0]));
		}
		for (String[] attack : NOT_SILVER)
		{
			assertEquals(text(attack), 0, Vampyres.accuracyBonus(attack[0]));
		}
	}

	/** OSRS Wiki, Efaritay's aid: only for a weapon that can normally harm the tier. */
	@Test
	public void theAidAddsDamageToWhatHarmsTheTierWithoutIt()
	{
		assertAidDamageBonus(1, EVERY_TIER, 10);
		assertAidDamageBonus(1, TIERS_1_AND_2, 10);
		assertAidDamageBonus(1, NOT_SILVER, 10);

		assertAidDamageBonus(2, EVERY_TIER, 10);
		assertAidDamageBonus(2, TIERS_1_AND_2, 10);
		assertAidDamageBonus(2, NOT_SILVER, 0);

		assertAidDamageBonus(3, EVERY_TIER, 10);
		assertAidDamageBonus(3, TIERS_1_AND_2, 0);
		assertAidDamageBonus(3, NOT_SILVER, 0);
	}

	/** OSRS Wiki, Efaritay's aid. */
	@Test
	public void theAidAddsAccuracyToSilverWeaponryOnly()
	{
		for (String[] attack : EVERY_TIER)
		{
			assertEquals(text(attack), 15, Vampyres.aidAccuracyBonus(attack[0], attack[1]));
		}
		for (String[] attack : TIERS_1_AND_2)
		{
			assertEquals(text(attack), 15, Vampyres.aidAccuracyBonus(attack[0], attack[1]));
		}
		for (String[] attack : NOT_SILVER)
		{
			assertEquals(text(attack), 0, Vampyres.aidAccuracyBonus(attack[0], attack[1]));
		}
	}

	@Test
	public void aBareHandIsAWeaponThatIsNotSilver()
	{
		assertFalse(Vampyres.silver(null, null));
		assertTrue(Vampyres.harms(1, null, null, false));
		assertFalse(Vampyres.harms(2, null, null, false));
		assertTrue(Vampyres.harms(2, null, null, true));
		assertTrue(Vampyres.halved(2, null, null, true));
		assertFalse(Vampyres.harms(3, null, null, true));
		assertEquals(0, Vampyres.damageBonus(1, null, null));
		assertEquals(0, Vampyres.accuracyBonus(null));
		assertEquals(10, Vampyres.aidDamageBonus(1, null, null));
		assertEquals(0, Vampyres.aidDamageBonus(2, null, null));
		assertEquals(0, Vampyres.aidAccuracyBonus(null, null));
	}

	/** In Turkish the small letter of I has no dot: there, SILVERLIGHT in small letters does not give silverlight. */
	@Test
	public void theLanguageOfTheComputerDoesNotMatter()
	{
		Locale before = Locale.getDefault();
		Locale.setDefault(Locale.forLanguageTag("tr-TR"));
		try
		{
			assertTrue(Vampyres.silver("SILVERLIGHT", null));
			assertTrue(Vampyres.silver("ROD OF IVANDIS (10)", null));
			assertTrue(Vampyres.silver(CROSSBOW, "SILVER BOLTS (P++)"));
			assertTrue(Vampyres.harms(3, "IVANDIS FLAIL", null, false));
			assertEquals(15, Vampyres.damageBonus(3, "BLISTERWOOD SICKLE (E)", null));
			assertEquals(5, Vampyres.accuracyBonus("BLISTERWOOD SICKLE (E)"));
		}
		finally
		{
			Locale.setDefault(before);
		}
	}

	private static void assertHarms(int tier, boolean efaritaysAid, List<String[]> attacks, boolean expected)
	{
		for (String[] attack : attacks)
		{
			assertEquals(text(attack), expected, Vampyres.harms(tier, attack[0], attack[1], efaritaysAid));
		}
	}

	private static void assertHalved(int tier, boolean efaritaysAid, List<String[]> attacks, boolean expected)
	{
		for (String[] attack : attacks)
		{
			assertEquals(text(attack), expected, Vampyres.halved(tier, attack[0], attack[1], efaritaysAid));
		}
	}

	private static void assertDamageBonus(int tier, List<String[]> attacks, int expected)
	{
		for (String[] attack : attacks)
		{
			assertEquals(text(attack), expected, Vampyres.damageBonus(tier, attack[0], attack[1]));
		}
	}

	private static void assertAidDamageBonus(int tier, List<String[]> attacks, int expected)
	{
		for (String[] attack : attacks)
		{
			assertEquals(text(attack), expected, Vampyres.aidDamageBonus(tier, attack[0], attack[1]));
		}
	}

	/** An attack with each weapon, which shoots nothing. */
	private static List<String[]> held(String... weapons)
	{
		List<String[]> attacks = new ArrayList<>();
		for (String weapon : weapons)
		{
			for (String spelling : spellings(weapon))
			{
				attacks.add(new String[]{spelling, null});
			}
		}
		return attacks;
	}

	/** An attack with each ammunition, shot from the same crossbow. */
	private static List<String[]> shot(String... ammunition)
	{
		List<String[]> attacks = new ArrayList<>();
		for (String name : ammunition)
		{
			for (String spelling : spellings(name))
			{
				attacks.add(new String[]{CROSSBOW, spelling});
			}
		}
		return attacks;
	}

	/** The name as the game writes it, and in other capitals. */
	private static List<String> spellings(String name)
	{
		return List.of(name, name.toUpperCase(Locale.ROOT), name.toLowerCase(Locale.ROOT));
	}

	private static String text(String[] attack)
	{
		return attack[0] + " shooting " + attack[1];
	}
}
