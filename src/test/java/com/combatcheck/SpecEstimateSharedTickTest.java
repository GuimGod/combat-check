/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import net.runelite.api.HitsplatID;
import org.junit.Test;

/** Special attacks of more than one player at once, and hitsplats of others on the tick one lands ({@link SpecEstimate}). */
public class SpecEstimateSharedTickTest
{
	private static final int MAUL = 11124;
	private static final int MAUL_ITEM = 21003;

	/** Two players' special attacks land on the same tick: both are counted. */
	@Test
	public void twoOnTheSameTickAreBothCounted()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		assertTrue(e.seen(100, 7, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
		assertTrue(e.seen(100, 8, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
		e.hitsplat(102, npc, 30, HitsplatID.DAMAGE_OTHER, false);
		e.hitsplat(102, npc, 12, HitsplatID.DAMAGE_OTHER, false);
		List<SpecEstimate.Landed> both = e.resolve(102);
		assertEquals(2, both.size());
		assertEquals(7, both.get(0).playerId);
		assertEquals(8, both.get(1).playerId);
	}

	/** One player's message takes out their own special attack only: the other one's still waits for its hit. */
	@Test
	public void aMessageLeavesTheOthersWaiting()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		assertTrue(e.seen(100, 7, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
		assertTrue(e.seen(100, 8, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
		e.partySpec(7);
		e.hitsplat(102, npc, 30, HitsplatID.DAMAGE_OTHER, false);
		List<SpecEstimate.Landed> left = e.resolve(102);
		assertEquals(1, left.size());
		assertEquals(8, left.get(0).playerId);
	}

	/** On Tekton a miss counts too, but a 0 beside another hit may be anyone's: nothing is counted. */
	@Test
	public void onTektonAZeroBesideAHitTellsNothing()
	{
		Object tekton = new Object();
		SpecEstimate e = new SpecEstimate();
		e.bgs(true);
		assertTrue(e.seen(100, 7, false, MAUL, 0, MAUL_ITEM, 5, tekton, true));
		e.hitsplat(102, tekton, 0, HitsplatID.BLOCK_OTHER, false);
		e.hitsplat(102, tekton, 25, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(102).isEmpty());
		assertTrue(e.seen(110, 8, false, 7642, 0, 11804, 5, tekton, true));
		e.hitsplat(111, tekton, 0, HitsplatID.BLOCK_OTHER, false);
		e.hitsplat(111, tekton, 25, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(111).isEmpty());
	}

	/** Another world: the game's indexes are other players', so nobody is known to send through the party any more. */
	@Test
	public void anotherWorldForgetsWhoSends()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		e.partySpec(7);
		assertFalse(e.seen(100, 7, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
		e.clear();
		assertTrue(e.seen(110, 7, false, MAUL, 0, MAUL_ITEM, 5, npc, false));
	}
}
