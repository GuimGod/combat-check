/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import static java.util.Map.entry;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WeaponKindsTest
{
	/** Of no kind: it is held where what counts is the ammunition. */
	private static final String CROSSBOW = "Rune crossbow";

	/** OSRS Wiki, Demonbane weapons and the page of each one. */
	private static final Map<String, Integer> DEMONBANE = Map.of(
		"Silverlight", 60,
		"Darklight", 60,
		"Arclight", 70,
		"Arclight (inactive)", 60,
		"Emberlight", 70,
		"Burning claws", 5,
		"Scorching bow", 30);

	/** OSRS Wiki, Corpbane weapons. */
	private static final List<String> CORPBANE = List.of(
		"Bronze spear", "Iron spear", "Steel spear", "Black spear", "Mithril spear", "Adamant spear", "Rune spear",
		"Dragon spear", "Bone spear", "Gilded spear", "Leaf-bladed spear",
		"Guthan's warspear", "Guthan's warspear 100", "Guthan's warspear 75", "Guthan's warspear 50", "Guthan's warspear 25",
		"Zamorakian spear", "Sunspear", "Vesta's spear",
		"Bronze halberd", "Iron halberd", "Steel halberd", "Black halberd", "White halberd", "Mithril halberd",
		"Adamant halberd", "Rune halberd", "Dragon halberd", "Crystal halberd", "Noxious halberd",
		"Osmumten's fang", "Osmumten's fang (or)", "Thunder khopesh");

	/** OSRS Wiki, Abyssal weapon. */
	private static final List<String> ABYSSAL = List.of(
		"Abyssal bludgeon",
		"Abyssal dagger", "Abyssal dagger (p)", "Abyssal dagger (p+)", "Abyssal dagger (p++)",
		"Abyssal dagger (bh)", "Abyssal dagger (bh)(p)", "Abyssal dagger (bh)(p+)", "Abyssal dagger (bh)(p++)",
		"Abyssal whip", "Abyssal whip (or)", "Frozen abyssal whip", "Volcanic abyssal whip",
		"Abyssal tentacle", "Abyssal tentacle (or)");

	/** OSRS Wiki, the page of each weapon. */
	private static final List<String> TWO_HITS = List.of(
		"Torag's hammers", "Torag's hammers 100", "Torag's hammers 75", "Torag's hammers 50", "Torag's hammers 25",
		"Sulphur blades", "Glacial temotli", "Earthbound tecpatl");

	/** OSRS Wiki, the page of each staff. */
	private static final List<String> SMOKE_STAVES = List.of("Smoke battlestaff", "Mystic smoke staff", "Twinflame staff");

	private static final String TWINFLAME_STAFF = "Twinflame staff";

	/** OSRS Wiki, RuneScape:Varbit/276: the number of each spell on autocast. A line is a group, from strike to surge. */
	private static final int[][] SPELLS =
	{
		// Wind, water, earth and fire
		{1, 2, 3, 4},
		{5, 6, 7, 8},
		{9, 10, 11, 12},
		{13, 14, 15, 16},
		{48, 49, 50, 51}
	};

	/** What a monster can be weak to, in the order of those lines. */
	private static final List<String> WEAKNESSES = List.of("air", "water", "earth", "fire");

	/** OSRS Wiki, Ice ancient sceptre. */
	private static final Map<String, Integer> ICE_SCEPTRES = Map.of(
		"Ice ancient sceptre", 10,
		"Ice ancient sceptre (l)", 10);

	/** OSRS Wiki, Leafy (attribute) and Leaf-bladed weapons. */
	private static final List<String> LEAF_BLADED = List.of(
		"Leaf-bladed battleaxe", "Leaf-bladed spear", "Leaf-bladed sword");

	/** The ammunition, from the same pages. */
	private static final List<String> BROAD = List.of(
		"Broad arrows", "Seeking broad arrows", "Broad bolts", "Amethyst broad bolts");

	/** OSRS Wiki, Pickaxe; the Crystal pickaxe counts as Guardian (Chambers of Xeric) says. */
	private static final Map<String, Integer> PICKAXES = Map.ofEntries(
		entry("Bronze pickaxe", 1),
		entry("Iron pickaxe", 1),
		entry("Steel pickaxe", 6),
		entry("Black pickaxe", 11),
		entry("Mithril pickaxe", 21),
		entry("Adamant pickaxe", 31),
		entry("Rune pickaxe", 41),
		entry("Gilded pickaxe", 41),
		entry("Dragon pickaxe", 61),
		entry("Dragon pickaxe (or)", 61),
		entry("Dragon pickaxe (or) (Trailblazer)", 61),
		entry("3rd age pickaxe", 61),
		entry("Infernal pickaxe", 61),
		entry("Infernal pickaxe (or)", 61),
		entry("Infernal pickaxe (uncharged)", 61),
		entry("Crystal pickaxe", 61),
		entry("Crystal pickaxe (inactive)", 61));

	/** OSRS Wiki, Berserker necklace and Obsidian armour. */
	private static final List<String> OBSIDIAN = List.of(
		"Toktz-xil-ak", "Toktz-xil-ek", "Tzhaar-ket-em", "Tzhaar-ket-om", "Tzhaar-ket-om (t)");

	/**
	 * Items of no kind here. Some only look like one of the above, or cannot be used. Others are listed by the pages and
	 * stay out for another reason. Holy water has a damage formula of its own and hurts nothing but demons, and the caller
	 * gives no figure for it. The Infernal tecpatl, the King's barrage and the Echo pickaxe are weapons of past leagues,
	 * which the main game does not have. The Toktz-mej-tal is a staff, and this plugin counts every staff as a magic weapon.
	 */
	private static final List<String> NO_KIND = List.of(
		"Burning claw", "Purging staff", "Holy water", "Infernal tecpatl",
		"Zamorakian hasta", "Dragon hasta", "Blue moon spear", "Hunter's spear", "King's barrage",
		"Guthan's warspear 0", "Crystal halberd (inactive)", "Torag's hammers 0", "Dual macuahuitl", "Toktz-mej-tal",
		"Echo pickaxe", "Ice ancient sceptre (broken)", "Ice ancient sceptre (l) (broken)",
		"Ice ancient sceptre (l) (mangled)", "Silver bolts", CROSSBOW, "");

	/** All the names above: what is listed for one kind shows that the other kinds do not take it. */
	private static final Set<String> EVERY_NAME = new LinkedHashSet<>();

	static
	{
		EVERY_NAME.addAll(DEMONBANE.keySet());
		EVERY_NAME.addAll(PICKAXES.keySet());
		EVERY_NAME.addAll(ICE_SCEPTRES.keySet());
		for (List<String> names : Arrays.asList(
			CORPBANE, ABYSSAL, TWO_HITS, SMOKE_STAVES, LEAF_BLADED, BROAD, OBSIDIAN, NO_KIND))
		{
			EVERY_NAME.addAll(names);
		}
	}

	@Test
	public void demonbanePercents()
	{
		assertNumbers(DEMONBANE, WeaponKinds::demonbane);
	}

	@Test
	public void arclightWithoutChargesIsLikeDarklight()
	{
		assertEquals(70, WeaponKinds.demonbane("Arclight"));
		assertEquals(60, WeaponKinds.demonbane("Arclight (inactive)"));
		assertEquals(60, WeaponKinds.demonbane("Darklight"));
	}

	@Test
	public void onlyBothBurningClawsAreAWeapon()
	{
		assertEquals(5, WeaponKinds.demonbane("Burning claws"));
		assertEquals(0, WeaponKinds.demonbane("Burning claw"));
	}

	/** OSRS Wiki, Demon (attribute) and the page of each boss: what the 70% of the Emberlight is on each one. */
	@Test
	public void aDemonTakesAPartOfDemonbaneOrMoreThanAll()
	{
		int emberlight = WeaponKinds.demonbane("Emberlight");
		// Most demons: all of it
		assertEquals(1700, WeaponKinds.withDemonbane(1000, emberlight, 100));
		// Duke Sucellus: 49%
		assertEquals(1490, WeaponKinds.withDemonbane(1000, emberlight, 70));
		// Yama: 84%
		assertEquals(1840, WeaponKinds.withDemonbane(1000, emberlight, 120));
		// Dreadnoth the Jellied: 17.5%
		assertEquals(1175, WeaponKinds.withDemonbane(1000, emberlight, 25));
	}

	@Test
	public void demonbaneIsRoundedDownAndOnlyOnce()
	{
		// 117.5
		assertEquals(117, WeaponKinds.withDemonbane(100, 70, 25));
		// 104.88; rounding the 70% of 57 first, and then the 120% of that, would give 103
		assertEquals(104, WeaponKinds.withDemonbane(57, 70, 120));
	}

	@Test
	public void aPercentOf0ChangesNothing()
	{
		assertEquals(57, WeaponKinds.withDemonbane(57, 0, 100));
		assertEquals(57, WeaponKinds.withDemonbane(57, 0, 25));
		assertEquals(57, WeaponKinds.withDemonbane(57, 0, 120));
	}

	@Test
	public void demonbaneOnALargeAttackRoll()
	{
		assertEquals(736_000, WeaponKinds.withDemonbane(400_000, 70, 120));
	}

	@Test
	public void corpbaneWeapons()
	{
		assertOnly(CORPBANE, WeaponKinds::corpbane);
	}

	@Test
	public void poisonedWeaponsStayCorpbane()
	{
		assertTrue(WeaponKinds.corpbane("Dragon spear(p)"));
		assertTrue(WeaponKinds.corpbane("Dragon spear(p+)"));
		assertTrue(WeaponKinds.corpbane("Dragon spear(p++)"));
		assertTrue(WeaponKinds.corpbane("Dragon spear(kp)"));

		for (String weapon : CORPBANE)
		{
			for (String poison : List.of("(p)", "(p+)", "(p++)", "(kp)"))
			{
				for (String name : spellings(weapon + poison))
				{
					assertTrue(name, WeaponKinds.corpbane(name));
				}
				assertTrue(weapon + " " + poison, WeaponKinds.corpbane(weapon + " " + poison));
			}
		}
	}

	@Test
	public void poisonMakesNoOtherWeaponCorpbane()
	{
		for (String name : List.of("Dragon hasta(p)", "Dragon hasta(kp)", "Zamorakian hasta (p++)", "Blue moon spear(p)",
			"Hunter's spear(p+)", "Abyssal dagger (p++)", "Guthan's warspear 0(p)", "Dragon spear(p", "Dragon spear p",
			"Dragon spear(p+++)", "(p)"))
		{
			assertFalse(name, WeaponKinds.corpbane(name));
		}
	}

	@Test
	public void brokenOrWithoutChargesIsNotCorpbane()
	{
		assertTrue(WeaponKinds.corpbane("Guthan's warspear 25"));
		assertFalse(WeaponKinds.corpbane("Guthan's warspear 0"));
		assertTrue(WeaponKinds.corpbane("Crystal halberd"));
		assertFalse(WeaponKinds.corpbane("Crystal halberd (inactive)"));
	}

	@Test
	public void abyssalWeapons()
	{
		assertOnly(ABYSSAL, WeaponKinds::abyssal);
	}

	@Test
	public void theSpaceBeforeThePoisonOfAnAbyssalDaggerDoesNotMatter()
	{
		for (String poison : List.of("(p)", "(p+)", "(p++)"))
		{
			assertTrue(poison, WeaponKinds.abyssal("Abyssal dagger" + poison));
			assertTrue(poison, WeaponKinds.abyssal("Abyssal dagger " + poison));
			assertTrue(poison, WeaponKinds.abyssal("Abyssal dagger (bh)" + poison));
			assertTrue(poison, WeaponKinds.abyssal("Abyssal dagger (bh) " + poison));
		}
	}

	@Test
	public void weaponsOfTwoHits()
	{
		assertOnly(TWO_HITS, WeaponKinds::twoHits);
	}

	@Test
	public void theHitsOfTheDualMacuahuitlDependOnEachOther()
	{
		assertFalse(WeaponKinds.twoHits("Dual macuahuitl"));
	}

	@Test
	public void smokeStaves()
	{
		assertOnly(SMOKE_STAVES, WeaponKinds::smokeStaff);
	}

	@Test
	public void iceSceptres()
	{
		assertNumbers(ICE_SCEPTRES, WeaponKinds::iceSpellAccuracy);
	}

	@Test
	public void aBrokenOrMangledIceSceptreCannotBeUsed()
	{
		assertEquals(0, WeaponKinds.iceSpellAccuracy("Ice ancient sceptre (broken)"));
		assertEquals(0, WeaponKinds.iceSpellAccuracy("Ice ancient sceptre (l) (broken)"));
		assertEquals(0, WeaponKinds.iceSpellAccuracy("Ice ancient sceptre (l) (mangled)"));
	}

	/** OSRS Wiki, Twinflame staff: Wind Wave on autocast, Magic level 75 and a moss giant, which is weak to fire. */
	@Test
	public void theTwinflameStaffCastsFireWaveOnAMossGiant()
	{
		for (String staff : spellings(TWINFLAME_STAFF))
		{
			assertEquals(staff, 16, WeaponKinds.spellCast(staff, 13, "fire", 75));
			assertEquals(staff, 13, WeaponKinds.spellCast(staff, 13, "fire", 74));
		}
	}

	@Test
	public void theTwinflameStaffKeepsTheGroupAndChangesTheElement()
	{
		for (int[] group : SPELLS)
		{
			for (int autocast : group)
			{
				assertEquals(group[0], WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, "air", 99));
				assertEquals(group[1], WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, "water", 99));
				assertEquals(group[2], WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, "earth", 99));
				assertEquals(group[3], WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, "fire", 99));
			}
		}
	}

	/** OSRS Wiki, Standard spellbook: the Magic level of each spell. The last numbers are the rest of its group. */
	@Test
	public void theTwinflameStaffNeedsTheLevelOfTheSpellItCasts()
	{
		// Wind, Water, Earth and Fire Strike: 1 to 4
		assertNeedsLevel(1, "air", 1, 2, 3, 4);
		assertNeedsLevel(5, "water", 2, 1, 3, 4);
		assertNeedsLevel(9, "earth", 3, 1, 2, 4);
		assertNeedsLevel(13, "fire", 4, 1, 2, 3);
		// Wind, Water, Earth and Fire Bolt: 5 to 8
		assertNeedsLevel(17, "air", 5, 6, 7, 8);
		assertNeedsLevel(23, "water", 6, 5, 7, 8);
		assertNeedsLevel(29, "earth", 7, 5, 6, 8);
		assertNeedsLevel(35, "fire", 8, 5, 6, 7);
		// Wind, Water, Earth and Fire Blast: 9 to 12
		assertNeedsLevel(41, "air", 9, 10, 11, 12);
		assertNeedsLevel(47, "water", 10, 9, 11, 12);
		assertNeedsLevel(53, "earth", 11, 9, 10, 12);
		assertNeedsLevel(59, "fire", 12, 9, 10, 11);
		// Wind, Water, Earth and Fire Wave: 13 to 16
		assertNeedsLevel(62, "air", 13, 14, 15, 16);
		assertNeedsLevel(65, "water", 14, 13, 15, 16);
		assertNeedsLevel(70, "earth", 15, 13, 14, 16);
		assertNeedsLevel(75, "fire", 16, 13, 14, 15);
		// Wind, Water, Earth and Fire Surge: 48 to 51
		assertNeedsLevel(81, "air", 48, 49, 50, 51);
		assertNeedsLevel(85, "water", 49, 48, 50, 51);
		assertNeedsLevel(90, "earth", 50, 48, 49, 51);
		assertNeedsLevel(95, "fire", 51, 48, 49, 50);
	}

	@Test
	public void aMonsterWithNoWeaknessGetsTheSpellOnAutocast()
	{
		for (int[] group : SPELLS)
		{
			for (int autocast : group)
			{
				assertEquals(autocast, WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, null, 99));
				assertEquals(autocast, WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, "", 99));
			}
		}
	}

	/** Whatever the level: there is nothing to change. */
	@Test
	public void aWeaknessToTheElementOnAutocastChangesNothing()
	{
		for (int level : new int[]{1, 50, 99})
		{
			for (int[] group : SPELLS)
			{
				assertEquals(group[0], WeaponKinds.spellCast(TWINFLAME_STAFF, group[0], "air", level));
				assertEquals(group[1], WeaponKinds.spellCast(TWINFLAME_STAFF, group[1], "water", level));
				assertEquals(group[2], WeaponKinds.spellCast(TWINFLAME_STAFF, group[2], "earth", level));
				assertEquals(group[3], WeaponKinds.spellCast(TWINFLAME_STAFF, group[3], "fire", level));
			}
		}
	}

	@Test
	public void anyOtherWeaponCastsTheSpellOnAutocast()
	{
		assertTrue(EVERY_NAME.containsAll(List.of("Smoke battlestaff", "Mystic smoke staff", "Ice ancient sceptre")));
		for (String name : EVERY_NAME)
		{
			if (!name.equals(TWINFLAME_STAFF))
			{
				for (String spelling : spellings(name))
				{
					assertEquals(spelling, 13, WeaponKinds.spellCast(spelling, 13, "fire", 99));
				}
			}
		}
	}

	@Test
	public void aNumberThatIsNoElementalSpellStaysAsItIs()
	{
		// No spell, what lies between the waves and the surges, and what comes after them
		assertStaysAsItIs(-1, 0);
		assertStaysAsItIs(17, 47);
		assertStaysAsItIs(52, 100);
	}

	@Test
	public void leafBladedWeaponsHurtLeafyMonsters()
	{
		assertOnly(LEAF_BLADED, weapon -> WeaponKinds.hurtsLeafy(weapon, null));
	}

	@Test
	public void broadAmmunitionHurtsLeafyMonsters()
	{
		assertOnly(BROAD, ammunition -> WeaponKinds.hurtsLeafy(CROSSBOW, ammunition));
		assertFalse(WeaponKinds.hurtsLeafy(CROSSBOW, null));
	}

	@Test
	public void pickaxeLevels()
	{
		assertNumbers(PICKAXES, WeaponKinds::pickaxeLevel);
	}

	@Test
	public void theCrystalPickaxeCountsAsTheDragonOne()
	{
		assertEquals(61, WeaponKinds.pickaxeLevel("Dragon pickaxe"));
		assertEquals(61, WeaponKinds.pickaxeLevel("Crystal pickaxe"));
		assertEquals(61, WeaponKinds.pickaxeLevel("Crystal pickaxe (inactive)"));
	}

	@Test
	public void aDressedDragonPickaxeMayHaveAnyName()
	{
		for (String name : spellings("Dragon pickaxe (any other look)"))
		{
			assertEquals(name, 61, WeaponKinds.pickaxeLevel(name));
		}
		assertEquals(0, WeaponKinds.pickaxeLevel("Dragon pickaxe handle"));
		assertEquals(0, WeaponKinds.pickaxeLevel("Dragon halberd (or)"));
		assertEquals(0, WeaponKinds.pickaxeLevel("Dragon"));
	}

	@Test
	public void obsidianWeapons()
	{
		assertOnly(OBSIDIAN, WeaponKinds::obsidian);
	}

	/** The pages list them. Why they stay out is written above NO_KIND. */
	@Test
	public void itemsThatStayOutOnPurpose()
	{
		assertEquals(0, WeaponKinds.demonbane("Holy water"));
		assertEquals(0, WeaponKinds.demonbane("Infernal tecpatl"));
		assertFalse(WeaponKinds.corpbane("King's barrage"));
		assertEquals(0, WeaponKinds.pickaxeLevel("Echo pickaxe"));
		assertFalse(WeaponKinds.obsidian("Toktz-mej-tal"));
	}

	@Test
	public void aNameThatContainsAListedOneIsAnotherItem()
	{
		for (String name : EVERY_NAME)
		{
			for (String longer : List.of("Broken " + name, name + " handle"))
			{
				assertEquals(longer, 0, WeaponKinds.demonbane(longer));
				assertFalse(longer, WeaponKinds.corpbane(longer));
				assertFalse(longer, WeaponKinds.abyssal(longer));
				assertFalse(longer, WeaponKinds.twoHits(longer));
				assertFalse(longer, WeaponKinds.smokeStaff(longer));
				assertEquals(longer, 0, WeaponKinds.iceSpellAccuracy(longer));
				assertEquals(longer, 13, WeaponKinds.spellCast(longer, 13, "fire", 99));
				assertFalse(longer, WeaponKinds.hurtsLeafy(longer, null));
				assertFalse(longer, WeaponKinds.hurtsLeafy(CROSSBOW, longer));
				assertFalse(longer, WeaponKinds.obsidian(longer));
			}
			assertEquals(name, 0, WeaponKinds.pickaxeLevel("Broken " + name));
		}
	}

	@Test
	public void aBareHandIsOfNoKind()
	{
		assertEquals(0, WeaponKinds.demonbane(null));
		assertFalse(WeaponKinds.corpbane(null));
		assertFalse(WeaponKinds.abyssal(null));
		assertFalse(WeaponKinds.twoHits(null));
		assertFalse(WeaponKinds.smokeStaff(null));
		assertEquals(0, WeaponKinds.iceSpellAccuracy(null));
		assertEquals(13, WeaponKinds.spellCast(null, 13, "fire", 99));
		assertFalse(WeaponKinds.hurtsLeafy(null, null));
		assertEquals(0, WeaponKinds.pickaxeLevel(null));
		assertFalse(WeaponKinds.obsidian(null));
	}

	/** In Turkish the small letter of I has no dot: there, SILVERLIGHT in small letters does not give silverlight. */
	@Test
	public void theLanguageOfTheComputerDoesNotMatter()
	{
		Locale before = Locale.getDefault();
		Locale.setDefault(Locale.forLanguageTag("tr-TR"));
		try
		{
			assertEquals(60, WeaponKinds.demonbane("SILVERLIGHT"));
			assertTrue(WeaponKinds.corpbane("MITHRIL SPEAR(KP)"));
			assertTrue(WeaponKinds.abyssal("ABYSSAL WHIP"));
			assertTrue(WeaponKinds.twoHits("GLACIAL TEMOTLI"));
			assertTrue(WeaponKinds.smokeStaff("TWINFLAME STAFF"));
			assertEquals(10, WeaponKinds.iceSpellAccuracy("ICE ANCIENT SCEPTRE (L)"));
			assertEquals(16, WeaponKinds.spellCast("TWINFLAME STAFF", 13, "FIRE", 75));
			assertTrue(WeaponKinds.hurtsLeafy(CROSSBOW, "SEEKING BROAD ARROWS"));
			assertEquals(61, WeaponKinds.pickaxeLevel("DRAGON PICKAXE (OR) (TRAILBLAZER)"));
			assertTrue(WeaponKinds.obsidian("TOKTZ-XIL-AK"));
		}
		finally
		{
			Locale.setDefault(before);
		}
	}

	/** Of all the names of this test, the kind takes these and no other. */
	private static void assertOnly(Collection<String> listed, Predicate<String> kind)
	{
		assertTrue(EVERY_NAME.containsAll(listed));
		for (String name : EVERY_NAME)
		{
			for (String spelling : spellings(name))
			{
				assertEquals(spelling, listed.contains(name), kind.test(spelling));
			}
		}
	}

	/** Of all the names of this test, these give their number and any other gives 0. */
	private static void assertNumbers(Map<String, Integer> listed, ToIntFunction<String> number)
	{
		assertTrue(EVERY_NAME.containsAll(listed.keySet()));
		for (String name : EVERY_NAME)
		{
			int expected = listed.getOrDefault(name, 0);
			for (String spelling : spellings(name))
			{
				assertEquals(spelling, expected, number.applyAsInt(spelling));
			}
		}
	}

	/** From this level on the Twinflame staff casts the spell of the weakness, and one level below what is on autocast. */
	private static void assertNeedsLevel(int level, String weakness, int spell, int... onAutocast)
	{
		for (int autocast : onAutocast)
		{
			String text = autocast + " on autocast, weak to " + weakness + ", level ";
			assertEquals(text + (level - 1), autocast,
				WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, weakness, level - 1));
			assertEquals(text + level, spell, WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, weakness, level));
		}
	}

	/** The Twinflame staff changes none of these numbers, whatever the weakness. */
	private static void assertStaysAsItIs(int first, int last)
	{
		for (int autocast = first; autocast <= last; autocast++)
		{
			for (String weakness : WEAKNESSES)
			{
				assertEquals(autocast, WeaponKinds.spellCast(TWINFLAME_STAFF, autocast, weakness, 99));
			}
		}
	}

	/** The name as the game writes it, and in other capitals. */
	private static List<String> spellings(String name)
	{
		return List.of(name, name.toUpperCase(Locale.ROOT), name.toLowerCase(Locale.ROOT));
	}
}
