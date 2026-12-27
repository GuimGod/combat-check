/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.api.Prayer;
import net.runelite.api.gameval.AnimationID;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Before;
import org.junit.Test;

/**
 * What the special attacks took from a monster and it gets back in the middle of a fight, and what stays with it while it is
 * out of sight. The pages of the OSRS Wiki are named in each test, as they were on 2026-12-26.
 */
public class DrainsBackTest
{
	private FakeGame g;

	@Before
	public void game()
	{
		again();
	}

	private void again()
	{
		g = new FakeGame();
		g.party(2);
		g.bare().wear(FakeGame.MELEE).wear("Scythe of vitur").pray(Prayer.PIETY).stance("Aggressive");
	}

	private FakeGame.Mob fight(int id)
	{
		FakeGame.Mob boss = g.spawn(id);
		g.attack(boss).tick();
		return boss;
	}

	private void friend(FakeGame.Mob on, SpecialWeapon weapon, int hit)
	{
		g.partySpecial(2, on, weapon, hit);
		g.ticks(2);
	}

	/** She is out of sight for ten ticks at a third of her health; the same NPC comes back, as low as she was. */
	@Test
	public void moiaComesBackAsSheWas()
	{
		g.archive(2);
		FakeGame.Mob moia = fight(16667);
		friend(moia, SpecialWeapon.TONALZTICS_OF_RALOS, 2);
		double before = g.figure(moia);
		assertEquals("Def 0 | Ralos 1 spec (2hits)", moia.defence());
		g.leave(moia);
		g.ticks(10);
		g.come(moia);
		g.tick();
		assertEquals("Def 0 | Ralos 1 spec (2hits)", moia.defence());
		assertEquals(before, g.figure(moia), 1e-9);
	}

	/** So does the Giant Mole, who burrows away: nothing says it heals its Defence there. */
	@Test
	public void theGiantMoleComesBackAsItWas()
	{
		FakeGame.Mob mole = fight(5779);
		friend(mole, SpecialWeapon.DRAGON_WARHAMMER, 40);
		assertEquals("Def 140 | DWH x1", mole.defence());
		g.leave(mole);
		g.ticks(6);
		g.come(mole);
		g.tick();
		assertEquals("Def 140 | DWH x1", mole.defence());
		// one that died is another one when it comes
		g.die(mole);
		g.ticks(5);
		mole.dead = false;
		mole.health(1);
		g.come(mole);
		g.tick();
		assertNull(mole.defence());
	}

	/** With a quarter more of its health than it left with, it is not the same life: killed meanwhile, or the fight again. */
	@Test
	public void anotherLifeWhenItComesBack()
	{
		for (int id : new int[]{5779, 16667})
		{
			again();
			g.archive(2);
			FakeGame.Mob it = fight(id);
			friend(it, SpecialWeapon.DRAGON_WARHAMMER, 40);
			String lowered = it.defence();
			assertNotNull(lowered);
			it.health(0.4);
			g.tick();
			g.leave(it);
			g.ticks(50);
			it.ratio = -1;
			it.scale = -1;
			g.come(it);
			g.tick();
			assertNotNull("nothing tells its health", it.defence());
			it.health(0.5);
			g.tick();
			assertNotNull("a little healed", it.defence());
			it.health(0.95);
			g.tick();
			assertNull(it.name, it.defence());
			friend(it, SpecialWeapon.DRAGON_WARHAMMER, 40);
			assertEquals("counted anew", lowered, it.defence());
		}
	}

	private FakeGame.Mob yama()
	{
		g.instance = true;
		return fight(14176);
	}

	/** "Drained stats still remain" while the players are at his judge, some 50 tiles away (Yama/Strategies). */
	@Test
	public void yamaOutOfSightAtHisJudge()
	{
		FakeGame.Mob yama = yama();
		g.display(yama, 1660, 2500);
		g.tick();
		friend(yama, SpecialWeapon.DRAGON_WARHAMMER, 40);
		String lowered = yama.defence();
		assertTrue(lowered, lowered.endsWith("DWH x1"));
		g.leave(yama);
		g.display(null, 0, 0);
		g.ticks(40);
		yama = g.comesBack(yama);
		g.attack(yama).tick();
		assertNotNull(yama.defence());
		assertTrue(yama.defence(), yama.defence().endsWith("DWH x1"));
	}

