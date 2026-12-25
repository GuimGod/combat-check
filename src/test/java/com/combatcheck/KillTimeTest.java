/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/** Plain probability, on cases that can be worked out by hand. */
public class KillTimeTest
{
	private static final double EXACT = 1e-9;

	@Test
	public void certain()
	{
		assertArrayEquals(new double[]{0, 0, 0, 1}, KillTime.certain(3), 0);
		assertArrayEquals(new double[]{1}, KillTime.certain(0), 0);
		assertArrayEquals(new double[]{1}, KillTime.certain(-5), 0);
	}

	/** A quarter lands, for 0 or 2: 2 comes an eighth of the times. */
	@Test
	public void withChance()
	{
		double[] landed = {0.5, 0, 0.5};
		assertArrayEquals(new double[]{0.875, 0, 0.125}, KillTime.withChance(0.25, landed), EXACT);
		assertArrayEquals(new double[]{0.5, 0, 0.5}, landed, 0);
		assertArrayEquals(landed, KillTime.withChance(1, landed), EXACT);
		assertArrayEquals(new double[]{1, 0, 0}, KillTime.withChance(0, landed), EXACT);
	}

	/** Two coins, and a coin with a die of 1 to 3. */
	@Test
	public void sum()
	{
		assertArrayEquals(new double[]{0.25, 0.5, 0.25}, KillTime.sum(even(0, 1), even(0, 1)), EXACT);
		assertArrayEquals(new double[]{0, 1 / 6d, 2 / 6d, 2 / 6d, 1 / 6d}, KillTime.sum(even(0, 1), even(1, 3)), EXACT);
		assertArrayEquals(KillTime.certain(7), KillTime.sum(KillTime.certain(3), KillTime.certain(4)), EXACT);
	}

	@Test
	public void mean()
	{
		assertEquals(12, KillTime.mean(KillTime.certain(12)), EXACT);
		assertEquals(25, KillTime.mean(even(0, 50)), EXACT);
		assertEquals(10, KillTime.mean(KillTime.withChance(0.4, even(0, 50))), EXACT);
		assertEquals(35, KillTime.mean(KillTime.sum(even(0, 50), even(0, 20))), EXACT);
		assertEquals(0, KillTime.mean(KillTime.certain(0)), 0);
	}

	/** Always 10: a hundred hitpoints are ten attacks, and one more needs another. */
	@Test
	public void alwaysTheSameDamage()
	{
		double[] ten = KillTime.certain(10);
		assertEquals(1, KillTime.hitsToKill(ten, 1), EXACT);
		assertEquals(1, KillTime.hitsToKill(ten, 10), EXACT);
		assertEquals(2, KillTime.hitsToKill(ten, 11), EXACT);
		assertEquals(10, KillTime.hitsToKill(ten, 100), EXACT);
		assertEquals(11, KillTime.hitsToKill(ten, 101), EXACT);
	}

	/** One that lands a quarter of the times takes four times the attacks. */
	@Test
	public void missesOnlyTakeTime()
	{
		assertEquals(40, KillTime.hitsToKill(KillTime.withChance(0.25, KillTime.certain(10)), 100), EXACT);
		for (int hitpoints : new int[]{1, 7, 60, 333})
		{
			double landed = KillTime.hitsToKill(even(1, 50), hitpoints);
			assertEquals(4 * landed, KillTime.hitsToKill(KillTime.withChance(0.25, even(1, 50)), hitpoints), EXACT);
		}
	}

	/**
	 * 1 or 2, as often: for 1 hitpoint one attack, for 2 it is 1 + 1/2, for 3 it is 1 + (1.5 + 1) / 2 and for 4 it is
	 * 1 + (2.25 + 1.5) / 2. For any number h, (6h + 2 - 2 (-1/2)^h) / 9.
	 */
	@Test
	public void oneOrTwo()
	{
		double[] damage = even(1, 2);
		assertEquals(1, KillTime.hitsToKill(damage, 1), EXACT);
		assertEquals(1.5, KillTime.hitsToKill(damage, 2), EXACT);
		assertEquals(2.25, KillTime.hitsToKill(damage, 3), EXACT);
		assertEquals(2.875, KillTime.hitsToKill(damage, 4), EXACT);
		for (int hitpoints : new int[]{5, 6, 17, 500})
		{
			double byHand = (6 * hitpoints + 2 - 2 * Math.pow(-0.5, hitpoints)) / 9;
			assertEquals(byHand, KillTime.hitsToKill(damage, hitpoints), EXACT);
		}
	}

	/**
	 * Any damage from 0 to 50 as often, up to 51 hitpoints: each hitpoint more adds a fiftieth of the attacks, from 51/50
	 * for one, so h of them are (51/50)^h.
	 */
	@Test
	public void anyDamageUpToTheMaxHit()
	{
		for (int hitpoints = 1; hitpoints <= 51; hitpoints++)
		{
			assertEquals(Math.pow(51 / 50d, hitpoints), KillTime.hitsToKill(even(0, 50), hitpoints), EXACT);
		}
	}

