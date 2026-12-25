/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** The formula of the OSRS Wiki's page "Twisted bow" (15385385), worked out by hand with no fractions. */
public class TwistedBowTest
{
	@Test
	public void accuracyHasTheValuesOfTheFormula()
	{
		// 140 - 10 / 100 - 100^2 / 100 = 140 - 0 - 100
		assertEquals(40, TwistedBow.accuracyPercent(0, false));
		// 140 - 7 / 100 - 100^2 / 100: a tenth of 3 is 0
		assertEquals(40, TwistedBow.accuracyPercent(1, false));
		// 140 + 290 / 100 - 70^2 / 100 = 140 + 2 - 49
		assertEquals(93, TwistedBow.accuracyPercent(100, false));
		// 140 + 590 / 100 - 40^2 / 100 = 140 + 5 - 16
		assertEquals(129, TwistedBow.accuracyPercent(200, false));
		// 140 + 707 / 100 - 29^2 / 100 = 140 + 7 - 8
		assertEquals(139, TwistedBow.accuracyPercent(239, false));
	}

	@Test
	public void damageHasTheValuesOfTheFormula()
	{
		// 250 - 14 / 100 - 140^2 / 100 = 250 - 0 - 196
		assertEquals(54, TwistedBow.damagePercent(0, false));
		// 250 + 286 / 100 - 110^2 / 100 = 250 + 2 - 121
		assertEquals(131, TwistedBow.damagePercent(100, false));
		// 250 + 586 / 100 - 80^2 / 100 = 250 + 5 - 64
		assertEquals(191, TwistedBow.damagePercent(200, false));
		// 250 + 715 / 100 - 68^2 / 100 = 250 + 7 - 46
		assertEquals(211, TwistedBow.damagePercent(243, false));
	}

	/** The page has the accuracy at its cap of 140% from 244 Magic on. */
	@Test
	public void accuracyStaysAtItsCap()
	{
		for (int magic = 240; magic <= 400; magic++)
		{
			assertEquals(140, TwistedBow.accuracyPercent(magic, false));
			assertEquals(140, TwistedBow.accuracyPercent(magic, true));
		}
	}

	/** The page: the damage's cap of 250% is "never reached". */
	@Test
	public void damageNeverReachesItsCap()
	{
		for (int magic = 0; magic <= 1000; magic++)
		{
			assertTrue(TwistedBow.damagePercent(magic, false) < 250);
			assertTrue(TwistedBow.damagePercent(magic, true) < 250);
		}
	}

	@Test
	public void magicCountsUpTo250OutsideTheChambersOfXeric()
	{
		// 250 + 736 / 100 - 65^2 / 100 = 250 + 7 - 42
		for (int magic : new int[]{250, 251, 350, Integer.MAX_VALUE})
		{
			assertEquals(215, TwistedBow.damagePercent(magic, false));
		}
	}

	@Test
	public void magicCountsUpTo350InTheChambersOfXeric()
	{
		assertEquals(215, TwistedBow.damagePercent(250, true));
		// 250 + 886 / 100 - 50^2 / 100 = 250 + 8 - 25
		assertEquals(233, TwistedBow.damagePercent(300, true));
		// 250 + 1036 / 100 - 35^2 / 100 = 250 + 10 - 12
		for (int magic : new int[]{350, 351, Integer.MAX_VALUE})
		{
			assertEquals(248, TwistedBow.damagePercent(magic, true));
		}
	}

	@Test
	public void magicBelowZeroCountsAsZero()
	{
		for (int magic : new int[]{-1, -64, Integer.MIN_VALUE})
		{
			assertEquals(40, TwistedBow.accuracyPercent(magic, false));
			assertEquals(54, TwistedBow.damagePercent(magic, true));
		}
	}

	@Test
	public void moreMagicIsNeverLess()
	{
		for (int magic = 1; magic <= 350; magic++)
		{
			assertTrue(TwistedBow.accuracyPercent(magic, true) >= TwistedBow.accuracyPercent(magic - 1, true));
			assertTrue(TwistedBow.damagePercent(magic, true) >= TwistedBow.damagePercent(magic - 1, true));
		}
	}

	@Test
	public void theChambersOfXericChangeNothingUpTo250Magic()
	{
		for (int magic = 0; magic <= 250; magic++)
		{
			assertEquals(TwistedBow.accuracyPercent(magic, false), TwistedBow.accuracyPercent(magic, true));
			assertEquals(TwistedBow.damagePercent(magic, false), TwistedBow.damagePercent(magic, true));
		}
	}
}