	/** Out of the instance or dead at the end: what comes with the same index is the Yama of another fight. */
	@Test
	public void anotherYama()
	{
		for (int way = 0; way < 3; way++)
		{
			again();
			g.party(2);
			FakeGame.Mob yama = yama();
			g.display(yama, 1660, 2500);
			g.tick();
			friend(yama, SpecialWeapon.DRAGON_WARHAMMER, 40);
			if (way == 1)
			{
				// "he can be immediately challenged again", in the same instance: the display told of his end
				g.display(yama, 0, 2500);
				g.tick();
			}
			g.leave(yama);
			g.display(null, 0, 0);
			if (way == 2)
			{
				// a friend's message that waits for him is of the fight that is over
				g.partySpecial(2, yama, SpecialWeapon.DRAGON_WARHAMMER, 40);
			}
			g.instance = way == 1;
			g.ticks(20);
			g.instance = true;
			yama = g.comesBack(yama);
			g.attack(yama).ticks(2);
			assertNull("" + way, yama.defence());
		}
	}

	/** Two drains go by the damage before his half: "175 damage" shown takes 350 levels. A hammer takes a share, as always. */
	@Test
	public void theCorporealBeast()
	{
		FakeGame.Mob corp = fight(319);
		g.special("Bandos godsword", corp, 30);
		assertEquals("Def 250 | BGS x1", corp.defence());
		g.leave(corp);
		corp = fight(319);
		friend(corp, SpecialWeapon.BANDOS_GODSWORD, 30);
		assertEquals("Def 250 | BGS x1", corp.defence());
		g.leave(corp);
		corp = fight(319);
		friend(corp, SpecialWeapon.BARRELCHEST_ANCHOR, 40);
		assertEquals("Def 302 | Anchor x1", corp.defence());
		g.leave(corp);
		corp = fight(319);
		friend(corp, SpecialWeapon.DRAGON_WARHAMMER, 20);
		assertEquals("Def 217 | DWH x1", corp.defence());
		// another boss takes the damage shown
		FakeGame.Mob graardor = fight(2215);
		friend(graardor, SpecialWeapon.BANDOS_GODSWORD, 30);
		assertEquals("Def 220 | BGS x1", graardor.defence());
	}

	/** A friend's godsword that is read from what the game shows is counted by the whole damage on him too. */
	@Test
	public void anEstimatedGodswordOnTheCorporealBeast()
	{
		FakeGame.Mob corp = fight(319);
		g.ticks(3);
		outsider(corp, SpecialWeapon.BANDOS_GODSWORD, AnimationID.BGS_SPECIAL_PLAYER, 30);
		String lowered = corp.defence();
		assertNotNull(lowered);
		assertEquals("Def 250 | BGS x1", lowered.replace("~", ""));
	}

	private void outsider(FakeGame.Mob on, SpecialWeapon weapon, int animation, int hit)
	{
		FakeGame.Someone who = g.player(2);
		who.weapon = weapon.getItemID()[0];
		who.facing = on.npc;
		g.animate(who, animation);
		g.tick();
		who.animation = -1;
		g.hit(on, hit, false);
		g.ticks(5);
	}

	/** A friend's first one is estimated as it lands; its message comes when the monster is out of sight. */
	@Test
	public void theMessageOfAnEstimatedOne()
	{
		FakeGame.Mob corp = fight(319);
		g.ticks(3);
		FakeGame.Someone who = g.player(2);
		who.weapon = SpecialWeapon.DRAGON_WARHAMMER.getItemID()[0];
		who.facing = corp.npc;
		g.animate(who, AnimationID.DRAGON_WARHAMMER_SA_PLAYER);
		g.tick();
		who.animation = -1;
		g.hit(corp, 40, false);
		g.tick();
		String lowered = corp.defence();
		assertTrue(lowered, lowered.endsWith("DWH x1"));
		g.leave(corp);
		g.partySpecial(2, corp, SpecialWeapon.DRAGON_WARHAMMER, 40);
		g.ticks(10);
		corp = g.comesBack(corp);
		g.attack(corp).tick();
		assertEquals(lowered.replace("~", ""), corp.defence().replace("~", ""));
	}

