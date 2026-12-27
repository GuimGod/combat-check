/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * Monsters that do not take a hit, a spell or a freeze the usual way. Each rule names the OSRS Wiki page it is on.
 * Names are the game's, in any capitals, and can be null.
 */
final class MonsterRules
{
	// {over, least, most}: every call gives out these same arrays, so that nothing is created on each tick
	private static final int[] ZULRAH = {50, 45, 50};
	private static final int[] FRAGMENT_OF_SEREN = {24, 22, 24};
	private static final int[] VERZIK_MELEE = {10, 0, 10};
	private static final int[] VERZIK_RANGED_AND_MAGIC = {3, 0, 3};

	// {numerator, denominator} of what is left after 20% off, given out by every call too
	private static final int[] FIRE_SHIELD = {4, 5};

	private static final String RESPIRATORY_SYSTEM = "Respiratory system";

	/** OSRS Wiki, Corpse (Xarth): its npc id until it is doused. */
	private static final int XARTH_CORPSE = 16687;

	/** OSRS Wiki, Corpse (Xarth): its npc id once it is doused. */
	private static final int XARTH_CORPSE_DOUSED = 16688;

	/** Vespula and a Vespine soldier once they are on the ground (RuneLite's NpcID calls the two "walking"). */
	private static final int VESPULA_ON_THE_GROUND = 7532;
	private static final int VESPINE_SOLDIER_ON_THE_GROUND = 7539;

	private static final int EZEKIEL = 16652;
	private static final int ANIMATED_SWORD = 16653;
	private static final int UNDEAD_BINDER = 16670;
	private static final int VOID_SIPHON = 16679;
	private static final int VOID_AUGMENTER = 16680;
	private static final int JUDGE_OF_YAMA = 14180;

	private MonsterRules()
	{
	}

	/** On the Judge of Yama "multi-hitting weapons will only hit once" (OSRS Wiki, Yama/Strategies). */
	static boolean firstHitOnly(int npcId)
	{
		return npcId == JUDGE_OF_YAMA;
	}

	/**
	 * Magic damage dealt to Ezekiel "is reduced by roughly 85%" (OSRS Wiki, Ezekiel): the number itself is not published. On
	 * an Undead binder the most magic hits goes by the magic attack bonus, and "the exact formula for damage is unknown"
	 * (OSRS Wiki, Undead binder; ranged is the same, and has no figure on it by the table).
	 */
	static boolean magicNotKnown(int npcId)
	{
		return npcId == EZEKIEL || npcId == UNDEAD_BINDER;
	}

	/**
	 * What a hit that lands deals at least: on an Undead binder "the player's maximum hit minus 3" (OSRS Wiki, Undead
	 * binder); 0 for no such rule.
	 */
	static long leastHit(int npcId, long maxHit)
	{
		return npcId == UNDEAD_BINDER ? Math.max(0, maxHit - 3) : 0;
	}

	/**
	 * Whether every attack of this type deals its max hit while its attack bonus is the player's highest: ranged on Ocellus's
	 * Void Siphons, magic on his Void Augmenters (OSRS Wiki, The Fractured Archive/Strategies, Void Siphon, Void Augmenter).
	 *
	 * @param highestAttackBonus as {@link WornBonuses#highestAttackBonus} has it, a Tumeken's shadow's not multiplied
	 */
	static boolean takesMaxHitAtHighest(int npcId, String attackType, String highestAttackBonus)
	{
		return (npcId == VOID_SIPHON && "ranged".equalsIgnoreCase(attackType) || npcId == VOID_AUGMENTER && "magic".equalsIgnoreCase(attackType))
			&& attackType.equalsIgnoreCase(highestAttackBonus);
	}

	/** Whether a spell of this element always deals its max hit: wind spells on Ezekiel's swords (OSRS Wiki, Animated Sword). */
	static boolean takesMaxSpell(int npcId, String element)
	{
		return npcId == ANIMATED_SWORD && "air".equals(element);
	}

