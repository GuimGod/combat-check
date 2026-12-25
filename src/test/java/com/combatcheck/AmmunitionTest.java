/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AmmunitionTest
{
	// Arrows of a metal: the clean one, (p), (p+), (p++), the fire arrow not lit and lit, the Seeking arrow
	private static final int[] BRONZE_ARROWS = {882, 883, 5616, 5622, 598, 942, 33553};
	private static final int[] IRON_ARROWS = {884, 885, 5617, 5623, 2532, 2533, 33559};
	private static final int[] STEEL_ARROWS = {886, 887, 5618, 5624, 2534, 2535, 33565};
	private static final int[] MITHRIL_ARROWS = {888, 889, 5619, 5625, 2536, 2537, 33571};
	private static final int[] ADAMANT_ARROWS = {890, 891, 5620, 5626, 2538, 2539, 33577};
	private static final int[] RUNE_ARROWS = {892, 893, 5621, 5627, 2540, 2541, 33583};
	private static final int[] AMETHYST_ARROWS = {21326, 21332, 21334, 21336, 21328, 21330, 33589};
	private static final int[] DRAGON_ARROWS = {11212, 11227, 11228, 11229, 11217, 11222, 33595};
	private static final int[] ICE_ARROWS = {78};
	private static final int[] BROAD_ARROWS = {4160, 33601}; // and the Seeking ones
	private static final int[] CASTLE_WARS_ARROW = {30694};

	private static final int[] UP_TO_IRON_ARROWS = join(BRONZE_ARROWS, IRON_ARROWS);
	private static final int[] UP_TO_STEEL_ARROWS = join(UP_TO_IRON_ARROWS, STEEL_ARROWS);
	private static final int[] UP_TO_MITHRIL_ARROWS = join(UP_TO_STEEL_ARROWS, MITHRIL_ARROWS);
	private static final int[] UP_TO_ADAMANT_ARROWS = join(UP_TO_MITHRIL_ARROWS, ADAMANT_ARROWS);
	private static final int[] UP_TO_RUNE_ARROWS = join(UP_TO_ADAMANT_ARROWS, RUNE_ARROWS, ICE_ARROWS);
	private static final int[] UP_TO_AMETHYST_ARROWS = join(UP_TO_RUNE_ARROWS, AMETHYST_ARROWS, BROAD_ARROWS);
	private static final int[] UP_TO_DRAGON_ARROWS = join(UP_TO_AMETHYST_ARROWS, DRAGON_ARROWS, CASTLE_WARS_ARROW);

	private static final int[] OGRE_ARROW = {2866};
	// Bronze, iron, steel, black ("Black brutal": below mithril), mithril
	private static final int[] BRUTAL_UP_TO_MITHRIL = {4773, 4778, 4783, 4788, 4793};
	private static final int[] BRUTAL_ABOVE_MITHRIL = {4798, 4803}; // adamant, rune
	private static final int[] TRAINING_ARROWS = {9706};
	private static final int[] ATLATL_DART = {28991};

	// Bolts of a metal: the clean one, (p), (p+), (p++)
	private static final int[] BRONZE_BOLTS = {877, 878, 6061, 6062};
	private static final int[] BLURITE_BOLTS = {9139, 9286, 9293, 9300};
	private static final int[] IRON_BOLTS = {9140, 9287, 9294, 9301};
	private static final int[] STEEL_BOLTS = {9141, 9288, 9295, 9302};
	private static final int[] MITHRIL_BOLTS = {9142, 9289, 9296, 9303};
	private static final int[] ADAMANT_BOLTS = {9143, 9290, 9297, 9304};
	private static final int[] RUNITE_BOLTS = {9144, 9291, 9298, 9305};
	private static final int[] DRAGON_BOLTS = {21905, 21924, 21926, 21928};
	private static final int[] SILVER_BOLTS = {9145, 9292, 9299, 9306};
	// Bolts with a gem tip: plain, enchanted
	private static final int[] OPAL_BOLTS = {879, 9236};
	private static final int[] JADE_BOLTS = {9335, 9237};
	private static final int[] PEARL_BOLTS = {880, 9238};
	private static final int[] TOPAZ_BOLTS = {9336, 9239};
	private static final int[] SAPPHIRE_BOLTS = {9337, 9240};
	private static final int[] EMERALD_BOLTS = {9338, 9241};
	private static final int[] RUBY_BOLTS = {9339, 9242};
	private static final int[] DIAMOND_BOLTS = {9340, 9243};
	private static final int[] DRAGONSTONE_BOLTS = {9341, 9244};
	private static final int[] ONYX_BOLTS = {9342, 9245};
	private static final int[] DRAGON_BOLTS_WITH_A_GEM =
	{
		21955, 21932, // opal
		21957, 21934, // jade
		21959, 21936, // pearl
		21961, 21938, // topaz
		21963, 21940, // sapphire
		21965, 21942, // emerald
		21967, 21944, // ruby
		21969, 21946, // diamond
		21971, 21948, // dragonstone
		21973, 21950, // onyx
	};
	private static final int[] BARBED_BOLTS = {881};
	private static final int[] BROAD_BOLTS = {11875, 21316}; // and the amethyst ones
	private static final int[] CASTLE_WARS_BOLTS = {30696};

	private static final int[] UP_TO_BRONZE_BOLTS = join(BRONZE_BOLTS, OPAL_BOLTS, BARBED_BOLTS);
	private static final int[] UP_TO_BLURITE_BOLTS = join(UP_TO_BRONZE_BOLTS, BLURITE_BOLTS, JADE_BOLTS);
	private static final int[] UP_TO_IRON_BOLTS = join(UP_TO_BLURITE_BOLTS, IRON_BOLTS, PEARL_BOLTS, SILVER_BOLTS);
	private static final int[] UP_TO_STEEL_BOLTS = join(UP_TO_IRON_BOLTS, STEEL_BOLTS, TOPAZ_BOLTS);
	private static final int[] UP_TO_MITHRIL_BOLTS = join(UP_TO_STEEL_BOLTS, MITHRIL_BOLTS, SAPPHIRE_BOLTS, EMERALD_BOLTS);
	private static final int[] UP_TO_ADAMANT_BOLTS = join(UP_TO_MITHRIL_BOLTS, ADAMANT_BOLTS, RUBY_BOLTS, DIAMOND_BOLTS);
	private static final int[] UP_TO_RUNITE_BOLTS =
		join(UP_TO_ADAMANT_BOLTS, RUNITE_BOLTS, DRAGONSTONE_BOLTS, ONYX_BOLTS, BROAD_BOLTS);
	private static final int[] UP_TO_DRAGON_BOLTS =
		join(UP_TO_RUNITE_BOLTS, DRAGON_BOLTS, DRAGON_BOLTS_WITH_A_GEM, CASTLE_WARS_BOLTS);

	private static final int[] BONE_BOLTS = {8882};
	private static final int[] KEBBIT_BOLTS = {10158, 10159}; // and the long ones
	private static final int[] ANTLER_BOLTS = {28872, 28878}; // sunlight, moonlight
	private static final int[] BOLT_RACK = {4740};
	private static final int[] ASCENSION_BOLTS = {34684, 34690, 34696, 34702, 34708}; // plain, diamond, (e), onyx, (e)
	// The clean one, (p), (p+), (p++)
	private static final int[] JAVELINS =
	{
		825, 831, 5642, 5648, // bronze
		826, 832, 5643, 5649, // iron
		827, 833, 5644, 5650, // steel
		828, 834, 5645, 5651, // mithril
		829, 835, 5646, 5652, // adamant
		830, 836, 5647, 5653, // rune
		21318, 21320, 21322, 21324, // amethyst
		19484, 19486, 19488, 19490, // dragon
	};
	private static final int[] SILVTHRILL_JAVELIN = {33801};

	private static final int[] GUAM_TAR = {10142};
	private static final int[] MARRENTILL_TAR = {10143};
	private static final int[] TARROMIN_TAR = {10144};
	private static final int[] HARRALANDER_TAR = {10145};
	private static final int[] IRIT_TAR = {28837};

	private static final int[] NO_AMMUNITION = {};
	private static final int[] AMMUNITION = join(UP_TO_DRAGON_ARROWS, OGRE_ARROW, BRUTAL_UP_TO_MITHRIL,
		BRUTAL_ABOVE_MITHRIL, TRAINING_ARROWS, ATLATL_DART, UP_TO_DRAGON_BOLTS, BONE_BOLTS, KEBBIT_BOLTS, ANTLER_BOLTS,
		BOLT_RACK, ASCENSION_BOLTS, JAVELINS, SILVTHRILL_JAVELIN, GUAM_TAR, MARRENTILL_TAR, TARROMIN_TAR, HARRALANDER_TAR,
		IRIT_TAR);

	// Shortbow, Longbow, Cursed goblin bow, Rain bow, Painted shortbow
	private static final int[] PLAIN_BOWS = {841, 839, 11708, 23357, 34772};
	// Shortbow, longbow, Signed oak bow
	private static final int[] OAK_BOWS = {843, 845, 4236};
	// Shortbow, longbow, comp bow
	private static final int[] WILLOW_BOWS = {849, 847, 10280};
	// Shortbow, longbow
	private static final int[] MAPLE_BOWS = {853, 851};
	// Shortbow, longbow, comp bow
	private static final int[] YEW_BOWS = {857, 855, 10282};
	// Shortbow, shortbow (i), longbow, comp bow, Seercull, Bone shortbow
	private static final int[] MAGIC_BOWS = {861, 12788, 859, 10284, 6724, 28794};
	private static final int[] DRAGON_ARROW_BOWS =
	{
		11235, 12765, 12766, 12767, 12768, // Dark bow, and painted
		27853, // Dark bow (bh)
		12424, // 3rd Age bow
		29591, // Scorching bow
		27610, 27612, // Venator bow, charged and uncharged
		20997, // Twisted bow
		33245, // Nature's recurve
	};
	private static final int[] MAGIC_OR_STRONGER = join(MAGIC_BOWS, DRAGON_ARROW_BOWS);
	private static final int[] YEW_OR_STRONGER = join(YEW_BOWS, MAGIC_OR_STRONGER);
	private static final int[] MAPLE_OR_STRONGER = join(MAPLE_BOWS, YEW_OR_STRONGER);
	private static final int[] WILLOW_OR_STRONGER = join(WILLOW_BOWS, MAPLE_OR_STRONGER);
	private static final int[] OAK_OR_STRONGER = join(OAK_BOWS, WILLOW_OR_STRONGER);
	private static final int[] STANDARD_BOWS = join(PLAIN_BOWS, OAK_OR_STRONGER);

	private static final int[] OGRE_BOW = {2883};
	private static final int[] COMP_OGRE_BOW = {4827};
	private static final int[] TRAINING_SHORTBOW = {9705};
	private static final int[] ECLIPSE_ATLATL = {29000};

	// Crossbow, Phoenix crossbow, Bronze crossbow
	private static final int[] BRONZE_CROSSBOWS = {837, 767, 9174};
	private static final int[] BLURITE_CROSSBOW = {9176};
	private static final int[] IRON_CROSSBOW = {9177};
	private static final int[] STEEL_CROSSBOW = {9179};
	private static final int[] MITHRIL_CROSSBOW = {9181};
	private static final int[] ADAMANT_CROSSBOW = {9183};
	private static final int[] RUNE_CROSSBOW = {9185};
	// Dragon crossbow, Dragon hunter crossbow, Armadyl crossbow, Zaryte crossbow, King's barrage
	private static final int[] DRAGON_BOLT_CROSSBOWS = {21902, 21012, 11785, 26374, 33251};
	private static final int[] RUNE_OR_BETTER = join(RUNE_CROSSBOW, DRAGON_BOLT_CROSSBOWS);
	private static final int[] ADAMANT_OR_BETTER = join(ADAMANT_CROSSBOW, RUNE_OR_BETTER);
	private static final int[] MITHRIL_OR_BETTER = join(MITHRIL_CROSSBOW, ADAMANT_OR_BETTER);
	private static final int[] STEEL_OR_BETTER = join(STEEL_CROSSBOW, MITHRIL_OR_BETTER);
	private static final int[] IRON_OR_BETTER = join(IRON_CROSSBOW, STEEL_OR_BETTER);
	private static final int[] BLURITE_OR_BETTER = join(BLURITE_CROSSBOW, IRON_OR_BETTER);
	private static final int[] STANDARD_CROSSBOWS = join(BRONZE_CROSSBOWS, BLURITE_OR_BETTER);

	private static final int[] DORGESHUUN_CROSSBOW = {8880};
	private static final int[] HUNTERS_CROSSBOW = {10156};
	private static final int[] HUNTERS_SUNLIGHT_CROSSBOW = {28869};
	private static final int[] KARILS_CROSSBOW = {4734, 4934, 4935, 4936, 4937, 4938}; // new, worn down, broken
	private static final int[] ASCENSION_CROSSBOWS = {34681};
	private static final int[] BALLISTAS = {19478, 19481}; // light, heavy
	private static final int[] SILVTHRILL_BALLISTA = {33800};

	private static final int[] SWAMP_LIZARD = {10149};
	private static final int[] ORANGE_SALAMANDER = {10146};
	private static final int[] RED_SALAMANDER = {10147};
	private static final int[] BLACK_SALAMANDER = {10148};
	private static final int[] TECU_SALAMANDER = {28834};

	private static final int[] BOWS_WITHOUT_ARROWS =
	{
		22333, // Starter bow
		22547, 22550, // Craw's bow
		27652, 27655, // Webweaver bow
		23983, 23985, 24123, // Crystal bow
		25862, 25865, 25867, // Bow of Faerdhinen, and (c)
		23901, 23902, 23903, 23855, 23856, 23857, // The bows of the Gauntlet
	};
	private static final int[] BLOWPIPES =
	{
		12924, 12926, // Toxic blowpipe
		31585, 31583, // Rosewood blowpipe
		31577, 31575, // Camphor blowpipe
		31581, 31579, // Ironwood blowpipe
		30373, 30374, // Drygore blowpipe
	};
	private static final int[] TONALZTICS_OF_RALOS = {28919, 28922};

	private static final int[] WEAPONS = join(STANDARD_BOWS, OGRE_BOW, COMP_OGRE_BOW, TRAINING_SHORTBOW, ECLIPSE_ATLATL,
		STANDARD_CROSSBOWS, DORGESHUUN_CROSSBOW, HUNTERS_CROSSBOW, HUNTERS_SUNLIGHT_CROSSBOW, KARILS_CROSSBOW,
		ASCENSION_CROSSBOWS, BALLISTAS, SILVTHRILL_BALLISTA, SWAMP_LIZARD, ORANGE_SALAMANDER, RED_SALAMANDER,
		BLACK_SALAMANDER, TECU_SALAMANDER, BOWS_WITHOUT_ARROWS, BLOWPIPES, TONALZTICS_OF_RALOS);

	// What is known

	@Test
	public void everyWeaponIsKnown()
	{
		for (int weapon : WEAPONS)
		{
			assertTrue("weapon " + weapon, Ammunition.knownWeapon(weapon));
		}
	}

	@Test
	public void everyPieceOfAmmunitionIsKnown()
	{
		for (int ammo : AMMUNITION)
		{
			assertTrue("ammunition " + ammo, Ammunition.knownAmmunition(ammo));
		}
	}

	@Test
	public void noOtherIdIsKnown()
	{
		Set<Integer> weapons = setOf(WEAPONS);
		Set<Integer> ammunition = setOf(AMMUNITION);
		for (int id = -1; id <= 40_000; id++)
		{
			assertEquals("weapon " + id, weapons.contains(id), Ammunition.knownWeapon(id));
			assertEquals("ammunition " + id, ammunition.contains(id), Ammunition.knownAmmunition(id));
		}
	}

	@Test
	public void unknownIdsFitNothing()
	{
		for (int unknown : new int[]{Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE})
		{
			assertFalse("weapon " + unknown, Ammunition.knownWeapon(unknown));
			assertFalse("ammunition " + unknown, Ammunition.knownAmmunition(unknown));
			assertFalse("both " + unknown, Ammunition.fits(unknown, unknown));
			for (int ammo : AMMUNITION)
			{
				assertFalse(pair(unknown, ammo), Ammunition.fits(unknown, ammo));
			}
			for (int weapon : WEAPONS)
			{
				assertFalse(pair(weapon, unknown), Ammunition.fits(weapon, unknown));
			}
		}
	}

	// Bows

	@Test
	public void plainBowsFireUpToIronArrows()
	{
		fireOnly(PLAIN_BOWS, UP_TO_IRON_ARROWS);
	}

	@Test
	public void oakBowsFireUpToSteelArrows()
	{
		fireOnly(OAK_BOWS, UP_TO_STEEL_ARROWS);
	}

	@Test
	public void willowBowsFireUpToMithrilArrows()
	{
		fireOnly(WILLOW_BOWS, UP_TO_MITHRIL_ARROWS);
	}

	@Test
	public void mapleBowsFireUpToAdamantArrows()
	{
		fireOnly(MAPLE_BOWS, UP_TO_ADAMANT_ARROWS);
	}

	@Test
	public void yewBowsFireUpToRuneArrows()
	{
		fireOnly(YEW_BOWS, UP_TO_RUNE_ARROWS);
	}

	@Test
	public void magicBowsFireUpToAmethystArrows()
	{
		fireOnly(MAGIC_BOWS, UP_TO_AMETHYST_ARROWS);
	}

	@Test
	public void theStrongestBowsFireUpToDragonArrows()
	{
		fireOnly(DRAGON_ARROW_BOWS, UP_TO_DRAGON_ARROWS);
	}

	@Test
	public void aBowFiresItsStrongestArrowAndNotTheNextOne()
	{
		limit(841, 884, 886); // Shortbow: iron, steel
		limit(843, 886, 888); // Oak shortbow: steel, mithril
		limit(849, 888, 890); // Willow shortbow: mithril, adamant
		limit(853, 890, 892); // Maple shortbow: adamant, rune
		limit(857, 892, 21326); // Yew shortbow: rune, amethyst
		limit(861, 21326, 11212); // Magic shortbow: amethyst, dragon
	}

	@Test
	public void anArrowNeedsTheBowOfItsMetalOrAStrongerOne()
	{
		firedOnlyBy(BRONZE_ARROWS, STANDARD_BOWS);
		firedOnlyBy(IRON_ARROWS, STANDARD_BOWS);
		firedOnlyBy(STEEL_ARROWS, OAK_OR_STRONGER);
		firedOnlyBy(MITHRIL_ARROWS, WILLOW_OR_STRONGER);
		firedOnlyBy(ADAMANT_ARROWS, MAPLE_OR_STRONGER);
		firedOnlyBy(RUNE_ARROWS, YEW_OR_STRONGER);
		firedOnlyBy(AMETHYST_ARROWS, MAGIC_OR_STRONGER);
		firedOnlyBy(DRAGON_ARROWS, DRAGON_ARROW_BOWS);
	}

	@Test
	public void iceArrowsNeedAYewBowOrStronger()
	{
		firedOnlyBy(ICE_ARROWS, YEW_OR_STRONGER);
	}

	@Test
	public void broadArrowsNeedAMagicBowOrStronger()
	{
		firedOnlyBy(BROAD_ARROWS, MAGIC_OR_STRONGER);
	}

	@Test
	public void theCastleWarsArrowNeedsABowThatFiresDragonArrows()
	{
		firedOnlyBy(CASTLE_WARS_ARROW, DRAGON_ARROW_BOWS);
	}

	@Test
	public void poisonedArrowsGoWithTheCleanOnes()
	{
		sameWeapons(882, 883, 5616, 5622); // bronze
		sameWeapons(884, 885, 5617, 5623); // iron
		sameWeapons(886, 887, 5618, 5624); // steel
		sameWeapons(888, 889, 5619, 5625); // mithril
		sameWeapons(890, 891, 5620, 5626); // adamant
		sameWeapons(892, 893, 5621, 5627); // rune
		sameWeapons(21326, 21332, 21334, 21336); // amethyst
		sameWeapons(11212, 11227, 11228, 11229); // dragon
	}

	@Test
	public void fireArrowsGoWithTheirMetalLitOrNot()
	{
		sameWeapons(882, 598, 942); // bronze
		sameWeapons(884, 2532, 2533); // iron
		sameWeapons(886, 2534, 2535); // steel
		sameWeapons(888, 2536, 2537); // mithril
		sameWeapons(890, 2538, 2539); // adamant
		sameWeapons(892, 2540, 2541); // rune
		sameWeapons(21326, 21328, 21330); // amethyst
		sameWeapons(11212, 11217, 11222); // dragon
	}

	@Test
	public void seekingArrowsGoWithTheArrowTheyAreMadeFrom()
	{
		sameWeapons(882, 33553); // bronze
		sameWeapons(884, 33559); // iron
		sameWeapons(886, 33565); // steel
		sameWeapons(888, 33571); // mithril
		sameWeapons(890, 33577); // adamant
		sameWeapons(892, 33583); // rune
		sameWeapons(21326, 33589); // amethyst
		sameWeapons(11212, 33595); // dragon
		sameWeapons(4160, 33601); // broad
	}

	@Test
	public void theOgreBowFiresOgreArrowsAndBrutalArrowsUpToMithril()
	{
		limit(2883, 4793, 4798); // mithril, adamant
		fireOnly(OGRE_BOW, OGRE_ARROW, BRUTAL_UP_TO_MITHRIL);
	}

	@Test
	public void theCompOgreBowFiresOgreArrowsAndEveryBrutalArrow()
	{
		fireOnly(COMP_OGRE_BOW, OGRE_ARROW, BRUTAL_UP_TO_MITHRIL, BRUTAL_ABOVE_MITHRIL);
	}

	@Test
	public void ogreAndBrutalArrowsAreOnlyForTheOgreBows()
	{
		firedOnlyBy(OGRE_ARROW, OGRE_BOW, COMP_OGRE_BOW);
		firedOnlyBy(BRUTAL_UP_TO_MITHRIL, OGRE_BOW, COMP_OGRE_BOW);
		firedOnlyBy(BRUTAL_ABOVE_MITHRIL, COMP_OGRE_BOW);
	}

	@Test
	public void theTrainingShortbowAndTrainingArrowsOnlyGoTogether()
	{
		onlyTogether(TRAINING_SHORTBOW, TRAINING_ARROWS);
	}

	@Test
	public void theEclipseAtlatlAndAtlatlDartsOnlyGoTogether()
	{
		onlyTogether(ECLIPSE_ATLATL, ATLATL_DART);
	}

	// Crossbows and ballistas

	@Test
	public void theWeakestCrossbowsFireBronzeOpalAndBarbedBolts()
	{
		fireOnly(BRONZE_CROSSBOWS, BRONZE_BOLTS, OPAL_BOLTS, BARBED_BOLTS);
	}

	@Test
	public void theBluriteCrossbowFiresUpToBluriteBolts()
	{
		fireOnly(BLURITE_CROSSBOW, UP_TO_BLURITE_BOLTS);
	}

	@Test
	public void theIronCrossbowFiresUpToIronBolts()
	{
		fireOnly(IRON_CROSSBOW, UP_TO_IRON_BOLTS);
	}

	@Test
	public void theSteelCrossbowFiresUpToSteelBolts()
	{
		fireOnly(STEEL_CROSSBOW, UP_TO_STEEL_BOLTS);
	}

	@Test
	public void theMithrilCrossbowFiresUpToMithrilBolts()
	{
		fireOnly(MITHRIL_CROSSBOW, UP_TO_MITHRIL_BOLTS);
	}

	@Test
	public void theAdamantCrossbowFiresUpToAdamantBolts()
	{
		fireOnly(ADAMANT_CROSSBOW, UP_TO_ADAMANT_BOLTS);
	}

	@Test
	public void theRuneCrossbowFiresUpToRuniteBolts()
	{
		fireOnly(RUNE_CROSSBOW, UP_TO_RUNITE_BOLTS);
	}

	@Test
	public void theBestCrossbowsFireUpToDragonBolts()
	{
		fireOnly(DRAGON_BOLT_CROSSBOWS, UP_TO_DRAGON_BOLTS);
	}

	@Test
	public void aCrossbowFiresItsStrongestBoltAndNotTheNextOne()
	{
		limit(837, 877, 9139); // Crossbow: bronze, blurite
		limit(767, 877, 9139); // Phoenix crossbow: bronze, blurite
		limit(9174, 877, 9139); // Bronze crossbow: bronze, blurite
		limit(9176, 9139, 9140); // Blurite crossbow: blurite, iron
		limit(9177, 9140, 9141); // Iron crossbow: iron, steel
		limit(9179, 9141, 9142); // Steel crossbow: steel, mithril
		limit(9181, 9142, 9143); // Mithril crossbow: mithril, adamant
		limit(9183, 9143, 9144); // Adamant crossbow: adamant, runite
		limit(9185, 9144, 21905); // Rune crossbow: runite, dragon
	}

	@Test
	public void aBoltNeedsTheCrossbowOfItsMetalOrABetterOne()
	{
		firedOnlyBy(BRONZE_BOLTS, STANDARD_CROSSBOWS, DORGESHUUN_CROSSBOW);
		firedOnlyBy(BLURITE_BOLTS, BLURITE_OR_BETTER, DORGESHUUN_CROSSBOW);
		firedOnlyBy(IRON_BOLTS, IRON_OR_BETTER, DORGESHUUN_CROSSBOW);
		firedOnlyBy(STEEL_BOLTS, STEEL_OR_BETTER);
		firedOnlyBy(MITHRIL_BOLTS, MITHRIL_OR_BETTER);
		firedOnlyBy(ADAMANT_BOLTS, ADAMANT_OR_BETTER);
		firedOnlyBy(RUNITE_BOLTS, RUNE_OR_BETTER);
		firedOnlyBy(DRAGON_BOLTS, DRAGON_BOLT_CROSSBOWS);
	}

	@Test
	public void aBoltWithAGemTipGoesWithTheMetalUnderTheGem()
	{
		firedOnlyBy(OPAL_BOLTS, STANDARD_CROSSBOWS); // bronze
		firedOnlyBy(JADE_BOLTS, BLURITE_OR_BETTER);
		firedOnlyBy(PEARL_BOLTS, IRON_OR_BETTER);
		firedOnlyBy(TOPAZ_BOLTS, STEEL_OR_BETTER);
		firedOnlyBy(SAPPHIRE_BOLTS, MITHRIL_OR_BETTER);
		firedOnlyBy(EMERALD_BOLTS, MITHRIL_OR_BETTER);
		firedOnlyBy(RUBY_BOLTS, ADAMANT_OR_BETTER);
		firedOnlyBy(DIAMOND_BOLTS, ADAMANT_OR_BETTER);
		firedOnlyBy(DRAGONSTONE_BOLTS, RUNE_OR_BETTER);
		firedOnlyBy(ONYX_BOLTS, RUNE_OR_BETTER);
	}

	@Test
	public void aDragonBoltWithAnyGemIsStillADragonBolt()
	{
		firedOnlyBy(DRAGON_BOLTS_WITH_A_GEM, DRAGON_BOLT_CROSSBOWS);
	}

	@Test
	public void enchantedBoltsGoWithThePlainOnes()
	{
		sameWeapons(879, 9236); // opal
		sameWeapons(9335, 9237); // jade
		sameWeapons(880, 9238); // pearl
		sameWeapons(9336, 9239); // topaz
		sameWeapons(9337, 9240); // sapphire
		sameWeapons(9338, 9241); // emerald
		sameWeapons(9339, 9242); // ruby
		sameWeapons(9340, 9243); // diamond
		sameWeapons(9341, 9244); // dragonstone
		sameWeapons(9342, 9245); // onyx
		sameWeapons(21905, DRAGON_BOLTS_WITH_A_GEM);
		sameWeapons(34684, ASCENSION_BOLTS);
	}

	@Test
	public void poisonedBoltsGoWithTheCleanOnes()
	{
		sameWeapons(877, 878, 6061, 6062); // bronze
		sameWeapons(9139, 9286, 9293, 9300); // blurite
		sameWeapons(9140, 9287, 9294, 9301); // iron
		sameWeapons(9141, 9288, 9295, 9302); // steel
		sameWeapons(9142, 9289, 9296, 9303); // mithril
		sameWeapons(9143, 9290, 9297, 9304); // adamant
		sameWeapons(9144, 9291, 9298, 9305); // runite
		sameWeapons(21905, 21924, 21926, 21928); // dragon
		sameWeapons(9145, 9292, 9299, 9306); // silver
	}

	@Test
	public void barbedBoltsGoWithEveryStandardCrossbowAndTheDorgeshuunOne()
	{
		firedOnlyBy(BARBED_BOLTS, STANDARD_CROSSBOWS, DORGESHUUN_CROSSBOW);
	}

	@Test
	public void silverBoltsNeedAnIronCrossbowOrBetter()
	{
		firedOnlyBy(SILVER_BOLTS, IRON_OR_BETTER);
	}

	@Test
	public void broadBoltsNeedARuneCrossbowOrBetter()
	{
		firedOnlyBy(BROAD_BOLTS, RUNE_OR_BETTER);
	}

	@Test
	public void castleWarsBoltsNeedACrossbowThatFiresDragonBolts()
	{
		firedOnlyBy(CASTLE_WARS_BOLTS, DRAGON_BOLT_CROSSBOWS);
	}

	@Test
	public void theDorgeshuunCrossbowFiresUpToIronBoltsWithBarbedAndBoneBolts()
	{
		limit(8880, 9140, 9141); // iron, steel
		fireOnly(DORGESHUUN_CROSSBOW, BRONZE_BOLTS, BLURITE_BOLTS, IRON_BOLTS, BARBED_BOLTS, BONE_BOLTS);
	}

	@Test
	public void theDorgeshuunCrossbowFiresNoSilverBoltAndNoGemTip()
	{
		for (int ammo : join(SILVER_BOLTS, OPAL_BOLTS, JADE_BOLTS, PEARL_BOLTS))
		{
			assertFalse(pair(8880, ammo), Ammunition.fits(8880, ammo));
		}
	}

	@Test
	public void boneBoltsAreOnlyForTheDorgeshuunCrossbow()
	{
		firedOnlyBy(BONE_BOLTS, DORGESHUUN_CROSSBOW);
	}

	@Test
	public void theHuntersCrossbowAndKebbitBoltsOnlyGoTogether()
	{
		onlyTogether(HUNTERS_CROSSBOW, KEBBIT_BOLTS);
	}

	@Test
	public void theHuntersSunlightCrossbowAndAntlerBoltsOnlyGoTogether()
	{
		onlyTogether(HUNTERS_SUNLIGHT_CROSSBOW, ANTLER_BOLTS);
	}

	@Test
	public void karilsCrossbowInAnyStateAndBoltRacksOnlyGoTogether()
	{
		onlyTogether(KARILS_CROSSBOW, BOLT_RACK);
	}

	@Test
	public void theAscensionCrossbowsAndAscensionBoltsOnlyGoTogether()
	{
		onlyTogether(ASCENSION_CROSSBOWS, ASCENSION_BOLTS);
	}

	@Test
	public void theLightAndHeavyBallistaFireEveryJavelinUpToDragonAndNothingElseDoes()
	{
		onlyTogether(BALLISTAS, JAVELINS);
	}

	@Test
	public void theSilvthrillBallistaAndSilvthrillJavelinsOnlyGoTogether()
	{
		onlyTogether(SILVTHRILL_BALLISTA, SILVTHRILL_JAVELIN);
	}

	// Salamanders

	@Test
	public void eachSalamanderTakesOneTarThatNoOtherTakes()
	{
		onlyTogether(SWAMP_LIZARD, GUAM_TAR);
		onlyTogether(ORANGE_SALAMANDER, MARRENTILL_TAR);
		onlyTogether(RED_SALAMANDER, TARROMIN_TAR);
		onlyTogether(BLACK_SALAMANDER, HARRALANDER_TAR);
		onlyTogether(TECU_SALAMANDER, IRIT_TAR);
	}

	// Weapons that take nothing from the slot

	@Test
	public void bowsThatMakeTheirArrowsOrHaveChargesFireNoAmmunition()
	{
		fireOnly(BOWS_WITHOUT_ARROWS, NO_AMMUNITION);
	}

	@Test
	public void blowpipesFireNoAmmunitionFromTheSlot()
	{
		fireOnly(BLOWPIPES, NO_AMMUNITION);
	}

	@Test
	public void tonalzticsOfRalosFireNoAmmunition()
	{
		fireOnly(TONALZTICS_OF_RALOS, NO_AMMUNITION);
	}

	/** Each of these weapons fires all of this ammunition, and no other. */
	private static void fireOnly(int[] weapons, int[]... ammunition)
	{
		Set<Integer> fired = setOf(ammunition);
		for (int weapon : weapons)
		{
			for (int ammo : AMMUNITION)
			{
				assertEquals(pair(weapon, ammo), fired.contains(ammo), Ammunition.fits(weapon, ammo));
			}
		}
	}

	/** Each piece of this ammunition is fired by all of these weapons, and by no other. */
	private static void firedOnlyBy(int[] ammunition, int[]... weapons)
	{
		Set<Integer> firing = setOf(weapons);
		for (int ammo : ammunition)
		{
			for (int weapon : WEAPONS)
			{
				assertEquals(pair(weapon, ammo), firing.contains(weapon), Ammunition.fits(weapon, ammo));
			}
		}
	}

	private static void onlyTogether(int[] weapons, int[] ammunition)
	{
		fireOnly(weapons, ammunition);
		firedOnlyBy(ammunition, weapons);
	}

	/** The others are fired by the same weapons as the first. */
	private static void sameWeapons(int first, int... others)
	{
		for (int other : others)
		{
			for (int weapon : WEAPONS)
			{
				assertEquals(pair(weapon, other), Ammunition.fits(weapon, first), Ammunition.fits(weapon, other));
			}
		}
	}

	private static void limit(int weapon, int strongest, int next)
	{
		assertTrue(pair(weapon, strongest), Ammunition.fits(weapon, strongest));
		assertFalse(pair(weapon, next), Ammunition.fits(weapon, next));
	}

	private static String pair(int weapon, int ammo)
	{
		return "weapon " + weapon + " with ammunition " + ammo;
	}

	private static int[] join(int[]... groups)
	{
		return Arrays.stream(groups).flatMapToInt(Arrays::stream).toArray();
	}

	private static Set<Integer> setOf(int[]... groups)
	{
		return Arrays.stream(join(groups)).boxed().collect(Collectors.toSet());
	}
}