	/** They lie dead in another form and get up as the same NPC, with nothing taken from them. */
	@Test
	public void theNextKillOfTheSameNpc()
	{
		int[][] forms = {{16305, 16308, 16307, 16305}, {16309, 16312, 16311, 16309}, {12191, 12192, 12191}, {12195, 12196, 12195},
			{9425, 378, 9425}, {9428, 378, 9425}, {11154, 377, 9416}, {13668, 13669, 13668}};
		for (int[] form : forms)
		{
			for (SpecialWeapon weapon : new SpecialWeapon[]{SpecialWeapon.ELDER_MAUL, SpecialWeapon.EYE_OF_AYAK})
			{
				again();
				FakeGame.Mob boss = fight(form[0]);
				int magic = g.target(boss).magic;
				int defence = g.target(boss).defenceLevel;
				friend(boss, weapon, 45);
				assertNotNull(form[0] + " " + weapon, boss.defence());
				for (int i = 1; i < form.length; i++)
				{
					g.change(boss, form[i]);
					g.ticks(5);
				}
				assertNull(form[0] + " " + weapon, boss.defence());
				if (form[0] == boss.id)
				{
					assertEquals(defence, g.target(boss).defenceLevel);
					assertEquals(magic, g.target(boss).magic);
				}
			}
		}
	}

	/** "After changing forms he will reset any stat reductions": by the form he cannot be attacked in, or straight. */
	@Test
	public void theSecondFormOfVetionAndCalvarion()
	{
		int[][] forms = {{6611, 12002, 6612}, {6611, 6612}, {11993, 11995, 11994}, {11993, 11994}};
		for (int[] form : forms)
		{
			again();
			FakeGame.Mob boss = fight(form[0]);
			double full = g.figure(boss);
			friend(boss, SpecialWeapon.DRAGON_WARHAMMER, 40);
			assertNotEquals(full, g.figure(boss), 1e-9);
			for (int i = 1; i < form.length; i++)
			{
				g.change(boss, form[i]);
				g.ticks(5);
			}
			assertNull("" + form[0], boss.defence());
			assertEquals(full, g.figure(boss), 1e-9);
		}
	}

	/** "They will restore all drained stats upon retreating into their shell" (Vanguard). */
	@Test
	public void theVanguardsShell()
	{
		for (int form : new int[]{7527, 7528, 7529})
		{
			for (int shell : new int[]{7525, 7526})
			{
				again();
				g.cox(1, false);
				FakeGame.Mob vanguard = fight(form);
				int full = g.target(vanguard).defenceLevel;
				friend(vanguard, SpecialWeapon.ELDER_MAUL, 60);
				assertNotNull(vanguard.defence());
				g.change(vanguard, shell);
				g.ticks(8);
				g.change(vanguard, form);
				g.tick();
				assertNull(vanguard.defence());
				assertEquals(full, g.target(vanguard).defenceLevel);
			}
		}
	}

	/** "Vasa does not restore his Defence [...] if the crystal dies before Vasa finishes siphoning" (Vasa Nistirio). */
	@Test
	public void vasaAtTheCrystal()
	{
		for (boolean dies : new boolean[]{false, true})
		{
			again();
			g.cox(1, false);
			FakeGame.Mob vasa = fight(7566);
			int full = g.target(vasa).defenceLevel;
			friend(vasa, SpecialWeapon.ELDER_MAUL, 60);
			assertEquals("Def 114 | Maul x1", vasa.defence());
			FakeGame.Mob crystal = g.spawn(7568);
			g.change(vasa, 7567);
			g.ticks(40);
			if (dies)
			{
				g.die(crystal);
				g.change(vasa, 7566);
				g.tick();
				assertNotNull(vasa.defence());
				continue;
			}
			g.ticks(26);
			g.change(vasa, 7566);
			g.leave(crystal);
			g.tick();
			assertNull(vasa.defence());
			assertEquals(full, g.target(vasa).defenceLevel);
		}
	}

	/** "Upon reaching 0 health, the Whisperer will heal 140 hitpoints, restore any drained stats", the Eye of Ayak's too. */
	@Test
	public void theWhisperersEnrage()
	{
		for (boolean display : new boolean[]{true, false})
		{
			for (int id : new int[]{12204, 12205})
			{
				again();
				FakeGame.Mob her = fight(id);
				int defence = g.target(her).defenceLevel;
				int magic = g.target(her).magic;
				friend(her, SpecialWeapon.ELDER_MAUL, 60);
				friend(her, SpecialWeapon.EYE_OF_AYAK, 20);
				assertNotNull(her.defence());
				if (display)
				{
					g.display(her, 0, 900);
					g.tick();
					g.display(her, 140, 900);
				}
				else
				{
					her.health(0);
					g.tick();
					her.health(140 / 900.0);
				}
				g.ticks(2);
				assertNull(her.defence());
				assertEquals(defence, g.target(her).defenceLevel);
				assertEquals(magic, g.target(her).magic);
			}
		}
	}

