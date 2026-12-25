/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Collection;

/**
 * Which sets and special items are worn, told by the names of the items.
 * A name is compared whole, with equalsIgnoreCase: it makes no lower-case copy of it and does not depend on the
 * computer's language.
 */
final class WornSets
{
	// A set is a list of pieces, and a piece is the list of names it counts under. The search ends at the first piece
	// missing, so the weapon goes first where there is one: it is the piece switched most often.

	/** OSRS Wiki, Obsidian armour. The shield and the cape are no part of it. */
	private static final String[][] OBSIDIAN_ARMOUR =
	{
		{"Obsidian helmet"},
		{"Obsidian platebody"},
		{"Obsidian platelegs"},
	};

	/** OSRS Wiki, Ahrim the Blighted's equipment and Amulet of the Damned. */
	private static final String[][] AHRIMS_WITH_THE_DAMNED =
	{
		notBroken("Ahrim's staff"),
		notBroken("Ahrim's hood"),
		notBroken("Ahrim's robetop"),
		notBroken("Ahrim's robeskirt"),
		{"Amulet of the Damned", "Amulet of the Damned (full)"},
	};

	/** OSRS Wiki, Karil's crossbow and Amulet of the Damned. */
	private static final String[][] KARILS_WITH_THE_DAMNED =
	{
		notBroken("Karil's crossbow"),
		notBroken("Karil's coif"),
		notBroken("Karil's leathertop"),
		notBroken("Karil's leatherskirt"),
		{"Amulet of the Damned", "Amulet of the Damned (full)"},
	};

	/** OSRS Wiki, Berserker necklace and Berserker necklace (or): the two do the same. */
	private static final String[] BERSERKER_NECKLACE = {"Berserker necklace", "Berserker necklace (or)"};

	/** OSRS Wiki, Chaos gauntlets: the item has no other version. */
	private static final String[] CHAOS_GAUNTLETS = {"Chaos gauntlets"};

	/** OSRS Wiki, Crystal equipment. */
	private static final String[] CRYSTAL_BOWS = {"Crystal bow", "Bow of Faerdhinen", "Bow of Faerdhinen (c)"};

	/** Each amulet and its element. OSRS Wiki, Amulet of air, water, earth and fire (a page each), Elemental amulet. */
	private static final String[][] ELEMENT_AMULETS =
	{
		{"Amulet of air", "air"},
		{"Amulet of water", "water"},
		{"Amulet of earth", "earth"},
		{"Amulet of fire", "fire"},
		{"Elemental amulet", "all"},
	};

	private WornSets()
	{
	}

	static boolean obsidianArmour(Collection<String> worn)
	{
		return wearsAll(worn, OBSIDIAN_ARMOUR);
	}

	static boolean berserkerNecklace(Collection<String> worn)
	{
		return wearsOne(worn, BERSERKER_NECKLACE);
	}

	static boolean chaosGauntlets(Collection<String> worn)
	{
		return wearsOne(worn, CHAOS_GAUNTLETS);
	}

	/** The whole set, none of it broken, and the amulet. */
	static boolean ahrimsWithTheDamned(Collection<String> worn)
	{
		return wearsAll(worn, AHRIMS_WITH_THE_DAMNED);
	}

	/** The whole set, none of it broken, and the amulet. */
	static boolean karilsWithTheDamned(Collection<String> worn)
	{
		return wearsAll(worn, KARILS_WITH_THE_DAMNED);
	}

	/**
	 * What the second hit of Karil's set adds, on average, to a first hit that dealt {@code first}. 0 adds 0.
	 * OSRS Wiki, Karil's crossbow and Amulet of the Damned: an attack has a 25% chance of a second hit, for half the
	 * damage of the first. The pages do not tell what the half of an odd hit is: rounded down here, as hits are whole
	 * numbers.
	 */
	static double karilsSecondHit(long first)
	{
		return 0.25 * (first / 2);
	}

	/**
	 * How many ticks sooner the next attack of the Dual macuahuitl comes with the Blood Moon armour, on average, for hits that
	 * land with a chance of {@code lands}; the second hit is only rolled when the first lands.
	 * OSRS Wiki, Blood Moon armour: after a hit that lands a number from 0 to 99 is rolled, and at 32 or under the attack is a
	 * tick faster. When both land two are rolled, and the lower one counts.
	 */
	static double bloodMoonTicks(double lands)
	{
		double one = 0.33;
		double both = 1 - (1 - one) * (1 - one);
		return lands * ((1 - lands) * one + lands * both);
	}

	/**
	 * How many attacks in melee the Blue Moon spear has for each spell that lands, with the Blue Moon armour: they come at
	 * once and delay nothing.
	 * OSRS Wiki, Blue Moon armour: a 20% chance with the ice spells and 50% with the grasp spells. The bind spells have it
	 * too, but are not among the ones of the autocast setting (RuneScape:Varbit/276), whose number is {@code spell}.
	 */
	static double blueMoonAttacks(int spell)
	{
		// Ghostly, Skeletal and Undead Grasp
		boolean grasp = spell >= 56 && spell <= 58;
		return SetCalc.iceSpell(spell) ? 0.2 : grasp ? 0.5 : 0;
	}

	/**
	 * How many times 5% accuracy and 2.5% damage the piece gives a crystal bow: 0 to 3.
	 * OSRS Wiki, Crystal equipment: a piece out of charges, "(inactive)", gives nothing. The ones of the Gauntlet,
	 * "(basic)", "(attuned)" and "(perfected)", are other items. A recoloured piece keeps its name.
	 */
	static int crystalSteps(String item)
	{
		if ("Crystal helm".equalsIgnoreCase(item))
		{
			return 1;
		}
		if ("Crystal legs".equalsIgnoreCase(item))
		{
			return 2;
		}
		if ("Crystal body".equalsIgnoreCase(item))
		{
			return 3;
		}
		return 0;
	}

	/**
	 * A bow the crystal armour works with, able to shoot.
	 * OSRS Wiki, Crystal equipment: an "(inactive)" bow does not shoot, and the bows of the Gauntlet are other items.
	 */
	static boolean crystalBow(String weapon)
	{
		return isOne(weapon, CRYSTAL_BOWS);
	}

	/** "air", "water", "earth" or "fire"; "all" for the Elemental amulet; null for none. */
	static String amuletElement(Collection<String> worn)
	{
		if (worn == null)
		{
			return null;
		}
		for (String item : worn)
		{
			for (String[] amulet : ELEMENT_AMULETS)
			{
				if (amulet[0].equalsIgnoreCase(item))
				{
					return amulet[1];
				}
			}
		}
		return null;
	}

	/** A piece that wears down: its name can end in how worn it is. At "0" it is broken and counts for nothing. */
	private static String[] notBroken(String piece)
	{
		return new String[]{piece, piece + " 100", piece + " 75", piece + " 50", piece + " 25"};
	}

	private static boolean wearsAll(Collection<String> worn, String[][] pieces)
	{
		for (String[] names : pieces)
		{
			if (!wearsOne(worn, names))
			{
				return false;
			}
		}
		return true;
	}

	private static boolean wearsOne(Collection<String> worn, String[] names)
	{
		if (worn == null)
		{
			return false;
		}
		for (String item : worn)
		{
			if (isOne(item, names))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean isOne(String item, String[] names)
	{
		for (String name : names)
		{
			if (name.equalsIgnoreCase(item))
			{
				return true;
			}
		}
		return false;
	}
}
