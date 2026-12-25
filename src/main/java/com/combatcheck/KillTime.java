/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How many attacks a kill takes, on average. The OSRS Wiki has no page for it: it is plain probability, with every attack
 * alike and on its own. A damage is an array: at index d, the chance that one attack deals exactly d. They add up to 1.
 */
final class KillTime
{
	/** The most hitpoints a kill is worked out for: above it the waste of the last hit is nothing, and the work is long. */
	static final int MOST_HITPOINTS = 10000;

	/** How many damages keep their answers: some three times the 28 weapons a player can carry. */
	private static final int DAMAGES_KEPT = 100;

	/**
	 * The last damages asked for, each with its mean number of attacks by hitpoints, from 0 up. The same questions come
	 * back on every tick, and once a monster has lost hitpoints its answer is in the same array. These arrays never change.
	 */
	private static final Map<Damage, double[]> ANSWERS = Collections.synchronizedMap(
		new LinkedHashMap<Damage, double[]>(16, 0.75f, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<Damage, double[]> eldest)
			{
				return size() > DAMAGES_KEPT;
			}
		});

	private KillTime()
	{
	}

	/** A damage as the key of a map: equal to another with the same chances. */
	private static final class Damage
	{
		private final double[] chances;

		private Damage(double[] chances)
		{
			this.chances = chances;
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Damage && Arrays.equals(chances, ((Damage) o).chances);
		}

		@Override
		public int hashCode()
		{
			return Arrays.hashCode(chances);
		}
	}

	/** Always this damage, or 0 for a negative one. */
	static double[] certain(int damage)
	{
		double[] chances = new double[Math.max(0, damage) + 1];
		chances[chances.length - 1] = 1;
		return chances;
	}

	/** An attack that lands with this chance and then deals {@code landed}; one that does not land deals 0. */
	static double[] withChance(double chance, double[] landed)
	{
		double[] chances = new double[landed.length];
		for (int d = 0; d < landed.length; d++)
		{
			chances[d] = chance * landed[d];
		}
		chances[0] += 1 - chance;
		return chances;
	}

	/** Two damages rolled apart and added together. */
	static double[] sum(double[] a, double[] b)
	{
		double[] chances = new double[a.length + b.length - 1];
		for (int i = 0; i < a.length; i++)
		{
			for (int j = 0; j < b.length; j++)
			{
				chances[i + j] += a[i] * b[j];
			}
		}
		return chances;
	}

	static double mean(double[] damage)
	{
		double mean = 0;
		for (int d = 1; d < damage.length; d++)
		{
			mean += d * damage[d];
		}
		return mean;
	}

	/**
	 * The mean number of attacks to take the hitpoints down; damage beyond what is left is lost. 0 for no hitpoints,
	 * infinite when an attack can never deal damage.
	 */
	static double hitsToKill(double[] damage, int hitpoints)
	{
		if (hitpoints <= 0)
		{
			return 0;
		}
		double deals = 0;
		for (int d = 1; d < damage.length; d++)
		{
			deals += damage[d];
		}
		if (!(deals > 0))
		{
			return Double.POSITIVE_INFINITY;
		}
		double[] attacks = ANSWERS.getOrDefault(new Damage(damage), new double[1]);
		if (attacks.length <= hitpoints)
		{
			// Two threads may both do this work: they get the same numbers, and neither waits for the other.
			attacks = upTo(hitpoints, attacks, damage, deals);
			// a copy, for the caller may change its array
			ANSWERS.put(new Damage(damage.clone()), attacks);
		}
		return attacks[hitpoints];
	}

	/**
	 * Goes on from the answers for fewer hitpoints. The mean is one attack, and then the mean for what each damage leaves.
	 * A damage of 0 leaves everything, so the mean is on both sides: solved for it, the rest is divided by the chance of
	 * dealing damage at all ({@code deals}).
	 */
	private static double[] upTo(int hitpoints, double[] fewer, double[] damage, double deals)
	{
		double[] attacks = Arrays.copyOf(fewer, hitpoints + 1);
		for (int left = fewer.length; left <= hitpoints; left++)
		{
			double sum = 1;
			for (int d = Math.min(damage.length, left) - 1; d > 0; d--)
			{
				sum += damage[d] * attacks[left - d];
			}
			attacks[left] = sum / deals;
		}
		return attacks;
	}
}