	/**
	 * What does not hurt a monster, in the letters of the table, where a monster that flies has the one for melee without a
	 * polearm whatever its form. With their health low Vespula and the Vespine soldiers drop to the ground: melee reaches
	 * them there, and a soldier is immune to ranged (OSRS Wiki, Vespine soldier and Chambers of Xeric/Strategies). The
	 * Nylocas of the waves take only the style of their colour (Theatre of Blood/Strategies): it is told here and not in the
	 * table, because the versions of the plugin before this rule read the same table and would point at another weapon.
	 */
	static String immunity(int npcId, String letters)
	{
		if (npcId == VESPULA_ON_THE_GROUND)
		{
			return letters.replace("f", "");
		}
		if (waveNylocas(npcId))
		{
			// their ids go by threes: Ischyros (melee), Toxobolos (ranged), Hagios (magic)
			int colour = (npcId - (npcId < 10000 ? 8342 : npcId < 10790 ? 10774 : 10791)) % 3;
			return colour == 0 ? "rg" : colour == 1 ? "Mg" : "Mr";
		}
		return npcId == VESPINE_SOLDIER_ON_THE_GROUND ? letters.replace("f", "r") : letters;
	}

	/** The Nylocas of the Theatre of Blood's waves, small and big, that wait or attack: normal, Entry and Hard Mode. */
	static boolean waveNylocas(int npcId)
	{
		return npcId >= 8342 && npcId <= 8353 || npcId >= 10774 && npcId <= 10785 || npcId >= 10791 && npcId <= 10802;
	}

	/**
	 * What is left of a hit when a monster takes only a part of it, rounded down. With keepsOne, a hit of 1 or more
	 * never goes under 1 (OSRS Wiki, Kraken and Tekton); without it, a small hit can come to 0 (OSRS Wiki, Zogre and
	 * Skogre).
	 */
	static long share(long hit, int numerator, int denominator, boolean keepsOne)
	{
		long left = hit * numerator / denominator;
		return keepsOne && hit >= 1 ? Math.max(left, 1) : left;
	}

	/**
	 * {over, least, most} for a monster whose hits over a limit are rolled again, evenly, from least to most (OSRS
	 * Wiki, Maximum damage cap); null for any other. The array is shared: only read it.
	 */
	static int[] rollsAgain(String monster)
	{
		if ("Zulrah".equalsIgnoreCase(monster))
		{
			return ZULRAH;
		}
		if ("Fragment of Seren".equalsIgnoreCase(monster))
		{
			return FRAGMENT_OF_SEREN;
		}
		return null;
	}

	/**
	 * The same for Verzik Vitur's first phase; combatClass is "melee", "ranged" or "magic", and anything else gives
	 * null. The Dawnbringer is apart from this limit: the caller leaves it out.
	 */
	static int[] verzikFirstPhase(String combatClass)
	{
		if ("melee".equalsIgnoreCase(combatClass))
		{
			return VERZIK_MELEE;
		}
		if ("ranged".equalsIgnoreCase(combatClass) || "magic".equalsIgnoreCase(combatClass))
		{
			return VERZIK_RANGED_AND_MAGIC;
		}
		return null;
	}

	/**
	 * The most a hit on the Hueycoatl's tail deals, higher when crush is the player's highest attack bonus. No page
	 * says that a hit over it is rolled again, so it deals the cap (OSRS Wiki, Maximum damage cap and The Hueycoatl).
	 */
	static int hueycoatlTail(boolean crushIsHighest)
	{
		return crushIsHighest ? 9 : 4;
	}

	/**
	 * What a missed hit on the Hueycoatl's tail deals: 1 when crush is the player's highest attack bonus, which rounds
	 * missed hits up, and nothing otherwise (OSRS Wiki, The Hueycoatl/Strategies).
	 */
	static int hueycoatlTailMissed(boolean crushIsHighest)
	{
		return crushIsHighest ? 1 : 0;
	}

	/**
	 * The mean of what a hit deals once it is rolled again when it is over the limit. The rule is {over, least, most};
	 * a null one, of a monster without a limit, leaves the hit as it is.
	 */
	static double afterRollingAgain(long hit, int[] rule)
	{
		if (rule == null || hit <= rule[0])
		{
			return hit;
		}
		// every number from least to most is as likely, so the mean is halfway between them
		return (rule[1] + rule[2]) / 2.0;
	}

	/** Whether it is a Tormented Demon, which has a fire shield (OSRS Wiki, Tormented Demon). */
	static boolean fireShield(String monster)
	{
		return "Tormented Demon".equalsIgnoreCase(monster);
	}

