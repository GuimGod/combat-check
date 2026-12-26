/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static com.combatcheck.PiecesTest.ABYSSAL_DEMON;
import static com.combatcheck.PiecesTest.GRAARDOR;
import static com.combatcheck.PiecesTest.MAGIC;
import static com.combatcheck.PiecesTest.MELEE;
import static com.combatcheck.PiecesTest.RANGED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import net.runelite.api.Prayer;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/**
 * The line of the best weapon in the bank goes by the fight as it is now. It is worked out again when something it goes by
 * changes, and only then.
 */
public class BankWeaponTest
{
	private static final int ZULRAH = 2042;
	private static final int KREEARRA = 3162;
	private static final int GIANT_MOLE = 5779;

	/** The line on the next tick: the weapon and how much more it deals; null for none. */
	private static String line(PiecesTest.Game g)
	{
		g.next();
		CombatCheckPlugin.WeaponAdvice a = g.plugin.bankAdvice();
		return a == null ? null : a.name + " " + a.text;
	}

	/** The line before a change in the fight and right after it, which is what it says with the bank just seen open. */
	private static void changes(PiecesTest.Game g, String before, Runnable change, String after, String... bank)
	{
		g.bank(bank).pass(20);
		assertEquals(before, line(g));
		change.run();
		String then = line(g);
		g.bank("Abyssal whip").bank(bank);
		assertEquals("with the bank just seen", after, line(g));
		assertEquals(after, then);
	}

