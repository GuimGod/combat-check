/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * The melee damage formula, reduced to what differs between the attack styles of one weapon:
 * the attack bonus and the monster's defence for the style's damage type, the stance, and the
 * few effects that only apply to one damage type. Everything that multiplies all the styles
 * alike (Slayer helmet, Salve amulet, a weapon hitting several times) is left out, so the
 * result is a score to compare styles with, not a DPS figure.
 *
 * <p>The levels and the order of the bonuses follow the OSRS Wiki DPS calculator; the chance is {@link HitChance}'s, and the
 * monsters' own rules are {@link MonsterRules}'s. The tests compare the best style with the calculator's over a few thousand
 * weapon and monster pairs.
 */
final class StyleCalc
{
	static final String STAB = "stab";
	static final String SLASH = "slash";
	static final String CRUSH = "crush";

	/** The player and the monster, as far as the comparison needs them. */
	static final class Input
	{
		/** Boosted Attack and Strength levels. */
		int attackLevel;
		int strengthLevel;
		/** Prayer multipliers as percentages: 100 for none, 120 and 123 for Piety. */
		int prayerAttack = 100;
		int prayerStrength = 100;
		/** Worn attack bonuses and melee strength bonus. */
		int stab;
		int slash;
		int crush;
		int strength;
		/** Inquisitor's pieces worn, weighted as the game does: helm 1, hauberk 2, plateskirt 2. */
		int inquisitor;
		/** Osmumten's fang: rolls accuracy twice on stab, and narrows its damage range with every style. */
		boolean fang;
		/** A weapon that hits twice, up to half the max each ({@link WeaponKinds#twoHits}). */
		boolean twoHits;
		/** A weapon that deals full damage to the Corporeal Beast on stab ({@link WeaponKinds#corpbane}). */
		boolean corpbane;

		int defenceLevel;
		int defenceStab;
		int defenceSlash;
		int defenceCrush;
		/** The Corporeal Beast, which takes half of most hits ({@link MonsterRules#corporealBeastHalves}). */
		boolean corporealBeast;
		/** A monster every attack lands on, whatever the style (the Doom's shield and burrow). */
		boolean alwaysHit;
		/**
		 * The share of the attacks that meet the monster without defence and land, the others rolling against it: the
		 * Tormented Demon's (SetCalc.Target#defencelessShare), 0 for any other.
		 */
		double defencelessShare;
		/** Slayer helmet on task or Salve amulet against the undead: multiplies the attack roll and the max hit. */
		int bonusNumerator = 1;
		int bonusDenominator = 1;
		/** What a weapon with a rule of its own does to the attack roll and to the max hit (the Dragon hunter lance on a dragon). */
		double weaponAccuracy = 1;
		double weaponDamage = 1;
		/** A demonbane weapon on a demon: its percent, and the demon's vulnerability to it ({@link WeaponKinds#withDemonbane}). */
		int demonbane;
		int demonbaneVulnerability = 100;
		/** A weapon's own rule in whole numbers, each rounded down as the calculator does (the keris partisans: 115/100, 133/100). */
		int accuracyNumerator = 1;
		int accuracyDenominator = 1;
		int damageNumerator = 1;
		int damageDenominator = 1;
		/** The whole obsidian armour with a TzHaar weapon: a tenth of the accuracy and of the max hit before the bonuses is added. */
		boolean obsidian;
		/** Added to the max hit after everything else (the Colossal blade, by the monster's size). */
		int maxAdd;
		/** The whole melee Void set: a tenth more effective Attack and Strength, rounded down, before the gear's bonus. */
		boolean voidMelee;
		/** A monster every melee attack lands on at the max hit (the calculator's ALWAYS_MAX_HIT_MONSTERS). */
		boolean alwaysMax;
		/** The ranged and magic attack bonuses worn: with the three of melee, which one is the highest. */
		int ranged;
		int magic;
		/** One of Araxxor's araxytes, which some attacks deal their max hit to ({@link MonsterRules#araxyteTakesMaxHit}). */
		boolean araxyteMax;
		/** The weapon in hand. */
		String weaponName;
		/** The monster's npc id, for a rule of one form of it alone ({@link MonsterRules#dousedTakesMaxHit}). */
		int npcId;
		/** A hit kills the monster (Scurrius's rats, the Flowers): every style deals the same, its hitpoints. */
		boolean oneHit;
		/** A monster of the Tombs of Amascut: Osmumten's fang rolls its accuracy twice the raid's way, 1 - (1 - p)^2. */
		boolean toa;
		/** The raid level the monster's defence roll is multiplied by, as (250 + it) / 250; 0 for none. */
		int defenceRollInvocation;
		/** The Hueycoatl's tail: a hit deals no more than its cap, and a miss can deal 1 ({@link MonsterRules#hueycoatlTail}). */
		boolean hueycoatlTail;
		/** Verzik's first phase: a hit over its limit is rolled again ({@link MonsterRules#verzikFirstPhase}). */
		boolean verzikP1;
	}

	private StyleCalc()
	{
	}

	static final String MELEE = "melee";
	static final String RANGED = "ranged";
	static final String MAGIC = "magic";

	static boolean melee(String type)
	{
		return STAB.equals(type) || SLASH.equals(type) || CRUSH.equals(type);
	}

	/** melee, ranged or magic for a style's damage type; null for a style that does not attack. */
	static String combatClass(String type)
	{
		return melee(type) ? MELEE : RANGED.equals(type) ? RANGED : MAGIC.equals(type) ? MAGIC : null;
	}

