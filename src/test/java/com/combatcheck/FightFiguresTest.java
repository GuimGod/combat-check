/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.api.Prayer;
import org.junit.Test;

/**
 * What the figures of a fight count that the table of monsters does not say: the bosses that change in the middle of the
 * fight and stay changed, and the rules of one monster. The figures are the OSRS Wiki calculator's with the numbers of each
 * phase; the ones it does not have say how they come from its own (pages of 2026-12-26).
 */
public class FightFiguresTest
{
	private static final double NEAR = 0.001;
	private static final int FIRE_WAVE = 16;
	private static final int FIRE_SURGE = 51;
	private static final int ICE_BARRAGE = 46;
	private static final int WIND_SURGE = 48;
	/** Seconds between two attacks with the whip and the trident, and with the bow. */
	private static final double FOUR_TICKS = 2.4;
	private static final double FIVE_TICKS = 3.0;

	private final FakeGame g = new FakeGame();

	private FakeGame.Mob fight(int id)
	{
		FakeGame.Mob boss = g.spawn(id);
		g.attack(boss);
		return boss;
	}

	private void melee(String weapon)
	{
		g.bare().wear(FakeGame.MELEE).pray(Prayer.PIETY).wear(weapon);
	}

	private void ranged(String weapon, String... ammo)
	{
		g.bare().wear(FakeGame.RANGED).pray(Prayer.RIGOUR).wear(weapon).wear(ammo).stance("Rapid");
	}

	private void magic(String weapon)
	{
		g.bare().wear(FakeGame.MAGIC).pray(Prayer.AUGURY).wear(weapon).style(0);
	}

	private double now(FakeGame.Mob boss)
	{
		g.tick();
		return g.figure(boss);
	}

	/** "Reduced by roughly 85%" (Ezekiel): no figure for a number nobody gives. */
	@Test
	public void magicOnEzekiel()
	{
		g.archive(3);
		FakeGame.Mob ezekiel = fight(16652);
		for (String staff : new String[]{"Trident of the swamp", "Tumeken's shadow", "Sanguinesti staff"})
		{
			magic(staff);
			assertTrue(staff, Double.isNaN(now(ezekiel)));
		}
		for (int spell : new int[]{FIRE_SURGE, ICE_BARRAGE})
		{
			magic("Harmonised nightmare staff");
			g.autocast(spell, false);
			assertTrue("spell " + spell, Double.isNaN(now(ezekiel)));
		}
		melee("Abyssal whip");
		assertTrue(now(ezekiel) > 0);
		ranged("Twisted bow", "Dragon arrow");
		assertTrue(now(ezekiel) > 0);
	}

	/** The judge: every attack at its highest hit, but of a weapon that hits more than once only the first (Yama/Strategies). */
	@Test
	public void theJudgeOfYama()
	{
		FakeGame.Mob judge = fight(14180);
		// 43, without the 21 and the 10 the calculator adds: one hit in five ticks
		melee("Scythe of vitur");
		assertEquals(43 / 5.0 / 0.6, now(judge), NEAR);
		// the others that hit twice, by their first hit: half of the calculator's 44, 42, 58 and 42 at once, 30 of its 42
		melee("Dual macuahuitl");
		assertEquals(22 / 4.0 / 0.6, now(judge), NEAR);
		melee("Torag's hammers");
		assertEquals(21 / 5.0 / 0.6, now(judge), NEAR);
		ranged("Dark bow", "Dragon arrow");
		assertEquals(29 / 8.0 / 0.6, now(judge), NEAR);
		ranged("Tonalztics of ralos");
		assertEquals(21 / 6.0 / 0.6, now(judge), NEAR);
		magic("Twinflame staff");
		g.autocast(FIRE_WAVE, false);
		assertEquals(30 / 6.0 / 0.6, now(judge), NEAR);
		// Karil's set hits again one time in four, for half
		ranged("Karil's crossbow", "Bolt rack");
		FakeGame.Mob graardor = g.spawn(2215);
		for (FakeGame.Mob mob : new FakeGame.Mob[]{judge, graardor})
		{
			g.attack(mob).tick();
			SetCalc.Loadout karils = g.loadout();
			SetCalc.Player me = g.part("stats", SetCalc.Player.class);
			double alone = SetCalc.perTick(karils, me, g.target(mob), false);
			karils.karilsSet = true;
			double set = SetCalc.perTick(karils, me, g.target(mob), false);
			assertEquals(mob.name, mob == judge ? alone : alone * 1.12, set, alone * 0.01);
			assertEquals(mob == judge, set == alone);
		}
	}