	/**
	 * What the fire shield leaves of a hit it does not spare, as {numerator, denominator}: it takes 20% off, except from
	 * demonbane weapons, demonbane spells and abyssal weapons (OSRS Wiki, Tormented Demon). The page gives no least hit,
	 * so a hit of 1 comes to 0. The array is shared: only read it.
	 */
	static int[] fireShieldShare()
	{
		return FIRE_SHIELD;
	}

	/** Whether it is one of the araxytes that some attacks always deal their max hit to. */
	static boolean araxyte(String monster)
	{
		return "Acidic Araxyte".equalsIgnoreCase(monster)
			|| "Mirrorback Araxyte".equalsIgnoreCase(monster)
			|| "Ruptura Araxyte".equalsIgnoreCase(monster);
	}

	/**
	 * Whether an attack always deals its max hit to one of those araxytes (OSRS Wiki, Acidic Araxyte, Mirrorback
	 * Araxyte and Ruptura Araxyte). It is about attacks with the weapon, not about a spell cast while holding it.
	 *
	 * @param attackType "stab", "slash", "crush" or "ranged"
	 * @param heavyRanged whether the weapon is a crossbow or a ballista
	 * @param highestAttackBonus the player's highest attack bonus, in the same words and "magic", or null
	 */
	static boolean araxyteTakesMaxHit(String weapon, String attackType, boolean heavyRanged, String highestAttackBonus)
	{
		if ("Noxious halberd".equalsIgnoreCase(weapon))
		{
			return true;
		}
		if ("crush".equalsIgnoreCase(attackType))
		{
			return "crush".equalsIgnoreCase(highestAttackBonus);
		}
		return heavyRanged && "ranged".equalsIgnoreCase(attackType) && "ranged".equalsIgnoreCase(highestAttackBonus);
	}

	/**
	 * Whether it is one of the Respiratory systems of the Abyssal Sire, where a hit is at least half the max hit (OSRS
	 * Wiki, Respiratory system).
	 */
	static boolean halfAtLeast(String monster)
	{
		return RESPIRATORY_SYSTEM.equalsIgnoreCase(monster);
	}

	/**
	 * The least hit there. The page does not give the rounding of the half: it is rounded down, as the game's other
	 * steps are.
	 */
	static long halfOf(long maxHit)
	{
		return maxHit / 2;
	}

	/**
	 * Whether any hit that lands with a demonbane weapon kills it (OSRS Wiki, Respiratory system). Holy water does not:
	 * the caller leaves it out.
	 */
	static boolean diesToDemonbane(String monster)
	{
		return RESPIRATORY_SYSTEM.equalsIgnoreCase(monster);
	}

	static boolean corporealBeast(String monster)
	{
		return "Corporeal Beast".equalsIgnoreCase(monster);
	}

	/**
	 * Whether the Corporeal Beast takes only half of the hit (OSRS Wiki, Corporeal Beast). Magic deals all of it, and
	 * so does a corpbane weapon on a stab style; everything else is halved, ranged too.
	 */
	static boolean corporealBeastHalves(String attackType, boolean corpbaneWeapon)
	{
		if ("magic".equalsIgnoreCase(attackType))
		{
			return false;
		}
		return !corpbaneWeapon || !"stab".equalsIgnoreCase(attackType);
	}

	/** The magic attack bonus a freeze is guaranteed from, by the npc id; 0 for none. */
	static int guaranteedFreezeBonus(int npcId)
	{
		switch (npcId)
		{
			// OSRS Wiki, Nylocas Matomenos: the Maiden's (normal, Entry and Hard Mode). The ones of Verzik's fight
			// share the name, under other ids, and have no such rule
			case 8366:
			case 10820:
			case 10828:
			// OSRS Wiki, Fremennik warband archer, Fremennik warband seer and Fremennik warband berserker
			case 12814:
			case 12815:
			case 12816:
				return 140;
			case XARTH_CORPSE:
				return 75;
			default:
				return 0;
		}
	}

	/** Whether water spells hold it as ice spells do (OSRS Wiki, Corpse (Xarth)). */
	static boolean waterHolds(int npcId)
	{
		return npcId == XARTH_CORPSE;
	}

