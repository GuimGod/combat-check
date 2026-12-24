/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/** The special attacks counted on a monster over time, and the amulet for a spell on the undead. */
public class DrainsAndSalveTest
{
	private static final int NECK = 2;

	private static int defence(DrainTracker t, Object npc, int now) throws IOException
	{
		StyleData.Monster corp = new StyleData().monster(DefenceDrains.CORPOREAL_BEAST);
		return DefenceDrains.left(corp, DefenceDrains.CORPOREAL_BEAST, MonsterLevels.scaled(corp, null, null, null),
			t.of(1, npc), t.ticksSince(1, npc, now)).defence;
	}

	/** A special attack that misses, the player's or an estimated one, takes back none of the levels won back. */
	@Test
	public void aMissKeepsWhatWasWonBack() throws IOException
	{
		Object npc = new Object();
		DrainTracker t = new DrainTracker();
		t.add(1, npc, SpecialWeapon.DRAGON_WARHAMMER, 50, false, 1000);
		assertEquals(217, defence(t, npc, 1000));
		assertEquals(227, defence(t, npc, 1200));
		t.add(1, npc, SpecialWeapon.DRAGON_WARHAMMER, 0, false, 1200);
		assertEquals(227, defence(t, npc, 1200));
		t.addEstimated(1, npc, SpecialWeapon.ELDER_MAUL, 0, false, 1300, 7);
		assertEquals(232, defence(t, npc, 1300));
		// an estimate that did land, then taken out for the player's own message
		t.addEstimated(1, npc, SpecialWeapon.ELDER_MAUL, 40, false, 1310, 7);
		assertTrue(t.dropEstimated(1, npc, 7, SpecialWeapon.ELDER_MAUL, 1305));
		assertEquals(232, defence(t, npc, 1310));
	}

	/** Dinh's bulwark lowers nothing: its special attack alone shows no Defence. */
	@Test
	public void theBulwarkIsNotADrain()
	{
		Object npc = new Object();
		DrainTracker t = new DrainTracker();
		t.add(1, npc, SpecialWeapon.BULWARK, 30, false, 1000);
		assertEquals(0, t.counted(1, npc));
		assertFalse(CombatCheckPlugin.showsAbove(false, false, false, 0, 200, t.counted(1, npc)));
		t.add(1, npc, SpecialWeapon.DRAGON_WARHAMMER, 0, false, 1001);
		assertEquals("a miss still counts as a special attack", 1, t.counted(1, npc));
	}

	/** The party's special attacks on a Corporeal Beast the player left wait for as long as its drains are kept. */
	@Test
	public void partySpecsWaitWithTheKeptDrains() throws IOException
	{
		Object before = new Object();
		DrainTracker t = new DrainTracker();
		t.add(1, before, SpecialWeapon.ELDER_MAUL, 20, false, 1000);
		assertFalse(t.parked(1, 1000, 300));
		t.park(1, before, DefenceDrains.CORPOREAL_BEAST, 1010);
		assertTrue(t.parked(1, 1310, 300));
		assertFalse("gone too long: another monster's index by now", t.parked(1, 1311, 300));
		WaitingSpecs w = new WaitingSpecs();
		w.add(1, SpecialWeapon.ELDER_MAUL, 25, 1015, 7, DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS);
		w.add(2, SpecialWeapon.ELDER_MAUL, 25, 1015, 7);
		w.expire(1116);
		assertTrue("another monster's waits a minute", w.arrived(2, 1116).isEmpty());
		Object after = new Object();
		assertTrue(t.resume(1, after, DefenceDrains.CORPOREAL_BEAST, 1116, DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS));
		List<WaitingSpecs.Spec> waited = w.arrived(1, 1116);
		assertEquals(1, waited.size());
		t.add(1, after, waited.get(0).weapon, waited.get(0).hit, false, 1015);
		assertEquals(2, t.counted(1, after));
		w.add(1, SpecialWeapon.ELDER_MAUL, 25, 1200, 7, DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS);
		w.expire(1501);
		assertTrue(w.none());
	}

	private static SwitchSet.Piece neck(String name, int magic, SetEffects.Context c)
	{
		SwitchSet.Piece p = new SwitchSet.Piece();
		p.itemId = name.hashCode() & 0xffff;
		p.slot = NECK;
		p.name = name;
		p.magic = magic;
		p.magicDamage = SetEffects.magicDamageBonus(name, c);
		p.keep = SetEffects.keep(name, c);
		p.carriedForUse = SetEffects.carriedForUse(name, c);
		p.salve = SetEffects.salveKind(name);
		p.setBonus = SetEffects.scoreBonus(name, c);
		return p;
	}