	/** The figure of a tick on, of the Aggressive style alone for a melee weapon. */
	private double aggressive(FakeGame.Mob mob, boolean melee)
	{
		if (!melee)
		{
			return now(mob);
		}
		g.tick();
		return g.stance("Aggressive").styled(mob);
	}

	/** A third of his health or less, to the end: 135, 108 and 449, 449, 297 and 449 against ranged, 81 against magic (Yama). */
	@Test
	public void yamasLastPhase()
	{
		g.instance = true;
		FakeGame.Mob yama = fight(14176);
		double[][] figures = {{6.8621, 5.9670}, {5.4652, 4.5755}, {4.3216, 3.3999}, {7.7182, 7.3591}, {4.2860, 3.6653}};
		Runnable[] held = {() -> melee("Emberlight"), () -> melee("Scythe of vitur"), () -> ranged("Twisted bow", "Dragon arrow"),
			() -> magic("Tumeken's shadow"), () -> magic("Sanguinesti staff")};
		for (int i = 0; i < held.length; i++)
		{
			held[i].run();
			g.display(yama, 2500, 2500);
			assertEquals("full health, " + i, figures[i][0], aggressive(yama, i < 2), NEAR);
			g.display(yama, 834, 2500);
			assertEquals("above a third, " + i, figures[i][0], aggressive(yama, i < 2), NEAR);
			g.display(yama, 833, 2500);
			assertEquals("a third, " + i, figures[i][1], aggressive(yama, i < 2), NEAR);
			// a Void Flare "heals Yama for a percentage of his health": the phase goes on
			g.display(yama, 900, 2500);
			assertEquals("healed in it, " + i, figures[i][1], aggressive(yama, i < 2), NEAR);
		}
		// it goes on after the judge too, his health not seen since
		g.display(yama, 830, 2500);
		g.tick();
		g.leave(yama);
		g.display(null, 0, 0);
		g.ticks(40);
		yama = g.comesBack(yama);
		g.attack(yama);
		assertEquals(figures[4][1], now(yama), NEAR);
		// and the next one, challenged at once, has his first phase
		g.display(yama, 0, 2500);
		g.tick();
		g.leave(yama);
		g.display(null, 0, 0);
		g.ticks(20);
		yama = g.comesBack(yama);
		g.attack(yama);
		assertEquals(figures[4][0], now(yama), NEAR);
	}

	/** Another scimitar, another Defence and Magic level: below 70% of her health and below 40% (Black Eye Bethel). */
	@Test
	public void bethelsScimitars()
	{
		FakeGame.Mob bethel = fight(15025);
		double[][] figures = {{7.0538, 7.3458, 7.9103}, {5.3700, 4.9902, 4.2742}, {9.4039, 9.4625, 9.5749}};
		Runnable[] held = {() -> melee("Abyssal whip"), () -> ranged("Twisted bow", "Dragon arrow"), () -> magic("Tumeken's shadow")};
		int[][] health = {{180, 126}, {125, 72}, {71, 1}};
		for (int i = 0; i < held.length; i++)
		{
			held[i].run();
			for (int phase = 0; phase < 3; phase++)
			{
				for (int left : health[phase])
				{
					g.display(bethel, left, 180);
					g.tick();
					double figure = i == 0 ? g.stance("Controlled").styled(bethel) : g.figure(bethel);
					assertEquals("style " + i + " at " + left, figures[i][phase], figure, NEAR);
				}
			}
		}
	}

	/** Far from the player's side of the wall, or at it: his south-west tile is two north of there. */
	private FakeGame.Mob maggotKing()
	{
		g.baseX = 2880;
		g.baseY = 8000;
		g.x = 2911;
		g.y = 8036;
		FakeGame.Mob king = g.spawn(15742);
		king.size = 5;
		g.attack(king);
		return king.at(2909, 8039);
	}

	/** At the wall for good, below a fifth of his health: 400 against magic, and fire only 5% more (Maggot King/Strategies). */
	@Test
	public void theMaggotKingAtTheWall()
	{
		FakeGame.Mob king = maggotKing();
		magic("Tumeken's shadow");
		assertEquals(6.8856, now(king), NEAR);
		g.display(king, 300, 1500);
		assertEquals("still far", 6.8856, now(king), NEAR);
		king.at(2909, 8037);
		assertEquals(3.7794, now(king), NEAR);
		magic("Harmonised nightmare staff");
		g.autocast(FIRE_SURGE, false);
		assertEquals(1.0907, now(king), NEAR);
		king.at(2909, 8039);
		assertEquals(6.0733, now(king), NEAR);
		// what is not magic is the same there
		melee("Scythe of vitur");
		assertEquals(5.3727, aggressive(king, true), NEAR);
		king.at(2909, 8037);
		assertEquals(5.3727, aggressive(king, true), NEAR);
	}