	/** Expected damage of one attack with this damage type and stance; 0 when the type is not melee. */
	static double expectedHit(Input in, String type, String stance)
	{
		if (!melee(type))
		{
			return 0;
		}
		double[] cm = chanceAndMax(in, type, stance);
		long max = (long) cm[1];
		// Osmumten's fang deals 15% to 85% of its max hit with every style; its double roll is for stab only
		long min = in.fang ? max * 3 / 20 : 0;
		if (in.oneHit)
		{
			// every style that can deal anything deals the monster's hitpoints: a tie
			return max - min > 0 ? 1 : 0;
		}
		String highest = WornBonuses.highestAttackBonus(in.stab, in.slash, in.crush, in.ranged, in.magic);
		if (in.alwaysMax || in.araxyteMax && MonsterRules.araxyteTakesMaxHit(in.weaponName, type, false, highest)
			|| MonsterRules.dousedTakesMaxHit(in.npcId, type, false))
		{
			return Math.max(1, max - min);
		}
		boolean crushHighest = CRUSH.equals(highest);
		int tail = MonsterRules.hueycoatlTail(crushHighest);
		int[] limit = in.verzikP1 ? MonsterRules.verzikFirstPhase(MELEE) : in.hueycoatlTail ? new int[]{tail, tail, tail} : null;
		double average = in.twoHits ? between(0, max / 2, limit) + between(0, max - max / 2, limit) : between(min, max - min, limit);
		if (in.corporealBeast && MonsterRules.corporealBeastHalves(type, in.corpbane))
		{
			average /= 2;
		}
		int missed = in.hueycoatlTail ? MonsterRules.hueycoatlTailMissed(crushHighest) : 0;
		return cm[0] * average + (1 - cm[0]) * missed * (in.twoHits ? 2 : 1);
	}

	/**
	 * Mean of a hit rolled evenly from min to max that landed, with what the monster does to a hit over its {@code limit}
	 * ({@link MonsterRules#afterRollingAgain}), null for none.
	 */
	private static double between(long min, long max, int[] limit)
	{
		if (limit == null)
		{
			return averageBetween(min, max);
		}
		if (max < min)
		{
			return 0;
		}
		double sum = 0;
		for (long h = min; h <= max; h++)
		{
			sum += MonsterRules.afterRollingAgain(Math.max(1, h), limit);
		}
		return sum / (max - min + 1);
	}

	/** The chance to hit and the max hit of one attack with this damage type and stance. */
	static double[] chanceAndMax(Input in, String type, String stance)
	{
		int attackBonus = STAB.equals(type) ? in.stab : SLASH.equals(type) ? in.slash : in.crush;
		int defenceBonus = STAB.equals(type) ? in.defenceStab : SLASH.equals(type) ? in.defenceSlash : in.defenceCrush;

		long attack = (long) in.attackLevel * in.prayerAttack / 100 + 8;
		long strength = (long) in.strengthLevel * in.prayerStrength / 100 + 8;
		if ("Accurate".equals(stance))
		{
			attack += 3;
		}
		else if ("Aggressive".equals(stance))
		{
			strength += 3;
		}
		else if ("Controlled".equals(stance))
		{
			attack += 1;
			strength += 1;
		}
		if (in.voidMelee)
		{
			attack = attack * 11 / 10;
			strength = strength * 11 / 10;
		}

		long attackRoll = attack * (attackBonus + 64);
		long max = (strength * (in.strength + 64) + 320) / 640;
		long baseRoll = attackRoll;
		long baseMax = max;
		attackRoll = attackRoll * in.bonusNumerator / in.bonusDenominator;
		max = max * in.bonusNumerator / in.bonusDenominator;
		if (in.obsidian)
		{
			// a tenth of the roll and of the max hit before the Salve amulet or the Slayer helmet (the calculator's)
			attackRoll += baseRoll / 10;
			max += baseMax / 10;
		}
		attackRoll = WeaponKinds.withDemonbane(attackRoll, in.demonbane, in.demonbaneVulnerability);
		max = WeaponKinds.withDemonbane(max, in.demonbane, in.demonbaneVulnerability);
		attackRoll = (long) (attackRoll * in.weaponAccuracy) * in.accuracyNumerator / in.accuracyDenominator;
		max = (long) (max * in.weaponDamage) * in.damageNumerator / in.damageDenominator + in.maxAdd;
		if (CRUSH.equals(type) && in.inquisitor > 0)
		{
			attackRoll = attackRoll * (200 + in.inquisitor) / 200;
			max = max * (200 + in.inquisitor) / 200;
		}
		// in the Tombs of Amascut the roll grows with the raid level, after the drains (the calculator's order)
		long defenceRoll = ToaScaling.defenceRoll((long) (in.defenceLevel + 9) * (defenceBonus + 64), in.defenceRollInvocation);

		boolean fangStab = in.fang && STAB.equals(type);
		double chance = in.alwaysHit ? 1 : fangStab ? (in.toa ? HitChance.fangInTheTombs(attackRoll, defenceRoll)
			: HitChance.fang(attackRoll, defenceRoll)) : HitChance.standard(attackRoll, defenceRoll);
		if (!in.alwaysHit && in.defencelessShare > 0)
		{
			chance = in.defencelessShare + (1 - in.defencelessShare) * chance;
		}
		return new double[]{chance, max};
	}

	/** Mean of a hit rolled evenly from min to max, where a successful hit of 0 counts as 1. */
	static double averageBetween(long min, long max)
	{
		if (max < min)
		{
			return 0;
		}
		// the ones under 1, then the others from the least to the most
		long ones = Math.max(0, Math.min(0, max) - min + 1);
		long from = min + ones;
		return (ones + (from + max) * (max - from + 1) / 2) / (double) (max - min + 1);
	}
}