	private static String neckAfter(Boolean undead, String salve, boolean elementalWorn)
	{
		return neckAfter(undead, salve, elementalWorn, 51);
	}

	private static String neckAfter(Boolean undead, String salve, boolean elementalWorn, int spell)
	{
		SetEffects.Context c = new SetEffects.Context();
		c.combatClass = StyleCalc.MAGIC;
		c.weaponName = "Harmonised nightmare staff";
		c.castingStaff = true;
		c.autocastSpell = spell;
		c.autocastElement = SetEffects.autocastElement(spell);
		c.undead = undead;
		c.onTask = false;
		c.ownedNames = Arrays.asList("Harmonised nightmare staff", "Elemental amulet", salve);
		SwitchSet.Piece elemental = neck("Elemental amulet", 10, c);
		SwitchSet.Piece other = neck(salve, 0, c);
		SwitchSet.Piece[] worn = new SwitchSet.Piece[SwitchSet.SLOTS];
		worn[NECK] = elementalWorn ? elemental : null;
		List<SwitchSet.Piece> bag = new ArrayList<>(elementalWorn ? Arrays.asList(other) : Arrays.asList(elemental, other));
		return SwitchSet.after(StyleCalc.MAGIC, null, worn, bag)[NECK].name;
	}

	/** On the undead the Salve amulet(ei) goes before the Elemental amulet for a surge, worn or carried; elsewhere it stays. */
	@Test
	public void theSalveGoesBeforeTheElementalAmuletOnTheUndead()
	{
		assertEquals("Salve amulet(ei)", neckAfter(true, "Salve amulet(ei)", true));
		assertEquals("Salve amulet(ei)", neckAfter(true, "Salve amulet(ei)", false));
		assertEquals("not undead", "Elemental amulet", neckAfter(false, "Salve amulet(ei)", true));
		assertEquals("Elemental amulet", neckAfter(false, "Salve amulet(ei)", false));
		// the Salve not imbued gives magic nothing
		assertEquals("Elemental amulet", neckAfter(true, "Salve amulet", true));
		assertEquals("Elemental amulet", neckAfter(true, "Salve amulet", false));
		// on a smaller spell, and against the 15% of the Salve amulet(i), the 2 on the base can be the better
		assertEquals("Elemental amulet", neckAfter(true, "Salve amulet(ei)", true, 16));
		assertEquals("Salve amulet(ei)", neckAfter(true, "Salve amulet(ei)", true, 48));
		assertEquals("Elemental amulet", neckAfter(true, "Salve amulet(i)", true));
	}

	/** By the figures: on a surge the Salve amulet(ei) deals no less on any of the undead, in good armour or none. */
	@Test
	public void theSalveDealsNoLessOnASurge() throws IOException
	{
		StyleData data = new StyleData();
		int undead = 0;
		for (StyleData.Monster m : data.monsters())
		{
			if (!m.undead)
			{
				continue;
			}
			for (int spell : new int[]{48, 49, 50, 51})
			{
				for (int[] gear : new int[][]{{0, 0}, {16, 0}, {16, 15}, {50, 5}, {80, 10}, {100, 20}, {120, 30}, {140, 35}, {150, 45}, {160, 60}})
				{
					double[] deals = new double[2];
					for (int salve = 0; salve < 2; salve++)
					{
						SetCalc.Loadout l = new SetCalc.Loadout();
						l.weaponName = "Harmonised nightmare staff";
						l.category = "Staff";
						l.styles = data.styles(24423);
						l.speed = 5;
						l.magic = gear[0] + (salve == 0 ? 10 : 0);
						l.magicDamage = gear[1];
						l.spell = spell;
						l.elementalAmulet = salve == 0 ? "all" : null;
						l.salve = salve == 0 ? 0 : SetEffects.SALVE_EI;
						SetCalc.Player p = new SetCalc.Player();
						p.magic = 112;
						p.prayerMagic = 125;
						p.prayerMagicDamage = 4;
						SetCalc.Target t = m.target();
						t.undead = true;
						deals[salve] = SetCalc.perTick(l, p, t, false);
					}
					assertTrue(m.name + ", spell " + spell + ": " + deals[1] + " under " + deals[0], deals[1] >= deals[0] - 1e-9);
				}
			}
			undead++;
		}
		assertTrue("" + undead, undead > 500);
	}

	/** The best prayer's gain on an ice spell rolls the freeze by the Magic level without the boost, as the figure does. */
	@Test
	public void thePrayersGainKeepsTheLevelWithoutTheBoost()
	{
		SetCalc.Player p = new SetCalc.Player();
		p.magic = 112;
		p.magicUnboosted = 99;
		p.prayerLevel = 99;
		assertEquals(99, SetCalc.withBestPrayer(p, StyleCalc.MAGIC).magicUnboosted);
	}
}
