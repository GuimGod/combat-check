/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.List;
import net.runelite.api.HitsplatID;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/**
 * The special attacks of players whose specs do not come through the party, estimated from their animation and the
 * hitsplats on the monster ({@link SpecEstimate}): counted when nothing else explains them, and once when the player's own
 * message comes too.
 */
public class SpecEstimateTest
{
	/** The message coming after the estimate takes it out; the one coming before keeps the player from being estimated. */
	@Test
	public void theMessageReplacesTheEstimate()
	{
		Object tekton = new Object();
		// player 7 outside the party as far as anyone knows: Elder maul at tick 100, hitsplats 30 and 12 at 102
		SpecEstimate e = new SpecEstimate();
		DrainTracker drains = new DrainTracker();
		assertTrue(e.seen(100, 7, false, 11124, 0, 21003, 5, tekton, true));
		e.endTick(Collections.singleton(7));
		e.hitsplat(102, tekton, 30, HitsplatID.DAMAGE_OTHER, false);
		e.hitsplat(102, tekton, 12, HitsplatID.DAMAGE_OTHER, false);
		e.hitsplat(102, tekton, 40, HitsplatID.DAMAGE_ME, true);
		assertTrue(e.resolve(101).isEmpty());
		List<SpecEstimate.Landed> landed = e.resolve(102);
		assertEquals(1, landed.size());
		SpecEstimate.Landed l = landed.get(0);
		drains.addEstimated(l.npcIndex, l.npc, l.weapon, l.hit, l.tekton, l.tick, l.playerId);
		assertTrue(drains.estimated(5, tekton));
		assertEquals(134, drains.of(5, tekton).apply(205, 205, 0, false, 0).defence);
		// then the message of it comes: it is counted once, exactly
		e.partySpec(7);
		drains.dropEstimated(5, tekton, 7, SpecialWeapon.ELDER_MAUL, 103 - CombatCheckPlugin.ESTIMATE_REPLACED_TICKS);
		drains.add(5, tekton, SpecialWeapon.ELDER_MAUL, 1, true, 103);
		assertFalse(drains.estimated(5, tekton));
		assertEquals(134, drains.of(5, tekton).apply(205, 205, 0, false, 0).defence);
		// the next one of that player is not estimated at all
		assertFalse(e.seen(110, 7, false, 11124, 0, 21003, 5, tekton, true));
		// a message before the estimate is decided: nothing estimated
		SpecEstimate f = new SpecEstimate();
		assertTrue(f.seen(200, 8, false, 1378, 0, 13576, 5, tekton, true));
		f.partySpec(8);
		f.hitsplat(201, tekton, 22, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(f.resolve(201).isEmpty());
	}

	/** What is never estimated, and a miss: it counts only on Tekton. */
	@Test
	public void whatIsNotEstimated()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		// the player's own, a Bandos godsword (its option off), the maul animation with another weapon seen, a frame past
		// the first
		assertFalse(e.seen(10, 1, true, 11124, 0, 21003, 3, npc, false));
		assertFalse(e.seen(10, 2, false, 7642, 0, 11804, 3, npc, false));
		assertFalse(e.seen(10, 3, false, 11124, 0, 13576, 3, npc, false));
		assertFalse(e.seen(10, 4, false, 11124, 5, 21003, 3, npc, false));
		// the Seercull's special attack is not estimated: no animation of it is known for sure
		assertNull(SpecEstimate.weapon(1074, 6724));
		// the same animation on the next tick, not set again, is the same attack
		assertTrue(e.seen(10, 5, false, 1378, 0, 26710, 3, npc, false));
		assertFalse(e.seen(11, 5, false, 1378, 1, 26710, 3, npc, false));
		// its hit misses with every hitsplat 0 (a block): on a monster other than Tekton nothing is lowered
		e.hitsplat(11, npc, 0, HitsplatID.BLOCK_OTHER, false);
		e.hitsplat(11, npc, 3, HitsplatID.BURN, false);
		assertTrue(e.resolve(11).isEmpty());
		// on Tekton the same miss takes 5%
		Object tekton = new Object();
		assertTrue(e.seen(20, 6, false, 1378, 0, 13576, 4, tekton, true));
		e.hitsplat(21, tekton, 0, HitsplatID.BLOCK_OTHER, false);
		List<SpecEstimate.Landed> landed = e.resolve(21);
		assertEquals(1, landed.size());
		assertEquals(0, landed.get(0).hit);
		// with no hitsplat at all on that tick: nothing
		assertTrue(e.seen(30, 9, false, 1378, 0, 13576, 4, tekton, true));
		assertTrue(e.resolve(31).isEmpty());
	}