	/**
	 * With far more hitpoints than the max hit, what is lost on the last hit has a mean of its own: with S the mean of the
	 * squares of the damage and M its mean, (S / M - 1) / 2.
	 */
	@Test
	public void wasteOfTheLastHit()
	{
		double[] damage = KillTime.withChance(0.7, KillTime.sum(even(0, 40), even(0, 25)));
		double squares = 0;
		for (int d = 0; d < damage.length; d++)
		{
			squares += (double) d * d * damage[d];
		}
		double mean = KillTime.mean(damage);
		double waste = (squares / mean - 1) / 2;
		for (int hitpoints : new int[]{2000, KillTime.MOST_HITPOINTS})
		{
			assertEquals((hitpoints + waste) / mean, KillTime.hitsToKill(damage, hitpoints), 1e-6);
		}
	}

	@Test
	public void noHitpoints()
	{
		assertEquals(0, KillTime.hitsToKill(KillTime.certain(10), 0), 0);
		assertEquals(0, KillTime.hitsToKill(KillTime.certain(10), -1), 0);
		assertEquals(0, KillTime.hitsToKill(KillTime.certain(0), 0), 0);
	}

	@Test
	public void neverDealsDamage()
	{
		assertEquals(Double.POSITIVE_INFINITY, KillTime.hitsToKill(KillTime.certain(0), 1), 0);
		assertEquals(Double.POSITIVE_INFINITY, KillTime.hitsToKill(KillTime.withChance(0, even(0, 50)), 100), 0);
		assertEquals(Double.POSITIVE_INFINITY, KillTime.hitsToKill(KillTime.withChance(0.5, KillTime.certain(0)), 100), 0);
	}

	/** The most the plugin asks for. */
	@Test
	public void mostHitpoints()
	{
		assertEquals(10000, KillTime.MOST_HITPOINTS);
		assertEquals(10000, KillTime.hitsToKill(KillTime.certain(1), KillTime.MOST_HITPOINTS), 1e-6);
		assertEquals(50, KillTime.hitsToKill(KillTime.certain(200), KillTime.MOST_HITPOINTS), EXACT);
	}

	/** The answers that are kept do not depend on what was asked before, more hitpoints or fewer. */
	@Test
	public void anyOrderOfHitpoints()
	{
		double[] damage = KillTime.withChance(0.5, KillTime.certain(3));
		for (int hitpoints : new int[]{30, 3, 300, 31, 299, 1, 301, 30, 300})
		{
			assertEquals(2 * ((hitpoints + 2) / 3), KillTime.hitsToKill(damage, hitpoints), EXACT);
		}
	}

	/** An array that the caller changes later is another damage, and the one it was keeps its answer. */
	@Test
	public void changedArray()
	{
		double[] damage = {0, 0, 0, 0, 0, 1};
		assertEquals(20, KillTime.hitsToKill(damage, 100), EXACT);
		damage[5] = 0;
		damage[2] = 1;
		assertEquals(50, KillTime.hitsToKill(damage, 100), EXACT);
		assertEquals(20, KillTime.hitsToKill(KillTime.certain(5), 100), EXACT);
	}

	/** Far more damages than are kept, twice over. */
	@Test
	public void manyDamages()
	{
		for (int round = 0; round < 2; round++)
		{
			for (int damage = 1; damage <= 1000; damage++)
			{
				assertEquals((1000 + damage - 1) / damage, KillTime.hitsToKill(KillTime.certain(damage), 1000), EXACT);
			}
		}
	}

	@Test
	public void manyThreads() throws Exception
	{
		ExecutorService threads = Executors.newFixedThreadPool(4);
		try
		{
			Future<?>[] jobs = new Future<?>[4];
			for (int job = 0; job < jobs.length; job++)
			{
				int first = job;
				jobs[job] = threads.submit(() ->
				{
					for (int i = 0; i < 4000; i++)
					{
						int damage = 1 + (first + i) % 150;
						int hitpoints = 1 + (first * 31 + i * 17) % 900;
						double attacks = KillTime.hitsToKill(KillTime.certain(damage), hitpoints);
						assertEquals((hitpoints + damage - 1) / damage, attacks, EXACT);
					}
				});
			}
			for (Future<?> job : jobs)
			{
				job.get(1, TimeUnit.MINUTES);
			}
		}
		finally
		{
			threads.shutdownNow();
		}
		assertTrue(threads.awaitTermination(1, TimeUnit.MINUTES));
	}

	/** Each damage from one to the other, as often. */
	private static double[] even(int from, int to)
	{
		double[] damage = new double[to + 1];
		Arrays.fill(damage, from, to + 1, 1d / (to - from + 1));
		return damage;
	}
}
