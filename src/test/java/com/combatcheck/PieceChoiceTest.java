/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static com.combatcheck.PiecesTest.BLOOD_MOON;
import static com.combatcheck.PiecesTest.GRAARDOR;
import static com.combatcheck.PiecesTest.MELEE;
import static com.combatcheck.PiecesTest.NOTHING;
import static com.combatcheck.PiecesTest.RANGED;
import static com.combatcheck.PiecesTest.RANGED_VOID;
import static com.combatcheck.PiecesTest.TORVA;
import static com.combatcheck.PiecesTest.VORKATH;
import static com.combatcheck.PiecesTest.abyssalDemon;
import static com.combatcheck.PiecesTest.graardor;
import static com.combatcheck.PiecesTest.list;
import static com.combatcheck.PiecesTest.vorkath;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemEquipmentStats;
import org.junit.Test;

/**
 * Which of the pieces carried are worth putting on, and which of the worn ones taking off, where their bonuses alone say
 * otherwise. The figures were worked by hand with the formulas of the OSRS Wiki's Damage per second pages, a landed 0 being
 * a 1.
 */
public class PieceChoiceTest
{
	private static final int CAPE = 1;
	private static final int BODY = 4;
	private static final int GLOVES = 9;
	private static final int BOOTS = 10;
	private static final int RING = 12;
	private static final int MATOMENOS = 8366;