	/** At the wall while he still goes back at the next screech: the figure stays as it is. */
	@Test
	public void theMaggotKingOnHisWay()
	{
		FakeGame.Mob king = maggotKing();
		g.display(king, 900, 1500);
		magic("Tumeken's shadow");
		double before = now(king);
		king.at(2909, 8037);
		assertEquals(before, now(king), 1e-9);
	}

	/** In the pathfinder's light no shot misses or deals less than a fifth of the most, and magic deals double (The Leviathan). */
	@Test
	public void theLeviathansEnrage()
	{
		FakeGame.Mob leviathan = fight(12214);
		double[] far = {5.9869, 6.0001, 2.3677};
		// the bow hits up to 56: 0 to 11 are 11
		double[] light = {(12 * 11 + (56 * 57 - 11 * 12) / 2) / 57.0 / 5 / 0.6, 6.0001 * 2, 2.3677 * 2};
		Runnable[] held = {() -> ranged("Twisted bow", "Dragon arrow"), () -> magic("Tumeken's shadow"),
			() -> magic("Sanguinesti staff")};
		for (int i = 0; i < held.length; i++)
		{
			held[i].run();
			assertEquals("before, " + i, far[i], now(leviathan), NEAR);
			FakeGame.Mob pathfinder = g.spawn(12220).at(g.x - 1, g.y - 1);
			pathfinder.size = 3;
			assertEquals("in the light, " + i, light[i], now(leviathan), NEAR);
			g.leave(pathfinder);
			assertEquals("without it, " + i, far[i], now(leviathan), NEAR);
		}
		// the awakened one's
		g.display(leviathan, 2700, 2700);
		double out = now(leviathan);
		g.spawn(12220).at(g.x - 1, g.y - 1).size = 3;
		assertEquals(out * 2, now(leviathan), NEAR);
	}

	/** The last phase is fought in the light, which walks: whether the player stands in it is not told, one figure. */
	@Test
	public void theLightWalks()
	{
		for (int health : new int[]{900, 2700})
		{
			FakeGame.Mob leviathan = fight(12214);
			g.display(leviathan, health / 6, health);
			FakeGame.Mob pathfinder = g.spawn(12220);
			pathfinder.size = 3;
			ranged("Twisted bow", "Dragon arrow");
			pathfinder.at(g.x - 1, g.y - 1);
			double inside = now(leviathan);
			for (int away = 1; away < 12; away++)
			{
				pathfinder.at(g.x - 1 + away, g.y - 1);
				assertEquals(away + " tiles from it", inside, now(leviathan), 1e-9);
			}
			g.leave(pathfinder);
			assertTrue(inside > now(leviathan) * 1.1);
			g.leave(leviathan);
		}
	}

	// the table of monsters

	private FakeGame.Mob mob;

	private double on(int npc)
	{
		mob = fight(npc);
		g.tick();
		double figure = g.varps.getOrDefault(net.runelite.api.gameval.VarPlayerID.COM_MODE, 0) == 0 ? g.styled(mob) : g.figure(mob);
		g.leave(mob);
		return figure;
	}

	private double whip(int npc)
	{
		g.melee("Abyssal whip");
		return on(npc);
	}

	private double bow(int npc)
	{
		g.ranged("Twisted bow", "Dragon arrow");
		return on(npc);
	}

	private double trident(int npc)
	{
		g.magic("Trident of the swamp");
		return on(npc);
	}

	private double cast(int spell, int npc)
	{
		g.magic("Harmonised nightmare staff").autocast(spell, false);
		return on(npc);
	}

	/** The whip, the Twisted bow and the trident on it; NaN where there is no figure. */
	private void is(int npc, double whip, double bow, double trident)
	{
		String name = npc + " with the ";
		assertEquals(name + "whip", whip, whip(npc), whip / 1000);
		assertEquals(name + "bow", bow, bow(npc), bow / 1000);
		assertEquals(name + "trident", trident, trident(npc), trident / 1000);
	}

