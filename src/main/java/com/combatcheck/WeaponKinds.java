/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The kinds of weapon that accuracy and damage depend on, told by the name of the item in the game. A name has to match
 * whole, because it may contain another: the Crystal halberd is corpbane, the "Crystal halberd (inactive)" is not. Only the
 * dressed Dragon pickaxes are told by how the name begins. Null is a bare hand, or nothing shot, and is of no kind.
 */
final class WeaponKinds
{
	/**
	 * The game changes the capitals of a name now and then. This way of comparing makes no new string on each call, and is
	 * the same whatever the language of the computer.
	 */
	private static final Comparator<String> ANY_CAPITALS = Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER);

	/**
	 * OSRS Wiki, Demonbane weapons. The page also lists Holy water and the Infernal tecpatl, which stay out. The damage of
	 * Holy water has a formula of its own, and it hurts nothing but demons (OSRS Wiki, Holy water): the caller gives no
	 * figure for it. The Infernal tecpatl is a weapon of a past league, which the main game does not have (OSRS Wiki,
	 * Infernal tecpatl). The Purging staff is not here either: it adds nothing by itself, it only strengthens Mark of
	 * Darkness on demonbane spells.
	 */
	private static final Map<String, Integer> DEMONBANE = new TreeMap<>(ANY_CAPITALS);

	/**
	 * OSRS Wiki, Corpbane weapons. No hasta is one of them. "Guthan's warspear 0" is broken and the "Crystal halberd
	 * (inactive)" has no charges, so they are not here either. The page also lists the King's barrage, which stays out: it
	 * is a weapon of a past league, which the main game does not have (OSRS Wiki, King's barrage).
	 */
	private static final Set<String> CORPBANE = names(
		"Bronze spear", "Iron spear", "Steel spear", "Black spear", "Mithril spear", "Adamant spear", "Rune spear",
		"Dragon spear", "Bone spear", "Gilded spear", "Leaf-bladed spear", "Zamorakian spear", "Sunspear", "Vesta's spear",
		"Guthan's warspear", "Guthan's warspear 100", "Guthan's warspear 75", "Guthan's warspear 50",
		"Guthan's warspear 25",
		"Bronze halberd", "Iron halberd", "Steel halberd", "Black halberd", "White halberd", "Mithril halberd",
		"Adamant halberd", "Rune halberd", "Dragon halberd", "Crystal halberd", "Noxious halberd",
		"Osmumten's fang", "Osmumten's fang (or)", "Thunder khopesh");

	/** OSRS Wiki, Abyssal weapon. */
	private static final Set<String> ABYSSAL = names(
		"Abyssal whip", "Abyssal whip (or)", "Frozen abyssal whip", "Volcanic abyssal whip",
		"Abyssal tentacle", "Abyssal tentacle (or)", "Abyssal bludgeon", "Abyssal dagger", "Abyssal dagger (bh)");

	/**
	 * OSRS Wiki, the page of each weapon. "Torag's hammers 0" is broken. The Dual macuahuitl hits twice too, but its second
	 * hit fails when the first one did, so it is not here.
	 */
	private static final Set<String> TWO_HITS = names(
		"Torag's hammers", "Torag's hammers 100", "Torag's hammers 75", "Torag's hammers 50", "Torag's hammers 25",
		"Sulphur blades", "Glacial temotli", "Earthbound tecpatl");

	/** OSRS Wiki, the page of each staff. */
	private static final Set<String> SMOKE_STAVES = names("Smoke battlestaff", "Mystic smoke staff", "Twinflame staff");

	/** OSRS Wiki, Ice ancient sceptre: the plain one and the locked one. The broken and mangled ones cannot be used. */
	private static final Set<String> ICE_SCEPTRES = names("Ice ancient sceptre", "Ice ancient sceptre (l)");

	/**
	 * OSRS Wiki, RuneScape:Varbit/276: the number of the wind spell of each group in the game's autocast setting. The groups
	 * are strike, bolt, blast, wave and surge. The water, earth and fire spells of a group have the next three numbers.
	 */
	private static final int[] WIND_SPELLS =
	{
		1, 5, 9, 13, 48
	};

	/** OSRS Wiki, Standard spellbook: the Magic level of each spell. A line is a group: wind, water, earth and fire. */
	private static final int[][] SPELL_LEVELS =
	{
		{1, 5, 9, 13},
		{17, 23, 29, 35},
		{41, 47, 53, 59},
		{62, 65, 70, 75},
		{81, 85, 90, 95}
	};

	/** The place of each weakness in those lines. The one to the wind spells is called "air". */
	private static final Map<String, Integer> ELEMENTS = new TreeMap<>(ANY_CAPITALS);

	/** OSRS Wiki, Leafy (attribute) and Leaf-bladed weapons. */
	private static final Set<String> LEAF_BLADED = names(
		"Leaf-bladed battleaxe", "Leaf-bladed spear", "Leaf-bladed sword");

	/** The ammunition that hurts a leafy monster, from the same pages. */
	private static final Set<String> BROAD = names(
		"Broad arrows", "Seeking broad arrows", "Broad bolts", "Amethyst broad bolts");

	/**
	 * OSRS Wiki, Berserker necklace and Obsidian armour. The staff Toktz-mej-tal stays out, although the page Obsidian
	 * equipment lists it among the obsidian weapons, whose melee the armour raises: this plugin counts every staff as a
	 * magic weapon, so it never gets here. The page of the necklace names the other four weapons, and not the staff.
	 */
	private static final Set<String> OBSIDIAN = names(
		"Toktz-xil-ak", "Toktz-xil-ek", "Tzhaar-ket-em", "Tzhaar-ket-om", "Tzhaar-ket-om (t)");

	/**
	 * OSRS Wiki, Pickaxe: the Mining level that each one needs. The Echo pickaxe stays out: it is a weapon of a past league,
	 * which the main game does not have (OSRS Wiki, Echo pickaxe).
	 */
	private static final Map<String, Integer> PICKAXES = new TreeMap<>(ANY_CAPITALS);

	private static final int DRAGON_PICKAXE_LEVEL = 61;

	/** How the name of every dressed Dragon pickaxe begins: "(or)", "(or) (Trailblazer)" and others. */
	private static final String DRESSED_DRAGON_PICKAXE = "Dragon pickaxe (";

	static
	{
		DEMONBANE.put("Silverlight", 60);
		DEMONBANE.put("Darklight", 60);
		DEMONBANE.put("Arclight", 70);
		// Without charges it is like Darklight
		DEMONBANE.put("Arclight (inactive)", 60);
		DEMONBANE.put("Emberlight", 70);
		DEMONBANE.put("Burning claws", 5);
		DEMONBANE.put("Scorching bow", 30);

		ELEMENTS.put("air", 0);
		ELEMENTS.put("water", 1);
		ELEMENTS.put("earth", 2);
		ELEMENTS.put("fire", 3);

		PICKAXES.put("Bronze pickaxe", 1);
		PICKAXES.put("Iron pickaxe", 1);
		PICKAXES.put("Steel pickaxe", 6);
		PICKAXES.put("Black pickaxe", 11);
		PICKAXES.put("Mithril pickaxe", 21);
		PICKAXES.put("Adamant pickaxe", 31);
		PICKAXES.put("Rune pickaxe", 41);
		PICKAXES.put("Gilded pickaxe", 41);
		PICKAXES.put("Dragon pickaxe", DRAGON_PICKAXE_LEVEL);
		PICKAXES.put("3rd age pickaxe", 61);
		PICKAXES.put("Infernal pickaxe", 61);
		PICKAXES.put("Infernal pickaxe (or)", 61);
		PICKAXES.put("Infernal pickaxe (uncharged)", 61);
		// It needs level 71, but the damage to the Guardians is capped at what the Dragon pickaxe deals
		// (OSRS Wiki, Guardian (Chambers of Xeric))
		PICKAXES.put("Crystal pickaxe", DRAGON_PICKAXE_LEVEL);
		PICKAXES.put("Crystal pickaxe (inactive)", DRAGON_PICKAXE_LEVEL);

		// The poisoned versions count too
		for (String weapon : CORPBANE.toArray(new String[0]))
		{
			addPoisoned(CORPBANE, weapon, "(p)", "(p+)", "(p++)", "(kp)");
		}
		addPoisoned(ABYSSAL, "Abyssal dagger", "(p)", "(p+)", "(p++)");
		addPoisoned(ABYSSAL, "Abyssal dagger (bh)", "(p)", "(p+)", "(p++)");
	}

	private WeaponKinds()
	{
	}

	/** Percent more accuracy and damage on a demon; 0 for a weapon that is not demonbane, or that stays out of the list. */
	static int demonbane(String weapon)
	{
		return DEMONBANE.getOrDefault(weapon, 0);
	}

	/**
	 * An attack roll or a max hit with a demonbane weapon's percent added, on a demon that takes only a part of it, or more
	 * than all of it (OSRS Wiki, Demon (attribute)). The percentage is not rounded: the 70% of the Emberlight is 17.5% on a
	 * demon that takes a quarter of it. The wiki does not give the rounding of the result: it is rounded down here, as the
	 * game's other steps are.
	 *
	 * @param percent what {@link #demonbane} gives for the weapon
	 * @param vulnerability the demon's demonbane vulnerability, in percent: 100 for most
	 */
	static long withDemonbane(long number, int percent, int vulnerability)
	{
		// A percent of a percent is counted in ten-thousandths, which leaves a single rounding, at the end
		return number * (10_000 + percent * vulnerability) / 10_000;
	}

	/** Whether it deals full damage to the Corporeal Beast on a stab style. The style is for the caller to check. */
	static boolean corpbane(String weapon)
	{
		return CORPBANE.contains(weapon);
	}

	static boolean abyssal(String weapon)
	{
		return ABYSSAL.contains(weapon);
	}

	/** Two hits an attack, each with its own accuracy and damage roll. */
	static boolean twoHits(String weapon)
	{
		return TWO_HITS.contains(weapon);
	}

	/** Whether it adds 10% accuracy and damage to the spells of the standard spellbook. */
	static boolean smokeStaff(String weapon)
	{
		return SMOKE_STAVES.contains(weapon);
	}

	/**
	 * Percent more accuracy of an ice spell cast with it on a target that can be frozen and is not frozen at that moment
	 * (OSRS Wiki, Ice ancient sceptre and Freeze); 0 for any other weapon. The spell and the target are for the caller to
	 * check.
	 */
	static int iceSpellAccuracy(String weapon)
	{
		return ICE_SCEPTRES.contains(weapon) ? 10 : 0;
	}

	/**
	 * The number, in the game's autocast setting, of the spell that is really cast: the one of the monster's weakness with
	 * the Twinflame staff, or else the one given. The staff keeps the group of the spell and changes its element, when the
	 * player has the Magic level and the runes for it (OSRS Wiki, Twinflame staff). It gives fire and water runes. Which
	 * other runes the player carries is not known here, so they are taken as carried.
	 *
	 * @param autocast the number of the spell on autocast; one with no element, or 0 for none, is given back as it is
	 * @param weakness "air" (the wind spells), "water", "earth" or "fire"; null for none
	 */
	static int spellCast(String weapon, int autocast, String weakness, int magicLevel)
	{
		Integer element = ELEMENTS.get(weakness);
		if (element == null || !"Twinflame staff".equalsIgnoreCase(weapon))
		{
			return autocast;
		}
		for (int group = 0; group < WIND_SPELLS.length; group++)
		{
			int wind = WIND_SPELLS[group];
			if (autocast >= wind && autocast < wind + SPELL_LEVELS[group].length)
			{
				return magicLevel >= SPELL_LEVELS[group][element] ? wind + element : autocast;
			}
		}
		return autocast;
	}

	/**
	 * Whether the attack hurts a leafy monster, as the Kurask and the Turoth are. The spell Magic Dart does as well: that is
	 * for the caller to check.
	 *
	 * @param ammunition what the weapon shoots, null for none; what is only worn does not count
	 */
	static boolean hurtsLeafy(String weapon, String ammunition)
	{
		return LEAF_BLADED.contains(weapon) || BROAD.contains(ammunition);
	}

	/** The Mining level that counts on the Guardians of the Chambers of Xeric; 0 for anything but a pickaxe listed. */
	static int pickaxeLevel(String weapon)
	{
		Integer level = PICKAXES.get(weapon);
		if (level != null)
		{
			return level;
		}
		boolean dressedDragon = weapon != null
			&& weapon.regionMatches(true, 0, DRESSED_DRAGON_PICKAXE, 0, DRESSED_DRAGON_PICKAXE.length());
		return dressedDragon ? DRAGON_PICKAXE_LEVEL : 0;
	}

	/** The melee weapons whose damage the Berserker necklace and the obsidian armour raise. */
	static boolean obsidian(String weapon)
	{
		return OBSIDIAN.contains(weapon);
	}

	private static Set<String> names(String... names)
	{
		Set<String> set = new TreeSet<>(ANY_CAPITALS);
		Collections.addAll(set, names);
		return set;
	}

	/** In some names the bracket comes right after the weapon, "Dragon spear(p)", and in others after a space. */
	private static void addPoisoned(Set<String> names, String weapon, String... poisons)
	{
		for (String poison : poisons)
		{
			names.add(weapon + poison);
			names.add(weapon + " " + poison);
		}
	}
}
