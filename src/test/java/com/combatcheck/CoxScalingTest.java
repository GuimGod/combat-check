/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.Test;

/**
 * The Chambers of Xeric's scaling, written from the OSRS Wiki's pages ({@link CoxScalingWikiTest}), beside the figures the
 * OSRS Wiki DPS calculator gives for a maxed party of each size (cox.tsv, tools/gen_cox.py): the same levels, but for the
 * ones named here. And what it changes in the advice: the gear the calculator ranks first in a big Challenge Mode raid is
 * not the one it ranks first alone.
 */
public class CoxScalingTest
{
	private static final String[] LEVELS = {"attack", "strength", "defence", "magic", "ranged", "hitpoints"};

	/**
	 * Alone in Challenge Mode the calculator is a point away from the monster's page, which is followed here. A Guardian's
	 * hitpoints, which the damage does not depend on, are its page's too.
	 */
	private static final List<String> OFF = Arrays.asList(
		"Great Olm (Right claw), party of 1, Challenge Mode: magic",
		"Scavenger beast, party of 1, Challenge Mode: attack",
		"Scavenger beast, party of 1, Challenge Mode: strength",
		"Vespine soldier, party of 1, Challenge Mode: attack",
		"Vespine soldier, party of 1, Challenge Mode: defence",
		"Vespine soldier, party of 1, Challenge Mode: magic",
		"Vespine soldier, party of 1, Challenge Mode: strength");

	@Test
	public void theLevelsOfTheCalculator() throws IOException
	{
		StyleData data = new StyleData();
		TreeSet<String> off = new TreeSet<>();
		int rows = 0;
		for (String line : StyleData.resource("cox.tsv").split("\r?\n"))
		{
			String[] c = line.split("\t", -1);
			// the highest combat level and Hitpoints of the party: the pages have the stats for a maxed one
			if (line.startsWith("#") || !"126".equals(c[5]) || !"99".equals(c[6]))
			{
				continue;
			}
			StyleData.Monster m = data.monster(Integer.parseInt(c[0]));
			assertNotNull("the table has " + c[0], m);
			CoxScaling.Raid raid = new CoxScaling.Raid(Integer.parseInt(c[3]), "1".equals(c[4]));
			if (!CoxScaling.known(m, raid, false))
			{
				continue;
			}
			rows++;
			Levels l = CoxScaling.levels(m, raid);
			int[] got = {l.attack, l.strength, l.defence, l.magic, l.ranged, l.hitpoints};
			for (int i = 0; i < got.length; i++)
			{
				boolean known = i != 3 || CoxScaling.known(m, raid, true);
				int calculator = Integer.parseInt(c[8 + i]);
				if (known && got[i] != calculator && !(i == 5 && m.name.startsWith("Guardian")))
				{
					assertEquals(m.name + ", " + raid + ": " + LEVELS[i], calculator, got[i], 1);
					off.add(m.name + ", " + raid + ": " + LEVELS[i]);
				}
			}
		}
		assertEquals(OFF, new ArrayList<>(off));
		assertTrue("the file has its cases: " + rows, rows > 1100);
	}

	/** Whether the damage worked out for this monster in this raid can be the calculator's. */
	static boolean asTheCalculator(StyleData.Monster m, CoxScaling.Raid raid)
	{
		return raid == null || CoxScaling.known(m, raid, true) && OFF.stream().noneMatch(o -> o.startsWith(m.name + ", " + raid + ":"));
	}