	/** Theatre of Blood/Strategies: the waves' Nylocas take the style of their colour and nothing else. */
	@Test
	public void theNylocasOfTheWaves()
	{
		int[] melee = {8342, 8345, 8348, 8351, 10774, 10777, 10780, 10783, 10791, 10794, 10797, 10800};
		for (int id : melee)
		{
			assertTrue(id + "", whip(id) > 1);
			assertEquals(id + "", 0, bow(id), 0);
			assertEquals(id + "", 0, trident(id), 0);
			assertEquals(id + "", 0, whip(id + 1), 0);
			assertTrue(id + "", bow(id + 1) > 1);
			assertEquals(id + "", 0, trident(id + 1), 0);
			assertEquals(id + "", 0, whip(id + 2), 0);
			assertEquals(id + "", 0, bow(id + 2), 0);
			assertTrue(id + "", trident(id + 2) > 1);
			assertEquals("a spell is magic", 0, cast(FIRE_SURGE, id), 0);
		}
		is(8345, 10.7452, 0, 0);
		is(8346, 0, 12.9502, 0);
		is(8347, 0, 0, 8.9170);
	}

	/** The versions before the rule read the same table: with these letters in it they would point at another weapon. */
	@Test
	public void theColoursAreNotInTheTable() throws java.io.IOException
	{
		int waves = 0;
		for (String line : StyleData.resource("monsters.tsv").split("\n"))
		{
			String[] c = line.split("\t", -1);
			if (!c[0].startsWith("#") && c.length > 14 && MonsterRules.waveNylocas(Integer.parseInt(c[0])))
			{
				waves++;
				assertEquals(c[0], "", c[14]);
			}
		}
		assertEquals(36, waves);
	}

	/** A piece left behind in a switch is shown at once, with the Nylocas of the other colour still the one attacked. */
	@Test
	public void aPieceLeftBehindInTheNylocasRoom()
	{
		for (int before : new int[]{8345, 8347, 10794})
		{
			FakeGame room = new FakeGame();
			room.tob(5);
			room.melee("Scythe of vitur");
			room.inventory = new int[]{FakeGame.id("Masori body (f)"), FakeGame.id("Twisted bow")};
			room.attack(room.spawn(before));
			room.ticks(12);
			room.ranged("Twisted bow", "Dragon arrow").wear("Torva platebody");
			room.inventory = new int[]{FakeGame.id("Masori body (f)"), FakeGame.id("Scythe of vitur")};
			room.ticks(2);
			assertTrue("" + before, room.plugin.missing().contains(FakeGame.id("Masori body (f)")));
		}
	}

	/** No notice tells the style of a Nylocas's colour: a weapon of another style in the inventory is not pointed at. */
	@Test
	public void noOtherStyleIsPointedAtOnANylocas()
	{
		g.tob(1);
		g.set("weaponNotice", true);
		g.inventory = new int[]{FakeGame.id("Twisted bow"), FakeGame.id("Dragon arrow"), FakeGame.id("Trident of the swamp")};
		for (int id : new int[]{8342, 8343, 8344, 8345, 8346, 8347})
		{
			g.melee("Abyssal whip");
			FakeGame.Mob nylocas = fight(id);
			g.ticks(20);
			assertNull("" + id, g.plugin.weaponAdvice());
			g.leave(nylocas);
			g.ticks(5);
		}
	}

	/** One that flickers from colour to colour has, once it changed, a figure that goes by none; to attack is no change. */
	@Test
	public void theNylocasThatFlicker()
	{
		g.tob(1);
		int[][] waves = {{8344, 8342, 8343, 8350}, {8347, 8345, 8346, 8353}, {10776, 10774, 10775, 10782}, {10793, 10791, 10792, 10799}};
		for (int[] wave : waves)
		{
			g.melee("Abyssal whip");
			FakeGame.Mob it = fight(wave[0]);
			assertEquals(0, now(it), 0);
			g.change(it, wave[3]);
			assertEquals("it attacks", 0, now(it), 0);
			double usual = 0;
			for (int turn = 1; turn < 10; turn++)
			{
				g.change(it, wave[turn % 3]);
				double now = now(it);
				usual = turn == 1 ? now : usual;
				assertTrue(now > 0);
				assertEquals("turn " + turn, usual, now, 1e-9);
			}
			// another one with the same number has not changed yet
			g.change(it, wave[0]);
			g.leave(it);
			g.come(it);
			g.attack(it);
			assertEquals("gone, and back", 0, now(it), 0);
			g.leave(it);
		}
	}

