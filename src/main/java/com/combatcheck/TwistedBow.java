/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * What the target's magic makes of the Twisted bow's accuracy and damage, in percent of a plain bow with the same bonuses:
 * at 100 they are the same (OSRS Wiki, Twisted bow).
 *
 * <p>The page does not say how the formula is rounded. Here every division drops its fraction, as in the steps of the wiki's
 * Damage per second pages: the page's (10 x 3 x M) / 10 is then just 3 x M, and the accuracy is at its cap of 140% from 240
 * Magic on, where the page says 244.
 */
final class TwistedBow
{
	private TwistedBow()
	{
	}

	/** Percent of a plain bow's accuracy. magic: the higher of the target's Magic level and magic accuracy bonus. */
	static int accuracyPercent(int magic, boolean chambersOfXeric)
	{
		int m = counted(magic, chambersOfXeric);
		int gap = 3 * m / 10 - 100;
		return within(140 + (3 * m - 10) / 100 - gap * gap / 100, 140);
	}

	/** Percent of a plain bow's damage, by the same magic. */
	static int damagePercent(int magic, boolean chambersOfXeric)
	{
		int m = counted(magic, chambersOfXeric);
		int gap = 3 * m / 10 - 140;
		return within(250 + (3 * m - 14) / 100 - gap * gap / 100, 250);
	}

	/** Magic counts up to 350 in the Chambers of Xeric, up to 250 elsewhere. The page has none below 0: it is taken as 0. */
	private static int counted(int magic, boolean chambersOfXeric)
	{
		return Math.max(0, Math.min(chambersOfXeric ? 350 : 250, magic));
	}

	/** The page keeps both percentages between 0 and a cap. */
	private static int within(int percent, int cap)
	{
		return Math.max(0, Math.min(cap, percent));
	}
}