	/**
	 * Whether every attack of this type ("stab", "slash", "crush", "ranged" or "magic") deals its max hit to this npc. On
	 * a doused corpse of Xarth's fight, crush and light ranged do; the page says nothing of the other types, which hit it
	 * as they hit any monster (OSRS Wiki, Corpse (Xarth)).
	 *
	 * @param lightRanged whether the weapon is what the game calls light ranged: darts, knives, thrownaxes, the blowpipe
	 */
	static boolean dousedTakesMaxHit(int npcId, String attackType, boolean lightRanged)
	{
		if (npcId != XARTH_CORPSE_DOUSED)
		{
			return false;
		}
		return "crush".equalsIgnoreCase(attackType) || (lightRanged && "ranged".equalsIgnoreCase(attackType));
	}

	/**
	 * Whether every attack of this type deals its max hit to this npc: a doused corpse of Xarth's fight ({@link
	 * #dousedTakesMaxHit}), the husks and the weakened parasites of Phosani's Nightmare with crush (OSRS Wiki, Phosani's
	 * Nightmare) and Ba-Ba's baboons with anything (OSRS Wiki, Baboon).
	 */
	static boolean takesMaxHit(int npcId, String attackType, boolean lightRanged)
	{
		switch (npcId)
		{
			case 9466: // Husk (Phosani's Nightmare), magic
			case 9467: // Husk (Phosani's Nightmare), ranged
			case 9469: // Parasite (Phosani's Nightmare), weakened
				return "crush".equalsIgnoreCase(attackType);
			case 11781: // Baboon, of Ba-Ba's fight
				return true;
			default:
				return dousedTakesMaxHit(npcId, attackType, lightRanged);
		}
	}

	/**
	 * The least that a spell of this element ("air", "water", "earth", "fire" or null) deals to this npc when it lands; 0
	 * for no such rule. The water spell that douses a corpse of Xarth's fight and the fire spell that sets a doused one
	 * alight again deal at least 40% of the max hit (OSRS Wiki, Corpse (Xarth)). It is rounded down, which the page says
	 * only of water. No page tells of a least hit of water on a doused one, or of fire on one that is not.
	 */
	static long leastSpellHit(int npcId, String element, long maxHit)
	{
		boolean douses = npcId == XARTH_CORPSE && "water".equalsIgnoreCase(element);
		boolean setsAlight = npcId == XARTH_CORPSE_DOUSED && "fire".equalsIgnoreCase(element);
		return douses || setsAlight ? maxHit * 2 / 5 : 0;
	}

	/**
	 * The chance, 0.3 to 1, that a spell lands on one of the Royal Titans' elementals (OSRS Wiki, Ice elemental (Royal
	 * Titans) and Fire elemental (Royal Titans)): the magic attack bonus plus 30, in percent, and at least 30%. The
	 * Void mage set multiplies it by 1.45, so that a bonus of 39 is enough for 100%. Wind Strike always lands, whatever
	 * the bonus is.
	 */
	static double titanElementalChance(int magicAttackBonus, boolean voidMage, boolean windStrike)
	{
		if (windStrike)
		{
			return 1;
		}
		// the least 30% comes first, so the Void mage set multiplies it too
		double chance = (Math.max(magicAttackBonus, 0) + 30) / 100.0;
		return Math.min(voidMage ? chance * 1.45 : chance, 1);
	}

	/**
	 * Whether its magic defence is rolled with its Defence level, not its Magic level. Its magic defence bonus counts as
	 * usual. The page names only these three (OSRS Wiki, Magic).
	 */
	static boolean magicDefenceFromDefence(String monster)
	{
		return "Verzik Vitur".equalsIgnoreCase(monster)
			|| "Ice demon".equalsIgnoreCase(monster)
			|| "Xarth".equalsIgnoreCase(monster);
	}

	/**
	 * What a Guardian takes of a hit rolled, as {numerator, denominator} (OSRS Wiki, Guardian (Chambers of Xeric)):
	 * (50 + Mining level + P) / 150, P being the Mining level the pickaxe needs, 61 at most. Only pickaxes hurt it, so
	 * the numerator is 0 for pickaxeLevel 0 (no pickaxe, or one that is not listed). It goes to share without keepsOne,
	 * which would still deal 1 there.
	 */
	static int[] guardianShare(int miningLevel, int pickaxeLevel)
	{
		int numerator = pickaxeLevel <= 0 ? 0 : 50 + miningLevel + Math.min(pickaxeLevel, 61);
		return new int[]{numerator, 150};
	}
}