	/** Every attack at the max hit: Kephri's eggs, her swarm and Venenatis's spiderlings; the Volatile Baboon by ranged. */
	@Test
	public void alwaysAtTheMax()
	{
		for (int id : new int[]{11728, 11729, 11723})
		{
			is(id, 53 / FOUR_TICKS, 19 / FIVE_TICKS, 44 / FOUR_TICKS);
		}
		is(12000, 53 / FOUR_TICKS, 23 / FIVE_TICKS, 44 / FOUR_TICKS);
		assertEquals(38 / FIVE_TICKS, bow(11716), 0.001);
		assertTrue("not by melee", whip(11716) < 53 / FOUR_TICKS / 2);
	}

	/** No weapon hurts Zalcano nor her golem: the imbued tephra and the pickaxe do (Zalcano). */
	@Test
	public void zalcano()
	{
		for (int nothing : new int[]{9049, 9050, 9051})
		{
			is(nothing, 0, 0, 0);
			assertEquals(0, cast(FIRE_SURGE, nothing), 0);
		}
	}

	/** The small ones of the Fractured Archive, by the wiki's numbers. */
	@Test
	public void theFracturedArchive()
	{
		is(16666, 9.8177, 7.0354, 7.9755); // a Jelly
		is(16662, 11.7819, 6.5252, 8.8138); // an Inert Guardian, whose flat armour is under 0
		is(16678, 53 / FOUR_TICKS, 79 / FIVE_TICKS, 44 / FOUR_TICKS); // a Void Rift
		// an Animated Sword is in the air, its ranged defence is not published, and wind spells always deal their max
		is(16653, 0, Double.NaN, 6.9128);
		assertEquals(64 / FOUR_TICKS, cast(WIND_SURGE, 16653), 0.001);
		g.melee("Noxious halberd");
		assertTrue("a halberd reaches it", on(16653) > 1);
	}

	/** Ocellus's Void Siphons take the max of ranged, and his Void Augmenters of magic, when it is the highest bonus worn. */
	@Test
	public void theVoidSiphonAndTheVoidAugmenter()
	{
		is(16679, 7.6149, 79 / FIVE_TICKS, 6.4194);
		is(16680, 7.6149, 10.6801, 44 / FOUR_TICKS);
		// the bow in robes, which give more magic than it gives ranged, and the trident in armour for ranged
		g.magic("Twisted bow", "Dragon arrow").stance("Rapid");
		assertEquals(5.6483, on(16679), 0.0056);
		g.ranged("Twisted bow", "Dragon arrow").wear("Trident of the swamp").style(0);
		assertEquals(1.2598, on(16680), 0.0013);
		g.magic("Tumeken's shadow");
		assertEquals(66 / FIVE_TICKS, on(16680), 0.001);
	}

	/** The Maiden's Nylocas Matomenos of Entry Mode has another id for the same monster. */
	@Test
	public void theNylocasMatomenos()
	{
		is(10845, whip(10820), bow(10820), trident(10820));
		assertTrue(whip(10845) > 1);
	}

	/** On Dreadnoth's Jellies a chinchompa is the weapon: no other is pointed at. */
	@Test
	public void noOtherWeaponIsPointedAtOnAJelly()
	{
		g.archive(3);
		g.set("weaponNotice", true);
		g.inventory = new int[]{FakeGame.id("Twisted bow"), FakeGame.id("Dragon arrow")};
		melee("Abyssal whip");
		fight(16666);
		g.ticks(20);
		assertNull(g.plugin.weaponAdvice());
	}

	/** Which weapon to have on the Leviathan does not follow the light: one is named only when it is better out of it too. */
	@Test
	public void theLightNamesNoWeapon()
	{
		g.set("weaponNotice", true);
		FakeGame.Mob leviathan = fight(12214);
		g.spawn(12220).at(g.x - 1, g.y - 1).size = 3;
		magic("Tumeken's shadow");
		double staff = now(leviathan);
		ranged("Twisted bow", "Dragon arrow");
		assertTrue("the staff is the better one there", staff > now(leviathan) * 1.15);
		g.inventory = new int[FakeGame.MAGIC.length + 1];
		for (int i = 0; i < FakeGame.MAGIC.length; i++)
		{
			g.inventory[i] = FakeGame.id(FakeGame.MAGIC[i]);
		}
		g.inventory[FakeGame.MAGIC.length] = FakeGame.id("Tumeken's shadow");
		g.ticks(20);
		assertNull(g.plugin.weaponAdvice());
	}

	/** No row for an Imp of the Dagon'hai: it is not counted yet. */
	@Test
	public void theImpHasNoRow()
	{
		assertNull(FakeGame.DATA.monster(16650));
	}
}
