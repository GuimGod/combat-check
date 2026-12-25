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
 * What harms a vampyre, and what it adds to the damage and to the accuracy. The tier of a vampyre is 1, 2 or 3. A null
 * weapon is a bare hand, which counts as a weapon that is not silver. The ammunition is what the weapon shoots, null for
 * none; what is only worn does not count.
 * <p>
 * The bonus of the weapon and the one of Efaritay's aid are given back apart, because the OSRS Wiki does not say whether
 * the two are added up or multiplied.
 */
final class Vampyres
{
	/**
	 * The game changes the capitals of a name now and then. This way of comparing makes no new string on each call, and is
	 * the same whatever the language of the computer.
	 */
	private static final Comparator<String> ANY_CAPITALS = Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER);

	/** OSRS Wiki, Silver weaponry: the weapons that harm tiers 1 and 2. The Rod of Ivandis is added below. */
	private static final Set<String> TIERS_1_AND_2 = names(
		"Silverlight", "Darklight", "Arclight", "Arclight (inactive)", "Emberlight", "Wolfbane", "Blessed axe",
		"Silver sickle", "Silver sickle (b)", "Emerald sickle (b)", "Enchanted emerald sickle (b)", "Ruby sickle (b)",
		"Enchanted ruby sickle (b)", "Diamond sickle (b)", "Enchanted diamond sickle (b)");

	/** OSRS Wiki, Rod of Ivandis: silver weaponry too, but its damage bonus is not only for tier 1. */
	private static final Set<String> ROD_OF_IVANDIS = names();

	/** OSRS Wiki, Silver weaponry: the ammunition, which harms tiers 1 and 2 as well. */
	private static final Set<String> SILVER_BOLTS = names(
		"Silver bolts", "Silver bolts (p)", "Silver bolts (p+)", "Silver bolts (p++)");

	/** The silver weaponry that harms every tier, with the damage it adds (OSRS Wiki, the page of each weapon). */
	private static final Map<String, Integer> EVERY_TIER = new TreeMap<>(ANY_CAPITALS);

	/** The accuracy that it adds, from the same pages. The Ivandis flail is not here: it adds only damage. */
	private static final Map<String, Integer> ACCURACY = new TreeMap<>(ANY_CAPITALS);

	static
	{
		// The number is part of the name
		for (int number = 1; number <= 10; number++)
		{
			ROD_OF_IVANDIS.add("Rod of Ivandis (" + number + ")");
		}
		TIERS_1_AND_2.addAll(ROD_OF_IVANDIS);

		EVERY_TIER.put("Ivandis flail", 20);
		EVERY_TIER.put("Blisterwood sickle", 15);
		EVERY_TIER.put("Blisterwood sickle (e)", 15);
		EVERY_TIER.put("Blisterwood flail", 25);
		EVERY_TIER.put("Blisterwood stake", 25);
		EVERY_TIER.put("Hallowed flail", 25);
		EVERY_TIER.put("Sunspear", 50);

		ACCURACY.put("Blisterwood sickle", 5);
		ACCURACY.put("Blisterwood sickle (e)", 5);
		ACCURACY.put("Blisterwood flail", 5);
		ACCURACY.put("Blisterwood stake", 25);
		ACCURACY.put("Hallowed flail", 25);
		ACCURACY.put("Sunspear", 25);
	}

	private Vampyres()
	{
	}

	/** Whether the weapon, or what it shoots, is silver weaponry. What harms every tier is silver weaponry as well. */
	static boolean silver(String weapon, String ammunition)
	{
		return TIERS_1_AND_2.contains(weapon) || EVERY_TIER.containsKey(weapon) || SILVER_BOLTS.contains(ammunition);
	}

	/**
	 * Whether the attack takes any hitpoints from a vampyre of this tier (OSRS Wiki, Vampyre (attribute) and Silver
	 * weaponry).
	 */
	static boolean harms(int tier, String weapon, String ammunition, boolean efaritaysAid)
	{
		switch (tier)
		{
			case 3:
				// Efaritay's aid changes nothing here
				return EVERY_TIER.containsKey(weapon);
			case 2:
				return efaritaysAid || silver(weapon, ammunition);
			default:
				// Tier 1: any weapon
				return true;
		}
	}

	/** Whether it deals half its normal damage: only Efaritay's aid lets a weapon that is not silver harm tier 2. */
	static boolean halved(int tier, String weapon, String ammunition, boolean efaritaysAid)
	{
		return tier == 2 && efaritaysAid && !silver(weapon, ammunition);
	}

	/**
	 * The weapon's own extra damage on this tier, in percent. On tier 1 silver weaponry adds 10% (OSRS Wiki, Vampyre
	 * (attribute) and Silver weaponry). The Rod of Ivandis adds its 10% on tier 2 as well (OSRS Wiki, Rod of Ivandis and
	 * Vampyrebane weapons). No page says that those 10% go on top of what a weapon that harms every tier adds, so it gets
	 * only its own.
	 */
	static int damageBonus(int tier, String weapon, String ammunition)
	{
		Integer own = EVERY_TIER.get(weapon);
		if (own != null)
		{
			return own;
		}
		if (tier == 1 && silver(weapon, ammunition) || tier == 2 && ROD_OF_IVANDIS.contains(weapon))
		{
			return 10;
		}
		return 0;
	}

	/** The weapon's own extra accuracy, in percent. It is the same on every tier. */
	static int accuracyBonus(String weapon)
	{
		return ACCURACY.getOrDefault(weapon, 0);
	}

	/**
	 * What Efaritay's aid adds to the damage on this tier, in percent (OSRS Wiki, Efaritay's aid): only to a weapon that
	 * harms the tier without it.
	 */
	static int aidDamageBonus(int tier, String weapon, String ammunition)
	{
		return harms(tier, weapon, ammunition, false) ? 10 : 0;
	}

	/** What Efaritay's aid adds to the accuracy, in percent (OSRS Wiki, Efaritay's aid): only to silver weaponry. */
	static int aidAccuracyBonus(String weapon, String ammunition)
	{
		return silver(weapon, ammunition) ? 15 : 0;
	}

	private static Set<String> names(String... names)
	{
		Set<String> set = new TreeSet<>(ANY_CAPITALS);
		Collections.addAll(set, names);
		return set;
	}
}
