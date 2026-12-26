/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static com.combatcheck.PiecesTest.GRAARDOR;
import static com.combatcheck.PiecesTest.RANGED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.game.ItemEquipmentStats;
import org.junit.Test;

/** A bow or a crossbow in hand with none of its ammunition on does not attack: another weapon "can hit", not so much more. */
public class EmptyBowTest
{
	private static final int AMMO = 13;

	private static PiecesTest.Game holding(String weapon)
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(GRAARDOR, "General Graardor").wear(weapon).wear(RANGED);
		g.weaponNotice = true;
		return g;
	}

	private static String weapon(PiecesTest.Game g)
	{
		g.pass(20);
		CombatCheckPlugin.WeaponAdvice a = g.plugin.weaponAdvice();
		return a == null ? null : g.name(a.itemId) + " " + a.text;
	}

	private static String bank(PiecesTest.Game g)
	{
		g.pass(20);
		CombatCheckPlugin.WeaponAdvice a = g.plugin.bankAdvice();
		return a == null ? null : a.name + " " + a.text;
	}

	@Test
	public void nothingInTheSlot()
	{
		for (String bow : new String[]{"Twisted bow", "Zaryte crossbow", "Karil's crossbow"})
		{
			assertEquals(bow, "Osmumten's fang can hit", weapon(holding(bow).carry("Osmumten's fang")));
			assertEquals(bow, "Osmumten's fang can hit", bank(holding(bow).bank("Osmumten's fang")));
		}
	}

	@Test
	public void whatTheWeaponDoesNotFire()
	{
		String[][] cases = {{"Twisted bow", "Ruby dragon bolts (e)"}, {"Zaryte crossbow", "Dragon arrow"}, {"Zaryte crossbow", "Bolt rack"},
			{"Karil's crossbow", "Ruby dragon bolts (e)"}};
		for (String[] c : cases)
		{
			assertEquals(c[0] + ", " + c[1], "Osmumten's fang can hit", weapon(holding(c[0]).wear(c[1]).carry("Osmumten's fang")));
			assertEquals(c[0] + ", " + c[1], "Osmumten's fang can hit", bank(holding(c[0]).wear(c[1]).bank("Osmumten's fang")));
		}
	}

	/** With its own on, by how much, as for any other weapon. */
	@Test
	public void whatTheWeaponFires()
	{
		String[][] cases = {{"Twisted bow", "Dragon arrow"}, {"Twisted bow", "Amethyst arrow"}, {"Karil's crossbow", "Bolt rack"},
			{"Zaryte crossbow", "Ruby dragon bolts (e)"}, {"Bow of Faerdhinen", "Dragon arrow"}, {"Toxic blowpipe", "Dragon dart"}};
		for (String[] c : cases)
		{
			PiecesTest.Game g = holding(c[0]).wear(c[1]).carry("Osmumten's fang");
			g.darts().put("", PiecesTest.Game.id("Dragon dart"));
			String then = weapon(g);
			assertTrue(c[0] + ": " + then, then == null || !then.endsWith("can hit"));
			g = holding(c[0]).wear(c[1]).bank("Osmumten's fang");
			g.darts().put("", PiecesTest.Game.id("Dragon dart"));
			then = bank(g);
			assertTrue(c[0] + ", the bank: " + then, then == null || !then.endsWith("can hit"));
		}
	}

	/** Left in the inventory, its ammunition counts as any other piece left there: over the best of it, and never "can hit". */
	@Test
	public void theAmmunitionCarried()
	{
		String[][] cases = {{"Twisted bow", "Amethyst arrow", "Dragon arrow", "Scythe of Vitur"},
			{"Zaryte crossbow", "Bolt rack", "Ruby dragon bolts (e)", "Bow of Faerdhinen"}};
		for (String[] c : cases)
		{
			for (boolean byTime : new boolean[]{false, true})
			{
				String[] said = new String[2];
				String[] ofTheBank = new String[2];
				for (int carried = 0; carried <= 1; carried++)
				{
					PiecesTest.Game g = holding(c[0]).attack(PiecesTest.ABYSSAL_DEMON, "Abyssal demon")
						.carry(c[1], c[3]).carry(PiecesTest.MELEE);
					PiecesTest.Game b = holding(c[0]).attack(PiecesTest.ABYSSAL_DEMON, "Abyssal demon").carry(c[1])
						.bank(c[3]);
					g.byTimeToKill = byTime;
					if (carried == 1)
					{
						g.carry(c[2]);
						b.carry(c[2]);
					}
					else
					{
						g.wear(c[2]);
						b.wear(c[2]);
					}
					said[carried] = weapon(g);
					ofTheBank[carried] = bank(b);
				}
				assertTrue(c[0] + ": " + said[0], said[0].startsWith(c[3] + " +"));
				assertEquals(c[0], said[0], said[1]);
				assertNull(c[0] + ", the bank: " + ofTheBank[1], ofTheBank[1]);
			}
		}
	}

	/** Nor "can hit" where the bolts carried have an effect that is not counted: what the crossbow deals with them is not known. */
	@Test
	public void theBoltsCarriedWithNoFigure()
	{
		Object[][] bolts = {{21932, "Opal dragon bolts (e)"}, {21936, "Pearl dragon bolts (e)"}, {21948, "Dragonstone dragon bolts (e)"}};
		for (Object[] b : bolts)
		{
			for (int monster : new int[]{GRAARDOR, OcellusLastPhase.OCELLUS})
			{
				PiecesTest.Game g = holding("Zaryte crossbow").attack(monster, "A monster").carry("Osmumten's fang")
					.carryLike((Integer) b[0], (String) b[1], "Ruby dragon bolts (e)");
				assertNull(b[1] + ", " + monster, weapon(g));
			}
			assertNull(b[1] + ", the bank", bank(holding("Zaryte crossbow").bank("Osmumten's fang")
				.carryLike((Integer) b[0], (String) b[1], "Ruby dragon bolts (e)")));
		}
	}

	/** The arrows in Dizana's quiver are the bow's too, worn or about to be. */
	@Test
	public void theQuiversArrows()
	{
		for (boolean worn : new boolean[]{true, false})
		{
			for (int amount : new int[]{1, 0})
			{
				PiecesTest.Game g = holding("Twisted bow").carry("Osmumten's fang");
				if (worn)
				{
					g.wear("Blessed Dizana's quiver");
				}
				else
				{
					g.carry("Blessed Dizana's quiver");
				}
				g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO, PiecesTest.Game.id("Dragon arrow"));
				g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT, amount);
				String then = weapon(g);
				assertEquals(worn + " " + amount + ": " + then, amount == 0, then != null && then.endsWith("can hit"));
			}
		}
	}

	/** Something in the slot that RuneLite has no data for may be new arrows. */
	@Test
	public void ammunitionNotKnown()
	{
		String then = weapon(holding("Twisted bow").wearUnknown(1, "Something new", AMMO).carry("Osmumten's fang"));
		assertTrue(then, then == null || !then.endsWith("can hit"));
	}

	/** The bows that make their own arrows, those of both Gauntlets among them, attack with an empty slot. */
	@Test
	public void theBowsThatNeedNone()
	{
		Object[][] bows = {{23902, "Crystal bow (attuned)"}, {23856, "Corrupted bow (attuned)"}, {22550, "Craw's bow"},
			{27655, "Webweaver bow"}, {25865, "Bow of Faerdhinen"}};
		for (Object[] b : bows)
		{
			int id = (Integer) b[0];
			String name = (String) b[1];
			assertFalse(name, Ammunition.needsAmmunition(id));
			ItemEquipmentStats stats = ItemEquipmentStats.builder().slot(SwitchSet.WEAPON).isTwoHanded(true).aspeed(5).arange(118).rstr(88)
				.build();
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(9033, "Crystalline Dragon").add(id, name, stats, true)
				.carry("Osmumten's fang");
			g.weaponNotice = true;
			String then = weapon(g);
			assertTrue(name + ": " + then, then == null || !then.endsWith("can hit"));
			// and carried, each is pointed at as any other weapon
			g = new PiecesTest.Game().style(1).attack(9033, "Crystalline Dragon").wear("Abyssal whip").add(id, name, stats, false);
			g.weaponNotice = true;
			then = weapon(g);
			assertTrue(name + ": " + then, then != null && then.startsWith(name));
		}
		assertNull("no weapon", weapon(new PiecesTest.Game().style(1).attack(9033, "Crystalline Dragon")));
	}
}