	@Test
	public void namedCases() throws IOException
	{
		StyleData data = new StyleData();
		// Tekton with a party: his levels are known in a normal raid only
		StyleData.Monster tekton = data.monster(7540);
		assertTrue(CoxScaling.known(tekton, new CoxScaling.Raid(24, false), true));
		assertTrue(CoxScaling.known(tekton, new CoxScaling.Raid(1, true), true));
		assertFalse(CoxScaling.known(tekton, new CoxScaling.Raid(3, true), false));
		// Vespula with a party: her Magic level is the only one not known
		StyleData.Monster vespula = data.monster(7530);
		assertTrue(CoxScaling.known(vespula, new CoxScaling.Raid(12, true), false));
		assertFalse(CoxScaling.known(vespula, new CoxScaling.Raid(12, true), true));
		// nor is the Deathly ranger's, of 155: it stays, and the most it may be grows as the Deathly mage's, 18% with five
		StyleData.Monster ranger = data.monster(7559);
		StyleData.Monster mage = data.monster(7560);
		for (boolean challenge : new boolean[]{false, true})
		{
			CoxScaling.Raid five = new CoxScaling.Raid(5, challenge);
			assertEquals(challenge ? 232 : 155, CoxScaling.levels(ranger, five).magic);
			assertEquals(challenge ? 273 : 182, CoxScaling.mostMagic(ranger, five));
			assertEquals(CoxScaling.levels(mage, five).magic, CoxScaling.mostMagic(mage, five));
		}
		// the Glowing crystal: no Challenge Mode growth of its Defence or hitpoints
		Levels crystal = CoxScaling.levels(data.monster(7568), new CoxScaling.Raid(24, true));
		Levels crystalNormal = CoxScaling.levels(data.monster(7568), new CoxScaling.Raid(24, false));
		assertEquals(crystalNormal.defence, crystal.defence);
		assertEquals(crystalNormal.hitpoints, crystal.hitpoints);
		// outside a raid, and alone in a normal raid, the table's levels stay as they are
		StyleData.Monster mystic = data.monster(7604);
		Levels alone = CoxScaling.levels(mystic, new CoxScaling.Raid(1, false));
		assertEquals(mystic.level, alone.defence);
		assertEquals(mystic.magicLevel, alone.magic);
		assertEquals(mystic.hitpoints, alone.hitpoints);
		assertEquals(mystic.level, CoxScaling.levels(mystic, null).defence);
		// a monster that is not of the raid is never scaled
		StyleData.Monster graardor = data.monster(2215);
		assertEquals(graardor.level, CoxScaling.levels(graardor, new CoxScaling.Raid(24, true)).defence);
	}

	/**
	 * Skeletal Mystics, with the Salve amulet(ei) on both sides: alone in Challenge Mode Tumeken's shadow deals more
	 * than the Twisted bow; in a Challenge Mode raid of 24 the Mystics' Magic level has grown with the party and the
	 * Twisted bow comes first. Without the amulet the bow is first from about 32. Both by the calculator and by the
	 * plugin's figures (the cases of tools/gen_sets.py).
	 */
	@Test
	public void twistedBowOvertakesTheShadowOnMysticsInABigChallengeMode() throws IOException
	{
		Map<String, SetCalcTest.Case> cases = new HashMap<>();
		for (SetCalcTest.Case k : SetCalcTest.cases())
		{
			if (k.npc == 7604)
			{
				cases.put(k.set, k);
			}
		}
		first(cases, "cox1cm-shadow-salve", "cox1cm-tbow-salve");
		first(cases, "cox24cm-tbow-salve", "cox24cm-shadow-salve");
		first(cases, "cox32cm-tbow", "cox32cm-shadow");
		first(cases, "cox1cm-shadow", "cox1cm-tbow");
	}

	private static void first(Map<String, SetCalcTest.Case> cases, String better, String worse)
	{
		SetCalcTest.Case a = cases.get(better);
		SetCalcTest.Case b = cases.get(worse);
		assertNotNull(better, a);
		assertNotNull(worse, b);
		assertTrue("calculator: " + better + " over " + worse, a.expected > b.expected);
		assertTrue("plugin: " + better + " over " + worse + " (" + a.got + ", " + b.got + ")", a.got > b.got);
	}

	/** The raid read from the game is kept while it does not change. */
	@Test
	public void sameRaidIsEqual()
	{
		assertEquals(new CoxScaling.Raid(5, true), new CoxScaling.Raid(5, true));
		assertFalse(new CoxScaling.Raid(5, true).equals(new CoxScaling.Raid(5, false)));
		assertFalse(new CoxScaling.Raid(5, true).equals(new CoxScaling.Raid(4, true)));
	}
}