	private static PiecesTest.Game blowpipe()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(ZULRAH, "Zulrah").wear("Toxic blowpipe").wear(RANGED);
		g.darts().put("", PiecesTest.Game.id("Dragon dart"));
		return g;
	}

	/** Rigour adds more to the blowpipe than Augury to the staff: with it on, the staff of the bank is not worth the trip. */
	@Test
	public void theAttackPrayerTurnedOn()
	{
		PiecesTest.Game g = blowpipe();
		changes(g, "Tumeken's shadow +29%", () -> g.prayers.add(Prayer.RIGOUR), null, "Tumeken's shadow");
	}

	@Test
	public void aPotionDrunk()
	{
		PiecesTest.Game g = blowpipe();
		changes(g, "Tumeken's shadow +29%", () -> g.boost = 13, "Tumeken's shadow +18%", "Tumeken's shadow");
	}

	/** The fang gains the most from a high Defence: as the others in the fight take it down, so does what it is ahead by. */
	@Test
	public void theDefenceTaken()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(GRAARDOR, "General Graardor").wear("Abyssal whip").wear(MELEE);
		g.prayers.add(Prayer.PIETY);
		changes(g, "Osmumten's fang +32%", () ->
		{
			g.special(SpecialWeapon.DRAGON_WARHAMMER, 50);
			g.special(SpecialWeapon.DRAGON_WARHAMMER, 50);
			g.special(SpecialWeapon.DRAGON_WARHAMMER, 50);
		}, "Osmumten's fang +15%", "Osmumten's fang");
	}

	/** The Eye of Ayak's special attack takes the magic defence down by its damage (OSRS Wiki, Eye of Ayak), and no level. */
	@Test
	public void theMagicDefenceTaken()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(0).attack(GIANT_MOLE, "Giant Mole").wear("Eye of Ayak").wear(MAGIC);
		g.prayers.add(Prayer.AUGURY);
		changes(g, "Tumeken's shadow +69%", () -> g.special(SpecialWeapon.EYE_OF_AYAK, 60), "Tumeken's shadow +28%", "Tumeken's shadow");
	}

	@Test
	public void theDartsOfTheBlowpipe()
	{
		PiecesTest.Game g = blowpipe();
		g.prayers.add(Prayer.RIGOUR);
		changes(g, null, () -> g.darts().put("", PiecesTest.Game.id("Adamant dart")), "Bow of Faerdhinen +10%", "Bow of Faerdhinen");
	}

	/** Dharok's set hits harder the fewer hitpoints the player has (OSRS Wiki, Dharok the Wretched's equipment). */
	@Test
	public void dharoksSetAsTheHitpointsFall()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(ABYSSAL_DEMON, "Abyssal demon").wear(MELEE)
			.wear("Dharok's greataxe", "Dharok's helm", "Dharok's platebody", "Dharok's platelegs");
		g.boost = 19;
		g.prayers.add(Prayer.PIETY);
		changes(g, "Inquisitor's mace +65%", () -> g.hitpoints = 10, null, "Inquisitor's mace");
	}

	/** A ruby bolt's effect is a share of the monster's health now, and there is none with the player under 10 hitpoints. */
	@Test
	public void rubyBoltsAsTheHealthFalls()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(GIANT_MOLE, "Giant Mole").wear("Zaryte crossbow", "Ruby dragon bolts (e)")
			.wear(RANGED);
		g.prayers.add(Prayer.RIGOUR);
		g.bar = 100;
		changes(g, null, () -> g.bar = 20, "Bow of Faerdhinen +22%", "Bow of Faerdhinen");
		changes(g, "Bow of Faerdhinen +22%", () -> g.hitpoints = 9, "Bow of Faerdhinen +19%", "Bow of Faerdhinen");
	}

	@Test
	public void theArrowsOfTheQuiver()
	{
		PiecesTest.Game g = blowpipe().wear("Blessed Dizana's quiver");
		g.prayers.add(Prayer.RIGOUR);
		g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO, PiecesTest.Game.id("Dragon arrow"));
		g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT, 1);
		changes(g, "Twisted bow +37%", () -> g.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT, 0), null, "Twisted bow");
	}

	@Test
	public void theSearingPagesOfTheTome()
	{
		int fireSurge = 51;
		PiecesTest.Game g = new PiecesTest.Game().style(4).attack(GRAARDOR, "General Graardor").wear("Kodai wand", "Tome of Fire")
			.wear(MAGIC);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, fireSurge);
		changes(g, "Tumeken's shadow +218%", () -> g.searingPages = true, "Tumeken's shadow +193%", "Tumeken's shadow");
	}

	/** A prayer turned on for each attack alone is on for the line: it does not come and go with it. Turned off for good, it is off. */
	@Test
	public void aPrayerOnForTheAttacksAlone()
	{
		PiecesTest.Game g = blowpipe().bank("Tumeken's shadow");
		g.prayers.add(Prayer.RIGOUR);
		for (int tick = 0; tick < 60; tick++)
		{
			if (tick % 9 == 0)
			{
				g.prayers.add(Prayer.RIGOUR);
			}
			else
			{
				g.prayers.clear();
			}
			assertNull("tick " + tick, line(g));
		}
		g.pass(BankHint.PRAYER_TICKS);
		assertEquals("Tumeken's shadow +29%", line(g));
	}

	/** With nothing that it goes by changed, the line is not worked out again: a big bank would weigh on every tick. */
	@Test
	public void keptWhileNothingChanges()
	{
		PiecesTest.Game g = blowpipe().bank("Tumeken's shadow");
		g.bar = 100;
		assertNotNull(line(g));
		BankHint.Result first = g.bankLine();
		for (int health = 99; health > 20; health--)
		{
			// the hits of both are nothing to it, without ruby bolts and without Dharok's
			g.bar = health;
			g.hitpoints = health;
			line(g);
			assertSame(first, g.bankLine());
		}
		g.boost = 5;
		line(g);
		assertNotSame(first, g.bankLine());
	}

	/** Where the weapon in hand lands nothing, any other "can hit": the one that deals the most is named, not the first of the bank. */
	@Test
	public void theOneThatDealsTheMostWhereNothingLands()
	{
		for (String[] bank : new String[][]{{"Sanguinesti staff", "Tumeken's shadow"}, {"Tumeken's shadow", "Sanguinesti staff"}})
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(KREEARRA, "Kree'arra").wear("Abyssal whip").bank(bank);
			assertEquals("Tumeken's shadow can hit", line(g));
		}
	}
}