	/** The Bandos godsword with its option on: one hitsplat not the player's own on the tick it lands is its damage. */
	@Test
	public void aBandosGodswordWithOneHitsplatCounts()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		e.bgs(true);
		// player 7, godsword 11804 seen in hand, animation 7642 at tick 100: its hit lands at 101
		assertEquals(1, SpecEstimate.BGS_DELAY);
		assertTrue(e.seen(100, 7, false, 7642, 0, 11804, 5, npc, false));
		e.endTick(Collections.singleton(7));
		// the player's own hitsplat, a burn and a heal are not the godsword's; the 42 is the only other one
		e.hitsplat(101, npc, 30, HitsplatID.DAMAGE_ME, true);
		e.hitsplat(101, npc, 3, HitsplatID.BURN, false);
		e.hitsplat(101, npc, 5, HitsplatID.HEAL, false);
		e.hitsplat(101, npc, 42, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(100).isEmpty());
		List<SpecEstimate.Landed> landed = e.resolve(101);
		assertEquals(1, landed.size());
		SpecEstimate.Landed l = landed.get(0);
		assertEquals(SpecialWeapon.BANDOS_GODSWORD, l.weapon);
		assertEquals(42, l.hit);
		assertEquals("the tick its party message would come", 102, l.tick);
		DrainTracker drains = new DrainTracker();
		drains.addEstimated(l.npcIndex, l.npc, l.weapon, l.hit, l.tekton, l.tick, l.playerId);
		assertTrue(drains.estimated(5, npc));
		// the damage off Defence: 200 - 42
		assertEquals(158, drains.of(5, npc).apply(200, 200, 0, false, 0).defence);
		// what the Defence cannot take goes on to the other levels, as the godsword's rule in DefenceDrains has it
		Levels full = new Levels();
		full.defence = 20;
		full.strength = 100;
		full.attack = 100;
		full.magic = 100;
		full.ranged = 100;
		DrainTracker low = new DrainTracker();
		low.addEstimated(5, npc, l.weapon, l.hit, false, l.tick, 7);
		Levels left = low.of(5, npc).apply(full, false, 0);
		assertEquals(0, left.defence);
		assertEquals(78, left.strength);
		// the ornament's animation with the ornamented godsword counts the same
		assertEquals(SpecialWeapon.BANDOS_GODSWORD, SpecEstimate.weapon(7643, 20370, true));
		assertEquals(SpecialWeapon.BANDOS_GODSWORD, SpecEstimate.weapon(7642, 20370, true));
		// the animation with another weapon seen, or with the option off: not a godsword
		assertNull(SpecEstimate.weapon(7642, 13576, true));
		assertNull(SpecEstimate.weapon(7642, 11804, false));
		assertNull(SpecEstimate.weapon(7642, 11804));
	}

	/**
	 * Two hitsplats not the player's own: the smallest when both are above 0, nothing with a 0 among them, or none; a 0
	 * alone is a miss, which counts only on Tekton (10).
	 */
	@Test
	public void aBandosGodswordInDoubtOrMissing()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		e.bgs(true);
		// two hitsplats of others on the tick: one is the godsword's, nobody can tell which; it dealt 17 at least
		assertTrue(e.seen(100, 7, false, 7642, 0, 11804, 5, npc, false));
		e.hitsplat(101, npc, 42, HitsplatID.DAMAGE_OTHER, false);
		e.hitsplat(101, npc, 17, HitsplatID.DAMAGE_OTHER, false);
		List<SpecEstimate.Landed> least = e.resolve(101);
		assertEquals(1, least.size());
		assertEquals(17, least.get(0).hit);
		// a 0 with a hit: still two
		assertTrue(e.seen(110, 8, false, 7642, 0, 11804, 5, npc, false));
		e.hitsplat(111, npc, 0, HitsplatID.BLOCK_OTHER, false);
		e.hitsplat(111, npc, 25, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(111).isEmpty());
		// none at all
		assertTrue(e.seen(120, 9, false, 7642, 0, 11804, 5, npc, false));
		assertTrue(e.resolve(121).isEmpty());
		// one hitsplat on the tick before or after does not count: only the tick the hit lands on does
		assertTrue(e.seen(130, 10, false, 7642, 0, 11804, 5, npc, false));
		e.hitsplat(130, npc, 40, HitsplatID.DAMAGE_OTHER, false);
		e.hitsplat(132, npc, 40, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(132).isEmpty());
		// one 0 alone: it missed, and lowers nothing
		assertTrue(e.seen(140, 11, false, 7642, 0, 11804, 5, npc, false));
		e.hitsplat(141, npc, 0, HitsplatID.BLOCK_OTHER, false);
		assertTrue(e.resolve(141).isEmpty());
		// on Tekton the same miss counts, and drains 10 (OSRS Wiki, Bandos godsword)
		Object tekton = new Object();
		assertTrue(e.seen(150, 12, false, 7642, 0, 11804, 4, tekton, true));
		e.hitsplat(151, tekton, 0, HitsplatID.BLOCK_OTHER, false);
		List<SpecEstimate.Landed> landed = e.resolve(151);
		assertEquals(1, landed.size());
		assertEquals(0, landed.get(0).hit);
		DrainTracker drains = new DrainTracker();
		SpecEstimate.Landed l = landed.get(0);
		drains.addEstimated(l.npcIndex, l.npc, l.weapon, l.hit, l.tekton, l.tick, l.playerId);
		assertEquals(195, drains.of(4, tekton).apply(205, 205, 0, false, 0).defence);
	}

	/**
	 * The party's message replaces a godsword estimated, with its own damage; one before the hit lands leaves nothing
	 * estimated. With SpecEstimate's godsword switch off nothing of it is estimated, and turning it off drops the ones
	 * waiting for their hit, but no Elder maul.
	 */
	@Test
	public void theBandosGodswordGivesWayToTheParty()
	{
		Object npc = new Object();
		SpecEstimate e = new SpecEstimate();
		DrainTracker drains = new DrainTracker();
		e.bgs(true);
		assertTrue(e.seen(100, 7, false, 7642, 0, 11804, 5, npc, false));
		e.hitsplat(101, npc, 42, HitsplatID.DAMAGE_OTHER, false);
		SpecEstimate.Landed l = e.resolve(101).get(0);
		drains.addEstimated(l.npcIndex, l.npc, l.weapon, l.hit, l.tekton, l.tick, l.playerId);
		assertEquals(158, drains.of(5, npc).apply(200, 200, 0, false, 0).defence);
		// the message comes: counted once, with the party's damage
		e.partySpec(7);
		drains.dropEstimated(5, npc, 7, SpecialWeapon.BANDOS_GODSWORD, 102 - CombatCheckPlugin.ESTIMATE_REPLACED_TICKS);
		drains.add(5, npc, SpecialWeapon.BANDOS_GODSWORD, 42, false, 102);
		assertFalse(drains.estimated(5, npc));
		assertEquals(1, drains.counted(5, npc));
		assertEquals(158, drains.of(5, npc).apply(200, 200, 0, false, 0).defence);
		assertFalse(e.seen(110, 7, false, 7642, 0, 11804, 5, npc, false));
		// a message before the hit lands: nothing estimated
		assertTrue(e.seen(120, 8, false, 7642, 0, 11804, 5, npc, false));
		e.partySpec(8);
		e.hitsplat(121, npc, 30, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(e.resolve(121).isEmpty());
		// the option off: the godsword is not estimated
		SpecEstimate off = new SpecEstimate();
		assertFalse(off.seen(100, 7, false, 7642, 0, 11804, 5, npc, false));
		// turned off while one waits for its hit: dropped; an Elder maul estimate stays
		SpecEstimate f = new SpecEstimate();
		f.bgs(true);
		assertTrue(f.seen(200, 9, false, 7642, 0, 11804, 5, npc, false));
		assertTrue(f.seen(200, 10, false, 11124, 0, 21003, 5, npc, false));
		f.bgs(false);
		f.hitsplat(201, npc, 42, HitsplatID.DAMAGE_OTHER, false);
		f.hitsplat(202, npc, 30, HitsplatID.DAMAGE_OTHER, false);
		assertTrue(f.resolve(201).isEmpty());
		List<SpecEstimate.Landed> maul = f.resolve(202);
		assertEquals(1, maul.size());
		assertEquals(SpecialWeapon.ELDER_MAUL, maul.get(0).weapon);
	}

	/** The overlay's one mark: "~" on each figure, with no note after them. */
	@Test
	public void theFiguresAreMarked()
	{
		assertEquals("Slash ~+12%", CombatCheckOverlay.marked("Slash +12%"));
		assertEquals("Augury desligado ~+10%", CombatCheckOverlay.marked("Augury desligado +10%"));
		assertEquals("faltam 2 ~+0.4%", CombatCheckOverlay.marked("faltam 2 +0.4%"));
		assertEquals("Diamond ~+3% (quiver)", CombatCheckOverlay.marked("Diamond +3% (quiver)"));
		assertEquals("Crush", CombatCheckOverlay.marked("Crush"));
	}
}