	/**
	 * "Any drained Defence levels will be restored after a screech, though defence bonuses will remain", and his Magic (Maggot
	 * King/Strategies).
	 */
	@Test
	public void theMaggotKingsScreech()
	{
		FakeGame.Mob king = fight(15742);
		int magic = g.target(king).magic;
		g.special("Elder maul", king, 50);
		assertEquals("Def 130 | Maul x1", king.defence());
		screech(king);
		assertNull(king.defence());
		assertEquals(200, g.target(king).defenceLevel);
		// the Eye of Ayak's and the Accursed sceptre's on magic stay
		g.special("Eye of ayak", king, 50);
		g.special("Accursed sceptre", king, 30);
		assertEquals(magic - 50, g.target(king).magic);
		assertEquals(170, g.target(king).magicLevel);
		assertEquals(170, g.target(king).defenceLevel);
		screech(king);
		assertEquals(magic - 50, g.target(king).magic);
		assertEquals(170, g.target(king).magicLevel);
		assertEquals(200, g.target(king).defenceLevel);
	}

	private void screech(FakeGame.Mob king)
	{
		g.animate(king, AnimationID.MAGGOT_KING_SCREECH);
		g.tick();
		g.animate(king, -1);
		g.tick();
	}

	/** "As Magic Defence is not a stat, NPCs cannot restore it, and the reduction remains until the target is killed". */
	@Test
	public void whatTheEyeOfAyakTookStays()
	{
		// Kephri has her Defence back for her last phase
		FakeGame.Mob kephri = fight(11719);
		friend(kephri, SpecialWeapon.EYE_OF_AYAK, 50);
		friend(kephri, SpecialWeapon.BANDOS_GODSWORD, 15);
		assertEquals(150, g.target(kephri).magic);
		assertEquals(65, g.target(kephri).defenceLevel);
		g.change(kephri, 11721);
		g.tick();
		assertEquals(150, g.target(kephri).magic);
		assertEquals(80, g.target(kephri).defenceLevel);
		g.die(kephri);
		assertEquals(200, g.target(fight(11719)).magic);
		// a Vanguard in its shell
		again();
		g.cox(1, false);
		FakeGame.Mob vanguard = fight(7529);
		int magic = g.target(vanguard).magic;
		friend(vanguard, SpecialWeapon.EYE_OF_AYAK, 10);
		g.change(vanguard, 7526);
		g.ticks(5);
		g.change(vanguard, 7529);
		g.tick();
		assertEquals(magic - 10, g.target(vanguard).magic);
		// Ocellus from one phase to the next, and in his last quadrant
		again();
		g.archive(3);
		FakeGame.Mob ocellus = fight(16675);
		int last = FakeGame.DATA.monster(16677).magic;
		friend(ocellus, SpecialWeapon.EYE_OF_AYAK, 40);
		friend(ocellus, SpecialWeapon.ELDER_MAUL, 60);
		g.change(ocellus, 16677);
		g.tick();
		assertEquals(last - 40, g.target(ocellus).magic);
		assertEquals(FakeGame.DATA.monster(16677).level, g.target(ocellus).defenceLevel);
		g.say(ocellus, "End...");
		g.tick();
		assertEquals(OcellusLastPhase.OPEN - 40, g.target(ocellus).magic);
		assertEquals(OcellusLastPhase.LAST_DEFENCE, g.target(ocellus).defenceLevel);
	}

	/**
	 * The levels lost after a phase begins come back a minute after they were lost, as before what the Eye of Ayak took was
	 * kept through the change: keeping it starts no other minute.
	 */
	@Test
	public void whatIsKeptStartsNoOtherMinute()
	{
		FakeGame.Mob kephri = fight(11719);
		friend(kephri, SpecialWeapon.EYE_OF_AYAK, 50);
		g.ticks(60);
		g.change(kephri, 11721);
		g.tick();
		friend(kephri, SpecialWeapon.BANDOS_GODSWORD, 15);
		assertEquals(65, g.target(kephri).defenceLevel);
		g.ticks(60);
		assertEquals("a minute after the Eye of Ayak's", 65, g.target(kephri).defenceLevel);
		g.ticks(40);
		assertEquals(66, g.target(kephri).defenceLevel);
	}
}
