/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * What the head piece, the amulet, the Chaos gauntlets, Dinh's bulwark and Dizana's quiver add, and which attack bonus
 * is the highest.
 */
final class WornBonuses
{
	/** Kinds of head piece and of Salve amulet, 0 for none. */
	static final int MASK = 1;
	static final int IMBUED_MASK = 2;
	static final int SALVE = 1;
	static final int SALVE_E = 2;
	static final int SALVE_I = 3;
	static final int SALVE_EI = 4;

	/**
	 * What the Chaos gauntlets add to the base max hit of a bolt spell, before the magic damage percent multiplies it.
	 * OSRS Wiki, Chaos gauntlets, Bolt spells and Maximum magic hit: they do nothing for any other spell, and the 2 of an
	 * amulet of the spell's element is added as well.
	 */
	static final int CHAOS_GAUNTLETS = 3;

	// The answers of headOrNeck. OSRS Wiki, Maximum magic hit: in magic, the percent of an amulet is added to the magic
	// damage percent of the gear, while the imbued helmet multiplies the result. In melee and in ranged both multiply
	// (Damage per second/Melee, Maximum ranged hit).
	private static final int[] NOTHING = {1, 1, 0};
	private static final int[] SIXTH_MORE = {7, 6, 0};
	private static final int[] TIMES_1_15 = {115, 100, 0};
	private static final int[] TIMES_1_20 = {120, 100, 0};
	private static final int[] MAGIC_15 = {1, 1, 15};
	private static final int[] MAGIC_20 = {1, 1, 20};

	/** The four defence bonuses added up when their average is 314. */
	private static final int BULWARK_START = 4 * 314;

	/** How the names of arrows and bolts end. A brutal arrow is a "Rune brutal". */
	private static final String[] ARROWS_AND_BOLTS = {" arrow", " arrows", " bolts", " brutal"};

	private WornBonuses()
	{
	}

	/**
	 * What the head piece or the amulet does for a combat class ("melee", "ranged" or "magic"): the numerator and
	 * denominator that multiply the attack roll and the max hit, and the percent that is added to the magic damage
	 * percent (and to the magic accuracy) instead. {1, 1, 0} for nothing.
	 * The array is shared between calls: read it, never write to it.
	 */
	static int[] headOrNeck(String combatClass, int mask, int salve, boolean avarice, boolean onTask, boolean undead,
		boolean revenant)
	{
		boolean melee = "melee".equals(combatClass);
		boolean magic = "magic".equals(combatClass);
		if (!melee && !magic && !"ranged".equals(combatClass))
		{
			return NOTHING;
		}

		int[] amulet = NOTHING;
		if (avarice && revenant)
		{
			// OSRS Wiki, Amulet of avarice. It gives more with the Forinthry Surge: not counted, as nothing here tells
			// when the player has it.
			amulet = magic ? MAGIC_20 : TIMES_1_20;
		}
		else if (undead)
		{
			amulet = salveBonus(salve, melee, magic);
		}

		// OSRS Wiki, Salve amulet: it does not stack with the helmet, and only the amulet's bonus counts. The Amulet of
		// avarice does not stack either and is taken the same way. No page says that an amulet with no bonus for the
		// class takes the helmet's away, so the helmet's stays.
		if (amulet != NOTHING || !onTask)
		{
			return amulet;
		}
		return maskBonus(mask, melee);
	}

	/** OSRS Wiki, Salve amulet, (e), (i) and (ei), a page each: only the imbued ones work outside melee. */
	private static int[] salveBonus(int salve, boolean melee, boolean magic)
	{
		switch (salve)
		{
			case SALVE:
				return melee ? SIXTH_MORE : NOTHING;
			case SALVE_E:
				return melee ? TIMES_1_20 : NOTHING;
			case SALVE_I:
				return magic ? MAGIC_15 : SIXTH_MORE;
			case SALVE_EI:
				return magic ? MAGIC_20 : TIMES_1_20;
			default:
				return NOTHING;
		}
	}

	/** OSRS Wiki, Black mask, Slayer helmet and Slayer helmet (i): only the imbued ones work outside melee. */
	private static int[] maskBonus(int mask, boolean melee)
	{
		switch (mask)
		{
			case MASK:
				return melee ? SIXTH_MORE : NOTHING;
			case IMBUED_MASK:
				return melee ? SIXTH_MORE : TIMES_1_15;
			default:
				return NOTHING;
		}
	}

	/**
	 * The melee strength bonus that Dinh's bulwark adds.
	 * defenceBonuses: the stab, slash, crush and ranged defence bonuses worn, added up.
	 * OSRS Wiki, Dinh's bulwark (Strength buff): nothing while the average of the four is under 314, where the formula is
	 * still under 0. The page does not state the rounding: rounded down, as a strength bonus is a whole number.
	 */
	static int bulwarkStrength(int defenceBonuses)
	{
		if (defenceBonuses < BULWARK_START)
		{
			return 0;
		}
		return (defenceBonuses - 800) / 12 - 38;
	}

	/**
	 * Whether Dizana's quiver adds its bonuses to this ammunition; null for none shot.
	 * OSRS Wiki, Dizana's quiver: it takes arrows and bolts, and nothing else. Bolt racks are left out, as no page says
	 * whether it takes them.
	 */
	static boolean quiverCounts(String ammunition)
	{
		if (ammunition == null)
		{
			return false;
		}
		// the kind is the last word before the brackets, if any: "Rune arrow(p++)", "Ruby dragon bolts (e)"
		int end = ammunition.indexOf('(');
		if (end < 0)
		{
			end = ammunition.length();
		}
		else if (end > 0 && ammunition.charAt(end - 1) == ' ')
		{
			end--;
		}
		for (String kind : ARROWS_AND_BOLTS)
		{
			if (ammunition.regionMatches(true, end - kind.length(), kind, 0, kind.length()))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * "stab", "slash", "crush", "ranged" or "magic", the one above all the others; null for a tie at the top.
	 * OSRS Wiki, Acidic Araxyte and Maximum damage cap: the pages do not say what a tie does.
	 */
	static String highestAttackBonus(int stab, int slash, int crush, int ranged, int magic)
	{
		if (above(stab, slash, crush, ranged, magic))
		{
			return "stab";
		}
		if (above(slash, stab, crush, ranged, magic))
		{
			return "slash";
		}
		if (above(crush, stab, slash, ranged, magic))
		{
			return "crush";
		}
		if (above(ranged, stab, slash, crush, magic))
		{
			return "ranged";
		}
		if (above(magic, stab, slash, crush, ranged))
		{
			return "magic";
		}
		return null;
	}

	private static boolean above(int bonus, int a, int b, int c, int d)
	{
		return bonus > a && bonus > b && bonus > c && bonus > d;
	}
}