	/** The whip with all the melee gear on, and Piety. */
	private static PiecesTest.Game whip(int id, String monster)
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(id, monster).wear("Abyssal whip").wear(MELEE);
		g.prayers.add(Prayer.PIETY);
		return g;
	}

	/**
	 * With no potion on it is the damage of now that counts, and with one that of all the levels it goes through. The whip on
	 * a Blue dragon (Defence 104 x 134 = 13,936) with Piety, the Ultor ring (12 of strength) against the Bellator ring (20 of
	 * slash and 6 of strength), which has the higher bonuses:
	 * <ul>
	 * <li>at 99, 129 x 193 = 24,897 and hits up to 43 for the Ultor ring, or 127 x 193 = 24,511 and 44 in the controlled
	 * style, its best; 129 x 213 = 27,477 and 42 for the other: 0.4% less;
	 * <li>at 98, 128 x 193 = 24,704 and 43, against 128 x 213 = 27,264 and 42: 1.3% more;
	 * <li>at 96, 124 x 193 = 23,932 and 43 in the controlled style, against 126 x 213 = 26,838 and 41: 0.4% less;
	 * <li>over 99 to 118, 0.4% more.
	 * </ul>
	 */
	@Test
	public void theDamageOfNowOrOverThePotion()
	{
		PiecesTest.Game g = whip(265, "Blue dragon").carry("Bellator ring");
		assertEquals(NOTHING, g.left());
		onlyWith(g, "Bellator ring", Skill.ATTACK, Skill.STRENGTH);
		for (g.boost = 1; g.boost < 20; g.boost++)
		{
			assertEquals("+" + g.boost, list("Bellator ring"), g.left());
		}
		g.boost = -1;
		assertEquals(list("Bellator ring"), g.left());
		double ultor = (1 - 13938 / (2 * 24705.0)) * mean(43);
		double bellator = (1 - 13938 / (2 * 27265.0)) * mean(42);
		assertEquals(100 * (bellator / ultor - 1), g.gain(), 1e-9);
		g.boost = -3;
		assertEquals("a level drained is not a potion", NOTHING, g.left());
	}

	/**
	 * General Graardor, 259 x 154 = 39,886 of ranged defence, and the Bow of Faerdhinen: 107 x 337 = 36,059 and hits up to 32
	 * with the Venator ring, 107 x 343 = 36,701 and 31 with a ring of 16 of accuracy: 1.4% less now, 0.6% more over 99 to 118.
	 */
	@Test
	public void theDamageOfNowOrOverARangingPotion()
	{
		PiecesTest.Game g = graardor().wear("Bow of Faerdhinen", "Venator ring").wear(RANGED);
		g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).arange(16).build(), false);
		assertEquals(NOTHING, g.left());
		onlyWith(g, "A ring", Skill.RANGED);
	}

	/**
	 * A Dark beast, 169 x 154 = 26,026 of magic defence, and Fire Surge with Augury: 132 x 203 = 26,796 and hits up to 32 with a
	 * ring of 7 of accuracy, 132 x 196 = 25,872 and 33 with one of 2% of damage: 0.4% less now, 0.2% more over 99 to 118.
	 */
	@Test
	public void theDamageOfNowOrOverAnImbuedHeart()
	{
		PiecesTest.Game g = new PiecesTest.Game().attack(4005, "Dark beast").wear("Kodai wand", "Ancestral hat", "Ancestral robe top",
			"Ancestral robe bottom", "Occult necklace", "Eternal boots", "Imbued Zamorak cape");
		g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(7).build(), true);
		g.add(2, "Another ring", ItemEquipmentStats.builder().slot(RING).mdmg(2).build(), false);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 51);
		g.prayers.add(Prayer.AUGURY);
		assertEquals(NOTHING, g.left());
		onlyWith(g, "Another ring", Skill.MAGIC);
	}

	/** The piece is asked for with a potion of one of these skills on, and not with one of any other. */
	private static void onlyWith(PiecesTest.Game g, String piece, Skill... skills)
	{
		for (Skill skill : new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.RANGED, Skill.MAGIC, Skill.DEFENCE})
		{
			for (int boost = 1; boost < 4; boost++)
			{
				g.boosts.put(skill, boost);
				assertEquals(skill + " +" + boost, Arrays.asList(skills).contains(skill) ? list(piece) : NOTHING, g.left());
			}
			g.boosts.clear();
		}
	}

	/** A ring of 20 of slash and 5 of strength for the Ultor ring on a Demonic gorilla: 0.2% less over 99 to 118. */
	@Test
	public void aPieceThatLosesOverThePotion()
	{
		PiecesTest.Game g = whip(7144, "Demonic gorilla");
		g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).aslash(20).str(5).build(), false);
		for (g.boost = 0; g.boost < 20; g.boost++)
		{
			assertEquals("+" + g.boost, NOTHING, g.left());
		}
	}

	/**
	 * Ice Barrage holds a Nylocas Matomenos for certain from a roll of 22,032 (OSRS Wiki, Nylocas Matomenos). With 103 worn and
	 * Augury it is 132 x 167 = 22,044. Either of a ring and boots that take 5 away for some damage makes it uncertain: none
	 * is asked for. At 102 one of the two still leaves it certain, 136 x 162 = 22,032: the boots, 124% of 30 for 119%.
	 */
	@Test
	public void piecesThatEachBreakAFreeze()
	{
		PiecesTest.Game g = matomenos(65);
		g.add(2, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(5).build(), true);
		g.add(3, "Boots", ItemEquipmentStats.builder().slot(BOOTS).amagic(5).build(), true);
		g.add(4, "Another ring", ItemEquipmentStats.builder().slot(RING).mdmg(2).build(), false);
		g.add(5, "Other boots", ItemEquipmentStats.builder().slot(BOOTS).mdmg(5).build(), false);
		assertEquals(NOTHING, g.left());
		g.boost = 3;
		assertEquals(list("Other boots"), g.left());
		assertEquals(100 * (mean(37) / mean(35) - 1), g.gain(), 1e-9);
	}

	/**
	 * Of two pieces, one makes the freeze certain, 132 x 170 = 22,440, and the other would undo it, 132 x 164 = 21,648: only
	 * the first is asked for, with no figure, as nothing is certain without it.
	 */
	@Test
	public void aPieceThatWouldUndoTheFreezeAnotherMakesCertain()
	{
		PiecesTest.Game g = matomenos(60);
		g.add(2, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(6).build(), true);
		g.add(3, "Another ring", ItemEquipmentStats.builder().slot(RING).mdmg(2).build(), false);
		g.add(4, "A robe", ItemEquipmentStats.builder().slot(BODY).amagic(12).build(), false);
		assertEquals(list("A robe"), g.left());
		assertTrue("" + g.gain(), Double.isNaN(g.gain()));
	}

	/**
	 * A ring of accuracy alone. With the freeze certain at 118, 156 x 142 = 22,152, and not at 99, 132 x 142 = 18,744, it is
	 * asked for while the potion is on too: the damage of now is the same, and it will hold the monster at more of the levels.
	 * With the freeze certain at them all it never is.
	 */
	@Test
	public void accuracyThatKeepsTheFreezeAsThePotionWearsOff()
	{
		PiecesTest.Game g = matomenos(50);
		g.add(2, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(25).build(), false);
		g.boost = 19;
		assertEquals(list("A ring"), g.left());
		assertEquals(0, g.gain(), 1e-9);
		g.boost = 0;
		assertEquals(list("A ring"), g.left());

		g = matomenos(75);
		g.add(2, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(25).build(), false);
		assertEquals(NOTHING, g.left());
		g.boost = 19;
		assertEquals(NOTHING, g.left());
	}

	/** The Kodai wand (28 of accuracy, 15% of damage), Ice Barrage and Augury, and a cape of so much accuracy. */
	private static PiecesTest.Game matomenos(int accuracy)
	{
		PiecesTest.Game g = new PiecesTest.Game().attack(MATOMENOS, "Nylocas Matomenos").wear("Kodai wand");
		g.add(1, "A cape", ItemEquipmentStats.builder().slot(CAPE).amagic(accuracy).build(), true);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 46);
		g.prayers.add(Prayer.AUGURY);
		return g;
	}

	/**
	 * A shield with more damage and less accuracy than the one worn, for the same freeze. With Augury and Magic 99 neither is
	 * enough, 132 x 165 = 21,780 at the most: it is asked for with no figure. With 100 only the one worn is, 134 x 165 = 22,110
	 * for 134 x 162 = 21,708, and it stays on. From 102 on both are, 136 x 162 = 22,032, and a max hit of 38 is better than 37:
	 * 742 over 39 hits for 704 over 38.
	 */
	@Test
	public void aFreezeThatOnlyTheWornShieldMakesCertain()
	{
		PiecesTest.Game g = new PiecesTest.Game().attack(MATOMENOS, "Nylocas Matomenos").wear("Ancient sceptre",
			"Ancestral robe top", "Ancestral robe bottom", "Occult necklace", "Tome of Fire").carry("Elidinis' ward");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 46);
		g.prayers.add(Prayer.AUGURY);
		assertEquals(list("Elidinis' ward"), g.left());
		assertTrue("" + g.gain(), Double.isNaN(g.gain()));
		for (int boost : new int[]{1, 2, 3, 10, 19})
		{
			g.boost = boost;
			assertEquals("+" + boost, boost < 3 ? NOTHING : list("Elidinis' ward"), g.left());
			assertEquals("+" + boost, boost < 3 ? Double.NaN : 100 * (742 / 39.0 / (704 / 38.0) - 1), g.gain(), 1e-9);
		}
	}

	/**
	 * The Hueycoatl's tail takes 9 of a hit at the most with crush the highest attack bonus and 4 with any other (OSRS Wiki, The
	 * Hueycoatl/Strategies). The gloves and the boots each make magic the highest, 81 or 83 over 80: neither is asked for,
	 * though the other alone would lower the damage too. With more crush on they both are.
	 */
	@Test
	public void piecesThatEachLowerWhatTheTailTakes()
	{
		for (int crush : new int[]{30, 60})
		{
			PiecesTest.Game g = new PiecesTest.Game().attack(14014, "The Hueycoatl").wear("Ancient sceptre");
			g.add(1, "A cape", ItemEquipmentStats.builder().slot(CAPE).acrush(crush).amagic(55).build(), true);
			g.add(2, "Gloves", ItemEquipmentStats.builder().slot(GLOVES).amagic(6).build(), false);
			g.add(3, "Boots", ItemEquipmentStats.builder().slot(BOOTS).amagic(8).build(), false);
			g.varbits.put(VarbitID.AUTOCAST_SPELL, 9);
			assertEquals(crush == 30 ? NOTHING : list("Gloves", "Boots"), g.left());
			assertTrue("" + g.gain(), crush == 30 || g.gain() > 0);
		}
	}

	/**
	 * A piece is judged over all the levels a potion takes the player through: a point of Strength adds to the max hit at
	 * one level and not at the next, and the piece must not come and go as the potion wears off.
	 */
	@Test
	public void aPieceDoesNotComeAndGoAsAPotionWearsOff()
	{
		PiecesTest.Game g = graardor().wear("Scythe of Vitur").wear(MELEE).bare("Torva platebody", "Torva platelegs")
			.carry("Bandos chestplate", "Bandos tassets");
		g.prayers.add(Prayer.PIETY);
		for (g.boost = 19; g.boost >= 0; g.boost--)
		{
			assertEquals("+" + g.boost, list("Bandos chestplate", "Bandos tassets"), g.left());
			assertTrue("+" + g.boost + ": " + g.gain(), g.gain() >= 0);
		}
		// one of them alone is worth nothing at some of the levels, and is asked for all the same
		g.equip("Bandos chestplate");
		boolean nothingNow = false;
		for (g.boost = 19; g.boost >= 0; g.boost--)
		{
			assertEquals("+" + g.boost, list("Bandos tassets"), g.left());
			nothingNow |= g.gain() == 0;
		}
		assertTrue(nothingNow);
	}

	/** A monster of the table on which every attack lands. */
	private static StyleData.Monster alwaysHit()
	{
		StyleData.Monster always = null;
		for (StyleData.Monster m : PiecesTest.DATA.monsters())
		{
			if (m.everyAttackLands && m.immune.isEmpty() && !m.oneHit && m.hitpoints > 200)
			{
				always = m;
			}
		}
		return always;
	}

	/**
	 * Every piece carried for a slot is weighed, not only the one with the highest bonuses. The whip in the accurate style
	 * with no ring: 110 x 193 = 21,230 and hits up to 34. The Bellator ring (20 of slash, 6 of strength) makes it 110 x 213 =
	 * 23,430 and 35, the Ultor ring (12 of strength) 21,230 and 36. On a Fire giant (Defence 74 x 67 = 4,958) the strength is
	 * worth more, on General Graardor (259 x 154 = 39,886) the accuracy.
	 */
	@Test
	public void everyPieceCarriedForASlotIsWeighed()
	{
		String[] rings = {"Bellator ring", "Ultor ring"};
		for (int first = 0; first <= 1; first++)
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(7251, "Fire giant").wear("Abyssal whip").wear(MELEE)
				.bare("Ultor ring").carry(rings[first], rings[1 - first]);
			assertEquals(list("Ultor ring"), g.left());
			assertEquals(100 * (mean(36) / mean(34) - 1), g.gain(), 1e-9);
			assertEquals(list("Bellator ring"), g.attack(GRAARDOR, "General Graardor").left());
			assertEquals(100 * (23430 * mean(35) / (21230 * mean(34)) - 1), g.gain(), 1e-9);
		}
	}

	/**
	 * So is a set. The Inquisitor's mace with no armour on, on Vorkath: his defence is the lowest to stab, 223 x 90 = 20,070,
	 * and there Inquisitor's three pieces only have their 12 of strength, for the 18 of Torva's: 108 x 163 = 17,604 and hits up
	 * to 36 without, 38 and 39 with them. Three pieces of one and none of the other, or the other way about on General
	 * Graardor, who is hit with crush.
	 */
	@Test
	public void everySetCarriedIsWeighed()
	{
		String[] inquisitor = {"Inquisitor's great helm", "Inquisitor's hauberk", "Inquisitor's plateskirt"};
		PiecesTest.Game g = vorkath().style(0).wear("Inquisitor's mace").wear(MELEE).bare(TORVA).carry(inquisitor).carry(TORVA);
		assertEquals(list(TORVA), g.left());
		assertEquals(100 * (mean(39) / mean(36) - 1), g.gain(), 1e-9);
		assertEquals(list(inquisitor), g.attack(GRAARDOR, "General Graardor").left());
	}

	/**
	 * A piece is not asked for when what it adds would read "+0.0%". The whip on an Ammonite Crab (Defence 10 x 64 = 640):
	 * 110 x 193 = 21,230, and 110 x 194 = 21,340 with a ring of 1 of slash, are 0.008% apart. On General Graardor they are 0.5%.
	 */
	@Test
	public void aPieceThatAddsNextToNothingIsNotAskedFor()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(7799, "Ammonite Crab").wear("Abyssal whip").wear(MELEE)
			.bare("Ultor ring");
		g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).aslash(1).build(), false);
		assertEquals(NOTHING, g.left());
		assertEquals(list("A ring"), g.attack(GRAARDOR, "General Graardor").left());
		assertEquals(100 * (194 / 193.0 - 1), g.gain(), 1e-9);
	}

	/**
	 * With a weapon that does nothing to the monster no piece adds a thing (OSRS Wiki, Kurask: only leaf-bladed weapons and
	 * broad ammunition hurt it), and none is asked for or off.
	 */
	@Test
	public void aWeaponThatDealsNothing()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(410, "Kurask").wear("Abyssal whip", "Masori body (f)").carry(MELEE);
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.off());
		g = new PiecesTest.Game().style(1).attack(410, "Kurask").wear("Twisted bow", "Dragon arrow", "Torva platebody").carry(RANGED);
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.off());
	}

	/**
	 * In flight the Archive Guardian takes nothing from a melee weapon that is no polearm: nothing is asked for until it lands.
	 * Of the two rings it is the one of accuracy with the whip and the one of strength with the scythe.
	 */
	@Test
	public void theArchiveGuardianInFlight()
	{
		int flight = 16659;
		for (int id : new int[]{GuardianLevels.GROUND, flight})
		{
			assertEquals("" + id, NOTHING, new PiecesTest.Game().attack(id, "Archive Guardian").wear("Scythe of Vitur").wear(MELEE)
				.carry("Bellator ring").left());
			assertEquals("" + id, id == flight ? NOTHING : list("Bellator ring"), new PiecesTest.Game().style(1)
				.attack(id, "Archive Guardian").wear("Abyssal whip").wear(MELEE).bare("Ultor ring").carry("Ultor ring", "Bellator ring")
				.left());
			assertEquals("" + id, list("Ultor ring"), new PiecesTest.Game().style(1).attack(id, "Archive Guardian")
				.wear("Noxious halberd").wear(MELEE).bare("Ultor ring").carry("Ultor ring").left());
		}
	}

	/**
	 * Once its own health is down to 33% the Archive Guardian does not land any more: its shield broken, it "will continue to
	 * levitate" (OSRS Wiki, The Fractured Archive/Strategies), in the form it has on the ground. Melee but a polearm's does not
	 * reach it then, as in flight; taken to 33% on the ground, it is in reach until it takes off.
	 */
	@Test
	public void theArchiveGuardianInTheAirToTheEnd()
	{
		int flight = 16659;
		int own = GuardianLevels.GROUND;
		// its form, the health shown, and whether melee reaches it
		int[][] fight = {{flight, 800, 800, 0}, {own, 1600, 1600, 1}, {own, 900, 1600, 1}, {flight, 800, 800, 0}, {own, 550, 1600, 1},
			{own, 400, 1600, 1}, {flight, 800, 800, 0}, {flight, 1, 800, 0}, {own, 400, 1600, 0}, {own, 60, 1600, 0}};
		for (String weapon : new String[]{"Scythe of Vitur", "Noxious halberd"})
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(flight, "Archive Guardian").wear(weapon).wear(MELEE)
				.wear("Dragon arrow").carry("Twisted bow").carry(RANGED);
			g.weaponNotice = true;
			for (int i = 0; i < fight.length; i++)
			{
				g.turns(fight[i][0]).shows(fight[i][1], fight[i][2]).pass(20);
				CombatCheckPlugin.WeaponAdvice a = g.plugin.weaponAdvice();
				String said = a == null ? null : g.name(a.itemId) + (a.text.startsWith("+") ? " by how much" : " " + a.text);
				assertEquals(weapon + ", " + i, fight[i][3] == 1 ? null
					: weapon.endsWith("halberd") ? "Twisted bow by how much" : "Twisted bow can hit", said);
			}
		}
	}

	/**
	 * With the game's boss health bar off, the bar above it shows after a hit alone. Back on the ground with 36% and first seen
	 * there at 32%, it is in reach; back with the 30% it took off with, it is not, before any hit too.
	 */
	@Test
	public void theArchiveGuardianWithTheHealthBarOff()
	{
		int flight = GuardianLevels.FLIGHT;
		int own = GuardianLevels.GROUND;
		// its form, the bar above it in hundredths, below 0 for none, and whether melee reaches it
		int[][] fight = {{flight, 50, 0}, {flight, 0, 0}, {own, -1, 1}, {own, 98, 1}, {own, 36, 1}, {flight, 100, 0}, {flight, 0, 0},
			{own, -1, 1}, {own, 32, 1}, {own, -1, 1}, {own, 30, 1}, {flight, 100, 0}, {flight, 0, 0}, {own, -1, 0}, {own, 28, 0}, {own, -1, 0}};
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(flight, "Archive Guardian").wear("Scythe of Vitur").wear(MELEE)
			.wear("Dragon arrow").carry("Twisted bow").carry(RANGED);
		g.weaponNotice = true;
		for (int i = 0; i < fight.length; i++)
		{
			g.bar = fight[i][1];
			g.turns(fight[i][0]).reads().pass(20);
			CombatCheckPlugin.WeaponAdvice a = g.plugin.weaponAdvice();
			assertEquals("" + i, fight[i][2] == 1 ? null : "Twisted bow can hit", a == null ? null : g.name(a.itemId) + " " + a.text);
		}
	}

	/** The boss health bar on, but a tick late, with a hit in between: what it took off with tells, not the first health seen. */
	@Test
	public void theArchiveGuardianSeenATickLate()
	{
		GuardianLevels levels = new GuardianLevels();
		Object it = new Object();
		levels.health(it, GuardianLevels.GROUND, 1600, 1600, true);
		levels.health(it, GuardianLevels.GROUND, 564, 1600, true);
		levels.flies(it);
		levels.health(it, GuardianLevels.GROUND, -1, -1, false);
		levels.health(it, GuardianLevels.GROUND, 500, 1600, true);
		assertFalse(levels.aloft(it));
		levels.flies(it);
		levels.health(it, GuardianLevels.GROUND, 500, 1600, true);
		assertTrue(levels.aloft(it));
		// first seen in the air, and the bar above it alone: it may have come back with more than the 32% the first hit left
		Object other = new Object();
		levels.flies(other);
		levels.health(other, GuardianLevels.GROUND, -1, -1, false);
		levels.health(other, GuardianLevels.GROUND, 32, 100, false);
		levels.health(other, GuardianLevels.GROUND, 32, 100, false);
		assertFalse(levels.aloft(other));
	}

	/**
	 * The Berserker necklace makes each hit of a TzHaar weapon a fifth higher, and has 10 of accuracy less than nothing (OSRS
	 * Wiki, Berserker necklace). The Toktz-xil-ak with no amulet: 107 x 133 = 14,231 and hits up to 29; with the necklace 110 x
	 * 123 = 13,530 and 30, each a fifth higher; with the Amulet of rancour 107 x 158 = 16,906 and 31. On General Graardor (259 x
	 * 154 = 39,886) the rancour deals more, on an Ammonite Crab (640) the necklace: that one is asked for, whether the other
	 * is on or not.
	 */
	@Test
	public void theBerserkerNecklaceOrABetterAmulet()
	{
		double raised = 1;
		for (int hit = 1; hit <= 30; hit++)
		{
			raised += hit * 6 / 5;
		}
		raised /= 31;
		String[] amulets = {"Berserker necklace", "Amulet of rancour"};
		for (int better = 0; better <= 1; better++)
		{
			double[] with = better == 0 ? new double[]{(1 - 642 / (2 * 13531.0)) * raised, (1 - 642 / (2 * 16907.0)) * mean(31)}
				: new double[]{13530 * raised, 16906 * mean(31)};
			double none = better == 0 ? (1 - 642 / (2 * 14232.0)) * mean(29) : 14231 * mean(29);
			for (int first = 0; first <= 1; first++)
			{
				PiecesTest.Game g = tzhaar(better).carry(amulets[first], amulets[1 - first]);
				assertEquals(list(amulets[better]), g.left());
				assertEquals(100 * (with[better] / none - 1), g.gain(), 1e-9);
			}
			assertEquals("the better on", NOTHING, tzhaar(better).wear(amulets[better]).carry(amulets[1 - better]).left());
			PiecesTest.Game g = tzhaar(better).wear(amulets[1 - better]).carry(amulets[better]);
			assertEquals("the other on", list(amulets[better]), g.left());
			assertEquals(100 * (with[better] / with[1 - better] - 1), g.gain(), 1e-9);
		}
	}

	private static PiecesTest.Game tzhaar(int monster)
	{
		return (monster == 0 ? new PiecesTest.Game().style(1).attack(7799, "Ammonite Crab") : graardor()).wear("Toktz-xil-ak")
			.wear(MELEE).bare("Amulet of rancour");
	}

	/**
	 * With any other weapon the necklace is 7 of strength for 10 of accuracy. The whip with it on: 110 x 158 = 17,380 and hits
	 * up to 35; with nothing there 110 x 168 = 18,480 and 34. On General Graardor it is better off, on an Ammonite Crab not.
	 */
	@Test
	public void aPieceWorseThanAnEmptySlotOnOneMonsterOnly()
	{
		PiecesTest.Game g = graardor().wear("Abyssal whip").wear(MELEE).wear("Berserker necklace");
		assertEquals(NOTHING, g.left());
		assertEquals(list("Berserker necklace"), g.off());
		assertEquals(100 * (18480 * mean(34) / (17380 * mean(35)) - 1), g.gain(), 1e-9);
		g.attack(7799, "Ammonite Crab").next();
		assertEquals(NOTHING, g.off());
	}

	/** An attack of the Dual macuahuitl (OSRS Wiki): two halves of the max hit, the second only when the first lands. */
	private static double twoHits(double lands, int max)
	{
		return lands * (mean(max / 2) + lands * mean(max - max / 2));
	}

	/**
	 * With the Blood Moon armour the next attack of the Dual macuahuitl comes a tick sooner after 33% of the attacks with one
	 * hit that lands and 55.11% of those with two (OSRS Wiki, Blood Moon armour). Its pieces have 10 of strength, Torva's 18.
	 * With the rest on:
	 * <ul>
	 * <li>on an Abyssal demon (Defence 144 x 84 = 12,096), 107 x 232 = 24,824 and up to 35 for the set, 37 for Torva: 4.5%
	 * more damage, in 3.62 ticks an attack for 4;
	 * <li>on General Graardor (39,886), 110 x 232 = 25,520 and 34 or 36: 2.4% less, and Torva stays on;
	 * <li>on the demon on a task, less than the Slayer helmet by itself.
	 * </ul>
	 */
	@Test
	public void theBloodMoonSetWhereItDealsMore()
	{
		double lands = 1 - 12098 / (2 * 24825.0);
		double ticks = 4 - lands * ((1 - lands) * 0.33 + lands * 0.5511);
		PiecesTest.Game g = abyssalDemon().wear("Dual macuahuitl").wear(MELEE).carry(BLOOD_MOON);
		assertEquals(list(BLOOD_MOON), g.left());
		assertEquals(100 * (twoHits(lands, 35) / ticks / (twoHits(lands, 37) / 4) - 1), g.gain(), 1e-9);
		assertEquals(NOTHING, g.attack(GRAARDOR, "General Graardor").left());
		assertEquals(NOTHING, abyssalDemon().task("Abyssal demons").wear("Dual macuahuitl").wear(MELEE).wear("Slayer helmet (i)")
			.carry(BLOOD_MOON).left());
		assertEquals(list("Slayer helmet (i)"), abyssalDemon().task("Abyssal demons").wear("Dual macuahuitl").wear(MELEE)
			.carry(BLOOD_MOON).carry("Slayer helmet (i)").left());
	}

	/**
	 * With its set the Blue Moon spear has a melee attack for nothing after 20% of the ice spells and 50% of the grasp spells
	 * that land, and after no other spell on autocast (OSRS Wiki, Blue Moon armour). On an Ammonite Crab, which everything
	 * hits, that is more than the Ancestral robes add; on General Graardor it is not. There is no percentage: the wiki does not
	 * tell with which style the spear attacks. With no spell on autocast it is not known whether the ones cast are of those:
	 * worn, the set stays on, and it is not asked for.
	 */
	@Test
	public void theBlueMoonSetWithTheSpellsThatHold()
	{
		int fireSurge = 51;
		int smokeBarrage = 43;
		int iceBarrage = 46;
		int undeadGrasp = 58;
		for (int spell : new int[]{iceBarrage, undeadGrasp})
		{
			PiecesTest.noPercentage(blueMoonSpear(7799, "Ammonite Crab", spell).wear(PiecesTest.MAGIC).carry(BLUE_MOON), BLUE_MOON);
			assertEquals(NOTHING, blueMoonSpear(GRAARDOR, "General Graardor", spell).wear(PiecesTest.MAGIC).carry(BLUE_MOON).left());
		}
		for (int spell : new int[]{fireSurge, smokeBarrage, 0})
		{
			assertEquals("" + spell, NOTHING, blueMoonSpear(7799, "Ammonite Crab", spell).wear(PiecesTest.MAGIC).carry(BLUE_MOON)
				.left());
			assertEquals("" + spell, spell == 0 ? NOTHING : list(PiecesTest.ANCESTRAL), blueMoonSpear(GRAARDOR, "General Graardor", spell)
				.wear(PiecesTest.MAGIC).wear(BLUE_MOON).carry(PiecesTest.ANCESTRAL).left());
		}
	}

	private static final String[] BLUE_MOON = {"Blue Moon helm", "Blue Moon chestplate", "Blue Moon tassets"};

	private static PiecesTest.Game blueMoonSpear(int id, String monster, int spell)
	{
		PiecesTest.Game g = new PiecesTest.Game().style(4).attack(id, monster).wear("Blue Moon spear");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, spell);
		return g;
	}

	/** Putting it on skulls the player (OSRS Wiki, Amulet of avarice), whatever it would add: it is never asked for. */
	@Test
	public void theAmuletOfAvariceIsNotAskedFor()
	{
		for (int id : new int[]{7940, GRAARDOR})
		{
			assertEquals(NOTHING, new PiecesTest.Game().style(1).attack(id, id == GRAARDOR ? "General Graardor" : "Revenant dragon")
				.wear("Abyssal whip").wear(MELEE).bare("Amulet of rancour").carry("Amulet of avarice").left());
		}
	}

	/**
	 * A ring with no bonus at all. Against a vampyre of tier 1 it adds a tenth to every hit, 37 for 34, and the Ultor ring 2
	 * to the max; one of tier 2 a weapon that is not of silver does not hurt without it (OSRS Wiki, Efaritay's aid).
	 */
	@Test
	public void efaritaysAidOverAnotherRing()
	{
		for (int tier = 1; tier <= 2; tier++)
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(tier == 1 ? 4437 : 4427, tier == 1 ? "Vampyre Juvenile"
				: "Vampyre Juvinate").wear("Abyssal whip").wear(MELEE).bare("Ultor ring").carry("Ultor ring", "Efaritay's aid");
			assertEquals("tier " + tier, list("Efaritay's aid"), g.left());
			assertEquals("tier " + tier + ": " + g.gain(), tier == 1, g.gain() > 0);
		}
		assertEquals("of no other monster", list("Ultor ring"), graardor().wear("Abyssal whip").wear(MELEE).bare("Ultor ring")
			.carry("Efaritay's aid", "Ultor ring").left());
	}

	/** The Void set of the void knights' own top and robe on, and the elite ones carried (OSRS Wiki, Elite Void Knight equipment). */
	@Test
	public void theEliteVoidOverTheOther()
	{
		String[] elite = {"Elite void top", "Elite void robe"};
		PiecesTest.Game g = graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).wear("Void ranger helm", "Void knight top",
			"Void knight robe", "Void knight gloves").carry(elite);
		assertEquals(list(elite), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);
		assertEquals("one of the two adds nothing", NOTHING, graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED)
			.wear("Void ranger helm", "Void knight top", "Void knight robe", "Void knight gloves").carry("Elite void top").left());
	}

	/** What only adds accuracy adds nothing where every attack lands. */
	@Test
	public void aPieceThatAddsNoDamageIsNotAskedFor()
	{
		StyleData.Monster always = alwaysHit();
		// the Boots of Brimstone give a bow accuracy and no strength
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(always.id, always.name).wear("Twisted bow", "Dragon arrow")
			.wear(RANGED).bare("Pegasian boots").carry("Boots of Brimstone");
		assertEquals(always.name, NOTHING, g.left());
		assertEquals(list("Boots of Brimstone"), g.attack(GRAARDOR, "General Graardor").left());
	}

	/**
	 * A worn piece that holds the weapon back is asked off where that adds damage. The Torva platebody (-18 of magic) with the
	 * Kodai wand on General Graardor: 108 x 74 against 89 x 362 = 32,218, 82 with the Ancestral hat and 100 with the platebody
	 * off too; hits up to 23 with the hat and without it. Where every attack lands neither adds a thing.
	 */
	@Test
	public void aPieceThatHoldsTheWeaponBack()
	{
		PiecesTest.Game g = graardor().wear("Kodai wand", "Torva platebody").carry("Ancestral hat");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 16);
		assertEquals(list("Ancestral hat"), g.left());
		assertEquals(list("Torva platebody"), g.off());
		assertEquals(100 * (100 / 74.0 - 1), g.gain(), 1e-9);
		// with "Pieces to take off" off it stays on in the percentage too
		g.takeOffPieces = false;
		assertEquals(list("Ancestral hat"), g.left());
		assertEquals(NOTHING, g.off());
		assertEquals(100 * (82 / 74.0 - 1), g.gain(), 1e-9);

		StyleData.Monster always = alwaysHit();
		g = new PiecesTest.Game().attack(always.id, always.name).wear("Kodai wand", "Torva platebody");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 16);
		assertEquals(NOTHING, g.left());
		assertEquals(always.name, NOTHING, g.off());
		// a carried piece that is not asked for, as it adds nothing there, does not have the worn one taken off for it
		assertEquals(NOTHING, g.carry("Ancestral robe top").left());
		assertEquals(always.name, NOTHING, g.off());
	}

	/** A set carried for another fight, that deals less than what is on, is not asked for; a forgotten piece still is. */
	@Test
	public void aSetThatDealsLessThanWhatIsOnIsNotAskedFor()
	{
		PiecesTest.Game g = graardor().wear("Twisted bow", "Dragon arrow").wear(RANGED).bare("Ava's assembler").carry(RANGED_VOID)
			.carry("Ava's assembler");
		g.prayers.add(Prayer.RIGOUR);
		assertEquals(list("Ava's assembler"), g.left());
		// of the melee set no piece alone is better left out, only the whole of it (the OSRS Wiki calculator: 3.17 a tick
		// with Torva and Barrows gloves, 3.14 with the set)
		assertEquals(NOTHING, graardor().wear("Scythe of Vitur").wear(MELEE).wear("Barrows gloves").carry("Void melee helm",
			"Elite void top", "Elite void robe", "Void knight gloves").left());
	}

	/**
	 * With the Salve amulet the ranged Void deals less on Vorkath than the Masori that is on (the OSRS Wiki calculator: 5.56 a
	 * second against 6.42), and still more than what is on without the amulet (5.18): the amulet alone is asked for.
	 */
	@Test
	public void aSetIsJudgedApartFromTheAmuletCarriedWithIt()
	{
		PiecesTest.Game g = vorkath().wear("Twisted bow", "Dragon arrow").wear(RANGED).carry(RANGED_VOID).carry("Salve amulet(ei)");
		assertEquals(list("Salve amulet(ei)"), g.left());
		assertTrue("" + g.gain(), g.gain() > 15);
	}

	/**
	 * With no Defence to get through, Torva deals more than the three pieces, though each of them is worth more than Torva's
	 * with the other two on (the OSRS Wiki calculator: 7.60 a second with Torva, 7.42 with the set, 7.41 without any one).
	 */
	@Test
	public void inquisitorsSetWhereItDealsLess()
	{
		assertEquals(NOTHING, new PiecesTest.Game().style(1).attack(7799, "Ammonite Crab").wear("Dual macuahuitl").wear(MELEE)
			.carry("Inquisitor's great helm", "Inquisitor's hauberk", "Inquisitor's plateskirt").left());
	}

	/**
	 * The Inquisitor's three pieces add 2.5% to a crush weapon (OSRS Wiki, Inquisitor's armour): with the two others on, each
	 * is worth it. On an Acidic Araxyte, which takes the max hit of every crush attack (OSRS Wiki, Acidic Araxyte), they only
	 * make up for the strength of the Torva they would take off: (132 x 212 + 320) / 640 = 44, 45 with the 2.5%, against 45 for
	 * 132 x 218. Only the ring is asked for, over the 42 of 132 x 206. On General Graardor their accuracy counts.
	 */
	@Test
	public void piecesThatOnlyMakeUpForWhatTheyReplace()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(13675, "Acidic Araxyte").wear("Abyssal bludgeon").wear(MELEE)
			.bare("Ultor ring").carry("Inquisitor's great helm", "Inquisitor's hauberk", "Inquisitor's plateskirt", "Ultor ring");
		g.prayers.add(Prayer.PIETY);
		assertEquals(list("Ultor ring"), g.left());
		assertEquals(100 * (45 / 42.0 - 1), g.gain(), 1e-9);
		assertEquals(4, g.attack(GRAARDOR, "General Graardor").left().size());
	}

	/**
	 * A Void set not whole yet and a Slayer helmet on its task (OSRS Wiki, Void Knight equipment and Slayer helmet): a tenth
	 * of accuracy and of strength, or a sixth of both. The whip alone on an Abyssal demon (Defence 144 x 84 = 12,096):
	 * <ul>
	 * <li>108 x 146 = 15,768 and hits up to 25 with neither, in the controlled style;
	 * <li>121 x 146 = 17,666 and 27 with the Void melee helm, in the accurate one;
	 * <li>18,396 and 29 with the Slayer helmet, in the controlled one: it is asked for, and no other piece.
	 * </ul>
	 */
	@Test
	public void theVoidSetOrTheSlayerHelmet()
	{
		String[] three = {"Elite void top", "Elite void robe", "Void knight gloves"};
		double neither = (1 - 12098 / (2 * 15769.0)) * mean(25);
		for (boolean worn : new boolean[]{true, false})
		{
			PiecesTest.Game g = abyssalDemon().wear("Abyssal whip").carry("Void melee helm", "Slayer helmet (i)");
			g = worn ? g.wear(three) : g.carry(three);
			assertEquals(worn ? 1 : 4, g.left().size());
			assertTrue(g.left().contains("Void melee helm"));
			assertEquals(100 * ((1 - 12098 / (2 * 17667.0)) * mean(27) / neither - 1), g.gain(), 1e-9);
			g.task("Abyssal demons");
			for (g.boost = 19; g.boost >= 0; g.boost--)
			{
				assertEquals("+" + g.boost, list("Slayer helmet (i)"), g.left());
			}
			g.boost = 0;
			g.next();
			assertEquals(100 * ((1 - 12098 / (2 * 18397.0)) * mean(29) / neither - 1), g.gain(), 1e-9);
		}
		// the helm of another style is no part of the set in use
		assertEquals(list("Slayer helmet (i)"), abyssalDemon().task("Abyssal demons").wear("Abyssal whip", "Void ranger helm")
			.wear(three).carry("Void melee helm", "Slayer helmet (i)").left());
	}

	/**
	 * Whole and worn, a set stays on: neither the Slayer helmet, nor a robe and an amulet with more bonuses, are asked for over
	 * it. Another set in the inventory, or a second piece of the same one, changes nothing.
	 */
	@Test
	public void aWholeSetWornStaysOn()
	{
		PiecesTest.Game g = abyssalDemon().task("Abyssal demons").wear("Abyssal whip", "Void melee helm", "Elite void top",
			"Elite void robe", "Void knight gloves").carry("Slayer helmet (i)");
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.carry("Void knight top").left());

		g = graardor().wear("Ahrim's staff", "Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt", "Amulet of the Damned")
			.carry("Ancestral robe top", "Occult necklace");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 51);
		assertEquals(NOTHING, g.left());
		assertEquals(NOTHING, g.carry("Void mage helm", "Elite void top", "Elite void robe", "Void knight gloves").left());
	}

	/**
	 * A whole set carried may be worth less than what is on, and one of its pieces more. The Bow of Faerdhinen with the
	 * Ferocious gloves (-16 of ranged) still on, on General Graardor (259 x 154 = 39,886): 107 x 303 = 32,421 and hits up to 31
	 * in the Masori armour; 117 x 237 = 27,729 and 34 with the elite Void set, 6% less; 107 x 319 = 34,133 and 31 with its
	 * gloves alone. Next to better gloves they are not asked for.
	 */
	@Test
	public void onePieceOfASetByItself()
	{
		PiecesTest.Game g = graardor().wear("Bow of Faerdhinen", "Venator ring").wear(RANGED).wear("Ferocious gloves").carry(RANGED_VOID);
		g.takeOffPieces = false;
		assertEquals(list("Void knight gloves"), g.left());
		assertEquals(100 * (319 / 303.0 - 1), g.gain(), 1e-9);
		// with "Pieces to take off" on, bare hands do as well
		g.takeOffPieces = true;
		assertEquals(NOTHING, g.left());
		assertEquals(list("Ferocious gloves"), g.off());
		assertEquals(100 * (319 / 303.0 - 1), g.gain(), 1e-9);
		assertEquals(list("Zaryte vambraces"), g.carry("Zaryte vambraces").left());
		assertEquals(NOTHING, g.off());
	}

	/**
	 * An enchanted Salve amulet adds 20%, one that is not 16.67% (OSRS Wiki, Salve amulet): of two that work with the weapon it
	 * is the one asked for, carried after the other or with the other on. On an Ankou (Defence 109 x 64 = 6,976):
	 * <ul>
	 * <li>the whip, 108 x 146 = 15,768 and hits up to 25, or 18,921 and 30;
	 * <li>the Bow of Faerdhinen, 107 x 192 = 20,544 and 28: 23,968 and 32 with the Salve amulet(i), 24,652 and 33 with the (ei).
	 * </ul>
	 */
	@Test
	public void theSalveAmuletThatAddsTheMost()
	{
		PiecesTest.Game g = ankou("Abyssal whip").carry("Salve amulet", "Salve amulet(ei)", "Salve amulet(i)");
		assertEquals(list("Salve amulet(ei)"), g.left());
		assertEquals(100 * ((1 - 6978 / (2 * 18922.0)) * mean(30) / ((1 - 6978 / (2 * 15769.0)) * mean(25)) - 1), g.gain(), 1e-9);
		assertEquals(list("Salve amulet(e)"), ankou("Abyssal whip").wear("Salve amulet(i)").carry("Salve amulet(e)").left());

		g = ankou("Bow of Faerdhinen").wear("Salve amulet(i)").carry("Salve amulet(e)");
		assertEquals("that one is for melee", NOTHING, g.left());
		assertEquals(list("Salve amulet(ei)"), g.carry("Salve amulet(ei)", "Necklace of anguish").left());
		assertEquals(100 * ((1 - 6978 / (2 * 24653.0)) * mean(33) / ((1 - 6978 / (2 * 23969.0)) * mean(32)) - 1), g.gain(), 1e-9);

		// by the melee bonus of the amulet, with no figure; the page of the other weapon does not say it of that one
		assertEquals(list("Salve amulet(e)"), ankou("Eclipse atlatl").wear("Salve amulet").carry("Salve amulet(i)", "Salve amulet(e)")
			.left());
		assertEquals(NOTHING, ankou("Hunter's spear").wear("Salve amulet(i)").carry("Salve amulet(e)", "Amulet of torture").left());
	}

	private static PiecesTest.Game ankou(String weapon)
	{
		return new PiecesTest.Game().style(1).attack(7257, "Ankou").wear(weapon);
	}

	/**
	 * Guthan's set is asked for with his warspear whatever it deals, for its healing. The other pieces are judged with it on:
	 * the ring of 12 of strength is asked for too, though all of it deals less than the Torva that is on. On General Graardor
	 * (259 x 154 = 39,886), at 108 x 139 = 15,012: hits up to 26 now, 23 with the set, 25 with both. So are Dharok's.
	 */
	@Test
	public void aPieceNextToASetWornForMoreThanItsDamage()
	{
		for (String[] set : new String[][]{{"Guthan's warspear", "Guthan's helm", "Guthan's platebody", "Guthan's chainskirt"},
			{"Dharok's greataxe", "Dharok's helm", "Dharok's platebody", "Dharok's platelegs"}})
		{
			PiecesTest.Game g = graardor().wear(set[0]).wear(TORVA).carry(set[1], set[2], set[3], "Ultor ring");
			assertEquals(list(set[1], set[2], set[3], "Ultor ring"), g.left());
			assertTrue("" + g.gain(), g.gain() < 0);
			if (set[0].startsWith("Guthan's"))
			{
				assertEquals(100 * (mean(25) / mean(26) - 1), g.gain(), 1e-9);
			}
			// a ring that takes 1 or 2 off the max hit is not, where there is no Defence for its accuracy to get through
			g = new PiecesTest.Game().style(1).attack(7799, "Ammonite Crab").wear(set[0]).wear(TORVA).carry(set[1], set[2], set[3]);
			g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).aslash(17).str(-8).build(), false);
			assertEquals(list(set[1], set[2], set[3]), g.left());
		}
	}

	/**
	 * The Amulet of the Damned is a part of Ahrim's set (OSRS Wiki, Amulet of the Damned): it is asked for with it, over an
	 * amulet with more bonuses. A quarter of the spells deal 30% more. Fire Surge on an Ammonite Crab, 10 x 64 = 640 of
	 * defence: 108 x 89 = 9,612 and hits up to 25 with a glory on, 108 x 147 = 15,876 and 25 with the set. With the Occult
	 * necklace on they are up to 27: the robes go with it, and the amulet stays in the inventory.
	 */
	@Test
	public void theAmuletOfTheDamnedWithItsSet()
	{
		String[] ahrim = {"Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt", "Amulet of the Damned"};
		PiecesTest.Game g = new PiecesTest.Game().attack(7799, "Ammonite Crab").wear("Ahrim's staff", "Amulet of glory").carry(ahrim);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 51);
		assertEquals(list(ahrim), g.left());
		int raised = 1;
		for (int hit = 1; hit <= 25; hit++)
		{
			raised += hit * 13 / 10;
		}
		double set = (1 - 642 / (2 * 15877.0)) * (0.75 * mean(25) + 0.25 * raised / 26);
		assertEquals(100 * (set / ((1 - 642 / (2 * 9613.0)) * mean(25)) - 1), g.gain(), 1e-9);

		g = new PiecesTest.Game().attack(7799, "Ammonite Crab").wear("Ahrim's staff", "Occult necklace").carry(ahrim);
		g.varbits.put(VarbitID.AUTOCAST_SPELL, 51);
		assertEquals(list(ahrim).subList(0, 3), g.left());

		// with the brothers that need no amulet it adds no damage: it is an amulet like any other
		g = new PiecesTest.Game().style(1).wear("Dharok's greataxe", "Dharok's helm", "Dharok's platebody", "Dharok's platelegs",
			"Amulet of rancour").carry("Amulet of the Damned");
		g.onlyInCombat = false;
		assertEquals("with nothing to work the damage out for", NOTHING, g.left());
		assertEquals(NOTHING, g.attack(7799, "Ammonite Crab").left());
	}

	/**
	 * Which of the two depends on what takes the other slot. On Vorkath with the scythe, the helmet and the Amulet of rancour
	 * have a roll of 110 x 236 x 7/6 = 30,286 and hits of 38, 19 and 9: more than the Salve amulet and the Torva helm, 107 x
	 * 211 x 6/5 = 27,092 and 40, 20 and 10. Torva and rancour: 107 x 236 = 25,252 and 36, 18 and 9. All below his defence
	 * roll of 38,356, so the chance goes as the roll does.
	 */
	@Test
	public void theBetterOfTheSlayerHelmetAndTheSalveAmulet()
	{
		double none = 25252 * (mean(36) + mean(18) + mean(9));
		double helmet = 30286 * (mean(38) + mean(19) + mean(9));
		double amulet = 27092 * (mean(40) + mean(20) + mean(10));
		String[] both = {"Slayer helmet (i)", "Salve amulet(ei)"};
		for (int first = 0; first <= 1; first++)
		{
			PiecesTest.Game g = blueDragons("Scythe of Vitur").wear(MELEE).carry(both[first], both[1 - first]);
			assertEquals(list("Slayer helmet (i)"), g.left());
			assertEquals(100 * (helmet / none - 1), g.gain(), 1e-9);
		}
		assertEquals("the better on", NOTHING, blueDragons("Scythe of Vitur").wear(MELEE).wear("Slayer helmet (i)")
			.carry("Torva full helm", "Salve amulet(ei)").left());
		PiecesTest.Game g = blueDragons("Scythe of Vitur").wear(MELEE).wear("Salve amulet(ei)").carry("Slayer helmet (i)", "Amulet of rancour");
		assertEquals("the other on", list("Slayer helmet (i)", "Amulet of rancour"), g.left());
		assertEquals(100 * (helmet / amulet - 1), g.gain(), 1e-9);
		// nothing better for the amulet's slot
		assertEquals(list("Salve amulet(ei)"), blueDragons("Scythe of Vitur").wear(MELEE).bare("Amulet of rancour").carry(both).left());
		// off the task there is only the amulet
		assertEquals(list("Salve amulet(ei)"), vorkath().wear("Scythe of Vitur").wear(MELEE).carry(both).left());
		// with no figure to tell by, the darts not being known, the amulet
		g = blueDragons("Toxic blowpipe").wear(RANGED).carry(both);
		assertEquals(list("Salve amulet(ei)"), g.left());
		assertTrue("" + g.gain(), Double.isNaN(g.gain()));
		assertEquals(list("Masori mask (f)"), blueDragons("Toxic blowpipe").wear(RANGED).wear(both)
			.carry("Masori mask (f)", "Necklace of anguish").left());
	}

	/** Against Vorkath on a task of blue dragons. */
	private static PiecesTest.Game blueDragons(String weapon)
	{
		return vorkath().task("Blue dragons").wear(weapon);
	}

	/**
	 * Of the Elemental amulet and a Salve amulet, the one the finished switch deals more with: 2 more on the base hit of the
	 * spell or 20% of accuracy and damage (OSRS Wiki, a page each). On Vorkath, with a Fire Strike: a roll of 39,177 and a
	 * max hit of 18 with the first, 42,661 and 16 with the second. With a Fire Wave: the same rolls, 40 and 42. With no
	 * amulet, 37,329 and 14 or 38. All below his defence roll, so the chance goes as the roll does.
	 */
	@Test
	public void theBetterOfTwoAmuletsForASpellOnTheUndead()
	{
		String[] amulets = {"Elemental amulet", "Salve amulet(ei)"};
		for (int better = 0; better <= 1; better++)
		{
			int spell = better == 0 ? 4 : 16;
			double none = 37329 * mean(better == 0 ? 14 : 38);
			double[] with = {39177 * mean(better == 0 ? 18 : 40), 42661 * mean(better == 0 ? 16 : 42)};
			for (int first = 0; first <= 1; first++)
			{
				PiecesTest.Game both = casting(spell).carry(amulets[first], amulets[1 - first]);
				assertEquals("spell " + spell, list(amulets[better]), both.left());
				assertEquals("spell " + spell, 100 * (with[better] / none - 1), both.gain(), 1e-9);
			}
			assertEquals("spell " + spell + ", the better on", NOTHING, casting(spell).wear(amulets[better])
				.carry(amulets[1 - better]).left());
			PiecesTest.Game other = casting(spell).wear(amulets[1 - better]).carry(amulets[better]);
			assertEquals("spell " + spell + ", the other on", list(amulets[better]), other.left());
			assertEquals("spell " + spell, 100 * (with[better] / with[1 - better] - 1), other.gain(), 1e-9);
		}
	}

	/** Against Vorkath with a spell of the standard book on autocast, all the magic gear but the amulet, and Augury. */
	private static PiecesTest.Game casting(int spell)
	{
		PiecesTest.Game g = new PiecesTest.Game().attack(VORKATH, "Vorkath").wear("Kodai wand", "Tome of Fire").wear(PiecesTest.MAGIC)
			.bare("Occult necklace");
		g.varbits.put(VarbitID.AUTOCAST_SPELL, spell);
		g.prayers.add(Prayer.AUGURY);
		return g;
	}

	/** Bork is stunned for some seconds, when every melee attack lands: a piece of accuracy stays asked for all the same. */
	@Test
	public void whatLastsSomeSecondsDoesNotChooseThePieces()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(BorkStun.BORK, "Bork").wear("Scythe of Vitur").wear(MELEE)
			.bare("Ultor ring");
		g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).aslash(20).acrush(20).build(), false);
		assertEquals(list("A ring"), g.left());
		assertTrue("" + g.gain(), g.gain() > 0);
		g.says("Oof.");
		assertEquals(list("A ring"), g.left());
		assertEquals("and adds nothing now", 0, g.gain(), 1e-9);
	}

	/**
	 * The set another weapon is weighed with has the helmet or the amulet, whichever deals the most, and never the two: they do
	 * not add up.
	 */
	@Test
	public void theOtherWeaponsSetHasOneOfTheHelmetAndTheAmulet()
	{
		String[][] carried = {{"Slayer helmet (i)"}, {"Salve amulet(ei)"}, {"Slayer helmet (i)", "Salve amulet(ei)"}};
		double[] figures = new double[carried.length];
		for (int i = 0; i < carried.length; i++)
		{
			PiecesTest.Game g = blueDragons("Abyssal whip").wear(MELEE).carry("Scythe of Vitur").carry(carried[i]);
			g.weaponNotice = true;
			g.pass(20);
			figures[i] = g.plugin.weaponAdvice().figure;
		}
		assertTrue("the two are not worth the same", Math.abs(figures[0] - figures[1]) > 0.01);
		assertEquals(Math.max(figures[0], figures[1]), figures[2], 1e-9);
	}

	/**
	 * Another weapon is counted with the pieces that are asked for once it is in hand, and those are chosen over all the levels
	 * of a potion: the whip on a Blue dragon with the Bellator ring, at the levels at which the Ultor ring deals more too.
	 */
	@Test
	public void theOtherWeaponsPiecesOverThePotion()
	{
		boolean less = false;
		for (int boost = 1; boost < 20; boost++)
		{
			PiecesTest.Game g = whip(265, "Blue dragon").wear("Torag's hammers").carry("Abyssal whip", "Bellator ring");
			double figure = after(g, boost).figure;
			g = whip(265, "Blue dragon").wear("Bellator ring").carry("Ultor ring", "Scythe of Vitur");
			assertEquals("+" + boost, inHand(after(g, boost)), figure, 1e-9);
			less |= figure < inHand(after(whip(265, "Blue dragon").carry("Scythe of Vitur"), boost));
		}
		assertTrue(less);
	}

	/**
	 * It is so for every weapon carried, and not only for the best of them at the levels of now: chosen at those alone, the
	 * pieces can stop short of the best ones, as a point of strength may add nothing until another is there. The fang on a
	 * Mithril dragon, with the Dragon hunter lance in hand, deals from 2% to 4% more from +16 to +6, and would not be named
	 * at four of those levels.
	 */
	@Test
	public void anotherWeaponDoesNotComeAndGoAsAPotionWearsOff()
	{
		PiecesTest.Game g = new PiecesTest.Game().attack(2919, "Mithril dragon").wear("Dragon hunter lance", "Berserker necklace",
			"Inquisitor's hauberk", "Primordial boots", "Bellator ring").carry("Osmumten's fang", "Torva platebody");
		g.add(1, "A cape", ItemEquipmentStats.builder().slot(CAPE).acrush(6).str(1).build(), true);
		g.add(2, "Gloves", ItemEquipmentStats.builder().slot(GLOVES).astab(9).aslash(9).acrush(9).str(9).build(), true);
		g.prayers.add(Prayer.PIETY);
		for (int boost = 16; boost > 5; boost--)
		{
			CombatCheckPlugin.WeaponAdvice fang = after(g, boost);
			assertNotNull("+" + boost, fang);
			assertEquals(PiecesTest.Game.id("Osmumten's fang"), fang.itemId);
		}
	}

	/**
	 * The Brimstone ring next to a ring of the same bonuses: a quarter of the casts meet a tenth less of Kree'arra's roll, 209
	 * x 264 = 55,176, or 49,658. Worn, it stays on for a ring that adds less than that.
	 */
	@Test
	public void theBrimstoneRingByWhatItTakesOffTheRoll()
	{
		for (boolean worn : new boolean[]{false, true})
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(3162, "Kree'arra").wear("Sanguinesti staff").wear(PiecesTest.MAGIC);
			g.add(22975, "Brimstone ring", ItemEquipmentStats.builder().slot(RING).amagic(6).build(), worn);
			g.add(1, "A ring", ItemEquipmentStats.builder().slot(RING).amagic(worn ? 7 : 6).build(), !worn);
			assertEquals(worn ? NOTHING : list("Brimstone ring"), g.left());
			assertEquals(worn ? Double.NaN : 25 * (55177 / 49659.0 - 1), g.gain(), 1e-9);
		}
	}

	/**
	 * Crush deals its max hit to the husks of Phosani's Nightmare every time (OSRS Wiki, Phosani's Nightmare): the Inquisitor's
	 * mace carried, 39 every 4 ticks. The Ghrazi rapier in hand has a max hit of 39 too, and 107 x 211 = 22,577 against 29 x 84 =
	 * 2,436.
	 */
	@Test
	public void aCrushWeaponForPhosanisHusks()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(9466, "Husk").wear("Ghrazi rapier").wear(MELEE)
			.carry("Inquisitor's mace");
		CombatCheckPlugin.WeaponAdvice a = after(g, 0);
		assertNotNull(a);
		assertEquals("Inquisitor's mace", g.name(a.itemId));
		assertEquals(100 * (39 / ((1 - 2438 / (2 * 22578.0)) * mean(39)) - 1), a.gain, 1e-9);
	}

	/** A husk has 20 hitpoints: by the time to kill, the godsword's one attack of 6 ticks is no better than the Scythe's of 5. */
	@Test
	public void byTheTimeToKillPhosanisHusks()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(9466, "Husk").wear("Scythe of Vitur").wear(MELEE)
			.carry("Bandos godsword");
		g.byTimeToKill = true;
		assertNull(after(g, 19));
	}

	/** Nor is the godsword, with a baboon of Ba-Ba's: one shot of the crossbow takes its 10 hitpoints, the bolt's effect no more. */
	@Test
	public void byTheTimeToKillBaBasBaboons()
	{
		PiecesTest.Game g = new PiecesTest.Game().style(1).attack(11781, "Baboon").wear("Zaryte crossbow").wear(RANGED)
			.wear("Ruby dragon bolts (e)").carry("Bandos godsword").carry(MELEE);
		g.byTimeToKill = true;
		assertNull(after(g, 13));
	}

	/** The weapon pointed at after a while with a potion on, and what it says the one in hand deals. */
	private static CombatCheckPlugin.WeaponAdvice after(PiecesTest.Game g, int boost)
	{
		g.boost = boost;
		g.weaponNotice = true;
		g.pass(20);
		return g.plugin.weaponAdvice();
	}

	private static double inHand(CombatCheckPlugin.WeaponAdvice a)
	{
		return a.figure / (1 + a.gain / 100);
	}

	/**
	 * The Blue Moon set's melee attacks are an estimate, for the pieces alone: next to it no other weapon is pointed at, in the
	 * inventory or in the bank.
	 */
	@Test
	public void noOtherWeaponNextToAnEstimate()
	{
		int iceBlitz = 42;
		for (boolean bank : new boolean[]{false, true})
		{
			PiecesTest.Game[] games = new PiecesTest.Game[3];
			for (int i = 0; i < games.length; i++)
			{
				games[i] = blueMoonSpear(7799, "Ammonite Crab", iceBlitz).wear(PiecesTest.MAGIC);
				games[i].weaponNotice = true;
			}
			games[1].wear(BLUE_MOON);
			games[2].carry(BLUE_MOON);
			for (int i = 0; i < games.length; i++)
			{
				(bank ? games[i].bank("Tumeken's shadow") : games[i].carry("Tumeken's shadow")).pass(20);
				assertEquals(i + (bank ? ", the bank" : ""), i == 0,
					(bank ? games[i].plugin.bankAdvice() : games[i].plugin.weaponAdvice()) != null);
			}
		}
	}

	/** The line of the bank is worked out again with another spell on autocast, and says what it does with that one from the start. */
	@Test
	public void theBanksWeaponWithAnotherSpellOnAutocast()
	{
		int fireSurge = 51;
		int fireStrike = 4;
		int iceBlitz = 42;
		for (String[] worn : new String[][]{{"Kodai wand"}, {"Blue Moon spear", "Blue Moon helm", "Blue Moon chestplate", "Blue Moon tassets"}})
		{
			PiecesTest.Game g = null;
			for (int spell : new int[]{fireSurge, fireStrike, iceBlitz, fireSurge})
			{
				PiecesTest.Game fresh = new PiecesTest.Game().style(4).attack(GRAARDOR, "General Graardor").wear(worn).bank("Tumeken's shadow");
				fresh.varbits.put(VarbitID.AUTOCAST_SPELL, spell);
				fresh.pass(20);
				g = g == null ? fresh : g;
				g.varbits.put(VarbitID.AUTOCAST_SPELL, spell);
				g.pass(20);
				CombatCheckPlugin.WeaponAdvice then = g.plugin.bankAdvice();
				CombatCheckPlugin.WeaponAdvice expected = fresh.plugin.bankAdvice();
				assertEquals(worn[0] + " " + spell, worn.length > 1 && spell == iceBlitz, expected == null);
				assertEquals(worn[0] + " " + spell, expected == null ? null : expected.text, then == null ? null : then.text);
			}
		}
	}

	/**
	 * The weapon in hand is weighed against another with the pieces that are asked for on, and no others: the whip on a Fire
	 * giant with the Ultor ring, not with the Bellator ring, whose bonuses are higher.
	 */
	@Test
	public void theWeaponInHandWithTheSwitchAskedFor()
	{
		for (boolean asked : new boolean[]{true, false})
		{
			PiecesTest.Game g = new PiecesTest.Game().style(1).attack(7251, "Fire giant").wear("Abyssal whip").wear(MELEE)
				.bare("Ultor ring").carry("Bellator ring", "Ultor ring", "Scythe of Vitur");
			g.weaponNotice = true;
			g.missingPieces = asked;
			g.pass(20);
			double lands = 1 - 4960 / (2 * 21231.0);
			assertEquals(lands * mean(36) / 4, g.plugin.weaponAdvice().figure / (1 + g.plugin.weaponAdvice().gain / 100), 1e-9);
		}
	}

	/** The mean of the hits up to a max, a 0 being a 1. */
	private static double mean(int max)
	{
		return (max * (max + 1) / 2 + 1) / (double) (max + 1);
	}
}
