/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MonsterRulesTest
{
	/**
	 * "Vespine soldier" (15315334): on the ground they are "immune to ranged", and melee kills them.
	 * "Chambers of Xeric/Strategies" (15440051): on the ground Vespula "can be attacked with melee". No other monster changes.
	 */
	@Test
	public void immunityOnTheGround()
	{
		assertEquals("Vespula in the air", "f", MonsterRules.immunity(7530, "f"));
		assertEquals("Vespula enraged", "f", MonsterRules.immunity(7531, "f"));
		assertEquals("Vespula on the ground", "", MonsterRules.immunity(7532, "f"));
		assertEquals("a soldier in the air", "f", MonsterRules.immunity(7538, "f"));
		assertEquals("a soldier on the ground", "r", MonsterRules.immunity(7539, "f"));
		assertEquals("Kree'arra", "f", MonsterRules.immunity(3162, "f"));
		assertEquals("", MonsterRules.immunity(7532, ""));
	}

	private static final double DELTA = 1e-9;

	/** What is left of a hit with a fraction given as {numerator, denominator}, and no least hit. */
	private static long left(long hit, int[] fraction)
	{
		return MonsterRules.share(hit, fraction[0], fraction[1], false);
	}

	/** OSRS Wiki, Zogre and Skogre: a quarter, with no least hit. */
	@Test
	public void shareIsRoundedDown()
	{
		assertEquals(0, MonsterRules.share(0, 1, 4, false));
		assertEquals(0, MonsterRules.share(1, 1, 4, false));
		assertEquals(0, MonsterRules.share(3, 1, 4, false));
		assertEquals(1, MonsterRules.share(4, 1, 4, false));
		assertEquals(1, MonsterRules.share(5, 1, 4, false));
		assertEquals(1, MonsterRules.share(7, 1, 4, false));
		assertEquals(2, MonsterRules.share(8, 1, 4, false));
		// 49 / 4 = 12.25
		assertEquals(12, MonsterRules.share(49, 1, 4, false));
	}

	/** OSRS Wiki, Kraken: a seventh, never under 1 for a hit of 1 or more, while a 0 stays 0. */
	@Test
	public void shareKeepsOne()
	{
		assertEquals(0, MonsterRules.share(0, 1, 7, true));
		assertEquals(1, MonsterRules.share(1, 1, 7, true));
		assertEquals(1, MonsterRules.share(6, 1, 7, true));
		assertEquals(1, MonsterRules.share(7, 1, 7, true));
		assertEquals(1, MonsterRules.share(8, 1, 7, true));
		assertEquals(1, MonsterRules.share(13, 1, 7, true));
		assertEquals(2, MonsterRules.share(14, 1, 7, true));
		assertEquals(2, MonsterRules.share(15, 1, 7, true));
		// 50 / 7 = 7.14
		assertEquals(7, MonsterRules.share(50, 1, 7, true));
	}

	/** OSRS Wiki, Tekton: magic in the same way, by 5. */
	@Test
	public void shareKeepsOneOfAFifth()
	{
		assertEquals(0, MonsterRules.share(0, 1, 5, true));
		assertEquals(1, MonsterRules.share(4, 1, 5, true));
		assertEquals(1, MonsterRules.share(5, 1, 5, true));
		assertEquals(1, MonsterRules.share(9, 1, 5, true));
		assertEquals(2, MonsterRules.share(10, 1, 5, true));
		// 59 / 5 = 11.8
		assertEquals(11, MonsterRules.share(59, 1, 5, true));
	}

	/** Rounded once, at the end: 9 x 4 / 5 = 7.2, where a fifth of 9 rounded first would come to 4. */
	@Test
	public void shareOfSeveralPartsIsRoundedOnce()
	{
		assertEquals(7, MonsterRules.share(9, 4, 5, false));
		assertEquals(14, MonsterRules.share(10, 210, 150, false));
		assertEquals(2400000000L, MonsterRules.share(3000000000L, 4, 5, false));
	}

	/** OSRS Wiki, Maximum damage cap: {over, least, most}. */
	@Test
	public void rollsAgainByName()
	{
		assertArrayEquals(new int[]{50, 45, 50}, MonsterRules.rollsAgain("Zulrah"));
		assertArrayEquals(new int[]{50, 45, 50}, MonsterRules.rollsAgain("ZULRAH"));
		assertArrayEquals(new int[]{24, 22, 24}, MonsterRules.rollsAgain("Fragment of Seren"));
		assertArrayEquals(new int[]{24, 22, 24}, MonsterRules.rollsAgain("fragment of seren"));

		assertNull(MonsterRules.rollsAgain("Verzik Vitur"));
		assertNull(MonsterRules.rollsAgain("Fragment"));
		assertNull(MonsterRules.rollsAgain(""));
		assertNull(MonsterRules.rollsAgain(null));
	}

	@Test
	public void verzikFirstPhaseByCombatClass()
	{
		assertArrayEquals(new int[]{10, 0, 10}, MonsterRules.verzikFirstPhase("melee"));
		assertArrayEquals(new int[]{3, 0, 3}, MonsterRules.verzikFirstPhase("ranged"));
		assertArrayEquals(new int[]{3, 0, 3}, MonsterRules.verzikFirstPhase("magic"));
		assertArrayEquals(new int[]{10, 0, 10}, MonsterRules.verzikFirstPhase("Melee"));
		assertArrayEquals(new int[]{3, 0, 3}, MonsterRules.verzikFirstPhase("RANGED"));
		assertArrayEquals(new int[]{3, 0, 3}, MonsterRules.verzikFirstPhase("Magic"));

		assertNull(MonsterRules.verzikFirstPhase("stab"));
		assertNull(MonsterRules.verzikFirstPhase(null));
	}

	/** OSRS Wiki, Maximum damage cap: 4, or 9 when crush is the highest attack bonus. */
	@Test
	public void hueycoatlTailCap()
	{
		assertEquals(4, MonsterRules.hueycoatlTail(false));
		assertEquals(9, MonsterRules.hueycoatlTail(true));
	}

	/** OSRS Wiki, The Hueycoatl/Strategies: rounded up to 1 when crush is the highest attack bonus. */
	@Test
	public void hueycoatlTailMissedHit()
	{
		assertEquals(0, MonsterRules.hueycoatlTailMissed(false));
		assertEquals(1, MonsterRules.hueycoatlTailMissed(true));
	}

	@Test
	public void zulrahRollsAgainOver50()
	{
		int[] rule = MonsterRules.rollsAgain("Zulrah");
		assertEquals(0, MonsterRules.afterRollingAgain(0, rule), DELTA);
		assertEquals(49, MonsterRules.afterRollingAgain(49, rule), DELTA);
		assertEquals(50, MonsterRules.afterRollingAgain(50, rule), DELTA);
		// 285 / 6 = 47.5
		double mean = (45 + 46 + 47 + 48 + 49 + 50) / 6.0;
		assertEquals(47.5, mean, DELTA);
		assertEquals(mean, MonsterRules.afterRollingAgain(51, rule), DELTA);
		assertEquals(mean, MonsterRules.afterRollingAgain(120, rule), DELTA);
	}

	@Test
	public void fragmentOfSerenRollsAgainOver24()
	{
		int[] rule = MonsterRules.rollsAgain("Fragment of Seren");
		assertEquals(23, MonsterRules.afterRollingAgain(23, rule), DELTA);
		assertEquals(24, MonsterRules.afterRollingAgain(24, rule), DELTA);
		// 69 / 3 = 23
		double mean = (22 + 23 + 24) / 3.0;
		assertEquals(23, mean, DELTA);
		assertEquals(mean, MonsterRules.afterRollingAgain(25, rule), DELTA);
	}

	@Test
	public void verzikRollsMeleeAgainOver10()
	{
		int[] rule = MonsterRules.verzikFirstPhase("melee");
		assertEquals(9, MonsterRules.afterRollingAgain(9, rule), DELTA);
		assertEquals(10, MonsterRules.afterRollingAgain(10, rule), DELTA);
		// eleven numbers, the 0 among them: 55 / 11 = 5
		double mean = (0 + 1 + 2 + 3 + 4 + 5 + 6 + 7 + 8 + 9 + 10) / 11.0;
		assertEquals(5, mean, DELTA);
		assertEquals(mean, MonsterRules.afterRollingAgain(11, rule), DELTA);
	}

	@Test
	public void verzikRollsRangedAndMagicAgainOver3()
	{
		// four numbers, the 0 among them: 6 / 4 = 1.5
		double mean = (0 + 1 + 2 + 3) / 4.0;
		assertEquals(1.5, mean, DELTA);
		for (String combatClass : new String[]{"ranged", "magic"})
		{
			int[] rule = MonsterRules.verzikFirstPhase(combatClass);
			assertEquals(2, MonsterRules.afterRollingAgain(2, rule), DELTA);
			assertEquals(3, MonsterRules.afterRollingAgain(3, rule), DELTA);
			assertEquals(mean, MonsterRules.afterRollingAgain(4, rule), DELTA);
		}
	}

	@Test
	public void noRuleLeavesTheHit()
	{
		assertEquals(0, MonsterRules.afterRollingAgain(0, null), DELTA);
		assertEquals(51, MonsterRules.afterRollingAgain(51, null), DELTA);
	}

	@Test
	public void fireShieldByName()
	{
		assertTrue(MonsterRules.fireShield("Tormented Demon"));
		assertTrue(MonsterRules.fireShield("tormented demon"));
		assertFalse(MonsterRules.fireShield("Demon"));
		assertFalse(MonsterRules.fireShield(null));
	}

	/** OSRS Wiki, Tormented Demon: 20% off leaves 4 of every 5. */
	@Test
	public void fireShieldShareIsFourFifths()
	{
		assertArrayEquals(new int[]{4, 5}, MonsterRules.fireShieldShare());
	}

	/** 80% of the hit, rounded down. */
	@Test
	public void fireShieldTakesAFifthOff()
	{
		int[] share = MonsterRules.fireShieldShare();
		assertEquals(0, left(0, share));
		// 0.8, and no least hit
		assertEquals(0, left(1, share));
		// 3.2
		assertEquals(3, left(4, share));
		assertEquals(4, left(5, share));
		// 4.8
		assertEquals(4, left(6, share));
		// 29.6
		assertEquals(29, left(37, share));
		assertEquals(40, left(50, share));
	}

	@Test
	public void araxytesByName()
	{
		assertTrue(MonsterRules.araxyte("Acidic Araxyte"));
		assertTrue(MonsterRules.araxyte("Mirrorback Araxyte"));
		assertTrue(MonsterRules.araxyte("Ruptura Araxyte"));
		assertTrue(MonsterRules.araxyte("acidic araxyte"));
		assertTrue(MonsterRules.araxyte("MIRRORBACK ARAXYTE"));
		assertTrue(MonsterRules.araxyte("Ruptura araxyte"));

		assertFalse(MonsterRules.araxyte("Araxyte"));
		assertFalse(MonsterRules.araxyte("Araxxor"));
		assertFalse(MonsterRules.araxyte(null));
	}

	/** OSRS Wiki, Acidic Araxyte: whatever the style and the highest bonus. */
	@Test
	public void noxiousHalberdAlwaysDealsItsMaxHit()
	{
		assertTrue(MonsterRules.araxyteTakesMaxHit("Noxious halberd", "slash", false, "slash"));
		assertTrue(MonsterRules.araxyteTakesMaxHit("Noxious halberd", "stab", false, "crush"));
		assertTrue(MonsterRules.araxyteTakesMaxHit("Noxious halberd", "crush", false, "magic"));
		assertTrue(MonsterRules.araxyteTakesMaxHit("Noxious halberd", "slash", false, null));
		assertTrue(MonsterRules.araxyteTakesMaxHit("NOXIOUS HALBERD", "slash", false, "stab"));

		assertFalse(MonsterRules.araxyteTakesMaxHit("Halberd", "slash", false, "slash"));
	}

	@Test
	public void crushDealsItsMaxHitWhenItIsTheHighestBonus()
	{
		assertTrue(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, "crush"));
		assertTrue(MonsterRules.araxyteTakesMaxHit("Mace", "Crush", false, "CRUSH"));
		assertTrue(MonsterRules.araxyteTakesMaxHit(null, "crush", false, "crush"));

		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, "stab"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, "slash"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, "ranged"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, "magic"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "crush", false, null));
		// another style, though crush is the highest
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "stab", false, "crush"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Mace", "slash", false, "crush"));
	}

	@Test
	public void heavyRangedDealsItsMaxHitWhenRangedIsTheHighestBonus()
	{
		assertTrue(MonsterRules.araxyteTakesMaxHit("Crossbow", "ranged", true, "ranged"));
		assertTrue(MonsterRules.araxyteTakesMaxHit("Ballista", "Ranged", true, "RANGED"));
		assertTrue(MonsterRules.araxyteTakesMaxHit(null, "ranged", true, "ranged"));

		assertFalse(MonsterRules.araxyteTakesMaxHit("Crossbow", "ranged", true, "crush"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Crossbow", "ranged", true, "magic"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Crossbow", "ranged", true, null));
		// a ranged weapon that is neither a crossbow nor a ballista
		assertFalse(MonsterRules.araxyteTakesMaxHit("Bow", "ranged", false, "ranged"));
	}

	/** Stab and slash have no such rule, whatever the highest bonus, and neither has an attack that is not known. */
	@Test
	public void otherAttacksOnAnAraxyteRollAsUsual()
	{
		assertFalse(MonsterRules.araxyteTakesMaxHit("Dagger", "stab", false, "stab"));
		assertFalse(MonsterRules.araxyteTakesMaxHit("Scimitar", "slash", false, "slash"));
		assertFalse(MonsterRules.araxyteTakesMaxHit(null, null, false, null));
		assertFalse(MonsterRules.araxyteTakesMaxHit(null, null, false, "crush"));
		assertFalse(MonsterRules.araxyteTakesMaxHit(null, null, true, "ranged"));
	}

	@Test
	public void respiratorySystemsByName()
	{
		assertTrue(MonsterRules.halfAtLeast("Respiratory system"));
		assertTrue(MonsterRules.halfAtLeast("RESPIRATORY SYSTEM"));
		assertFalse(MonsterRules.halfAtLeast("Abyssal Sire"));
		assertFalse(MonsterRules.halfAtLeast(null));

		assertTrue(MonsterRules.diesToDemonbane("Respiratory system"));
		assertTrue(MonsterRules.diesToDemonbane("Respiratory System"));
		assertFalse(MonsterRules.diesToDemonbane("Abyssal Sire"));
		assertFalse(MonsterRules.diesToDemonbane("Tormented Demon"));
		assertFalse(MonsterRules.diesToDemonbane(null));
	}

	@Test
	public void halfOfTheMaxHitIsRoundedDown()
	{
		assertEquals(0, MonsterRules.halfOf(0));
		assertEquals(0, MonsterRules.halfOf(1));
		assertEquals(1, MonsterRules.halfOf(2));
		assertEquals(1, MonsterRules.halfOf(3));
		assertEquals(24, MonsterRules.halfOf(49));
		assertEquals(25, MonsterRules.halfOf(50));
		assertEquals(25, MonsterRules.halfOf(51));
	}

	@Test
	public void corporealBeastByName()
	{
		assertTrue(MonsterRules.corporealBeast("Corporeal Beast"));
		assertTrue(MonsterRules.corporealBeast("corporeal beast"));
		assertFalse(MonsterRules.corporealBeast("Beast"));
		assertFalse(MonsterRules.corporealBeast(null));
	}

	/** OSRS Wiki, Corporeal Beast: the two exceptions to the half. */
	@Test
	public void corporealBeastTakesAllOfMagicAndOfCorpbaneStabs()
	{
		assertFalse(MonsterRules.corporealBeastHalves("magic", false));
		assertFalse(MonsterRules.corporealBeastHalves("magic", true));
		assertFalse(MonsterRules.corporealBeastHalves("MAGIC", false));
		assertFalse(MonsterRules.corporealBeastHalves("stab", true));
		assertFalse(MonsterRules.corporealBeastHalves("Stab", true));
	}

	@Test
	public void corporealBeastHalvesEverythingElse()
	{
		assertTrue(MonsterRules.corporealBeastHalves("stab", false));
		assertTrue(MonsterRules.corporealBeastHalves("slash", false));
		assertTrue(MonsterRules.corporealBeastHalves("crush", false));
		assertTrue(MonsterRules.corporealBeastHalves("ranged", false));
		// a corpbane weapon on another style
		assertTrue(MonsterRules.corporealBeastHalves("slash", true));
		assertTrue(MonsterRules.corporealBeastHalves("crush", true));
		assertTrue(MonsterRules.corporealBeastHalves("ranged", true));
		// a style that is not known is none of the exceptions
		assertTrue(MonsterRules.corporealBeastHalves(null, false));
		assertTrue(MonsterRules.corporealBeastHalves(null, true));
	}

	/** OSRS Wiki, Nylocas Matomenos (the Maiden's three), then Fremennik warband archer, seer and berserker. */
	@Test
	public void freezesGuaranteedFrom140()
	{
		for (int npcId : new int[]{8366, 10820, 10828, 12814, 12815, 12816})
		{
			assertEquals("npc " + npcId, 140, MonsterRules.guaranteedFreezeBonus(npcId));
			assertFalse("npc " + npcId, MonsterRules.waterHolds(npcId));
		}
	}

	/** OSRS Wiki, Corpse (Xarth). */
	@Test
	public void theCorpseIsHeldFrom75AndByWaterToo()
	{
		assertEquals(75, MonsterRules.guaranteedFreezeBonus(16687));
		assertTrue(MonsterRules.waterHolds(16687));
	}

	@Test
	public void otherNpcsHaveNoGuaranteedFreeze()
	{
		// the Nylocas Matomenos of Verzik's fight, the ids next to those that have the rule, and no npc
		int[] others = {
			8385, 10845, 10862,
			8365, 8367, 10819, 10821, 10827, 10829, 12813, 12817, 16686, 16688,
			0, -1
		};
		for (int npcId : others)
		{
			assertEquals("npc " + npcId, 0, MonsterRules.guaranteedFreezeBonus(npcId));
			assertFalse("npc " + npcId, MonsterRules.waterHolds(npcId));
		}
	}

	/** OSRS Wiki, Ice elemental (Royal Titans): in percent, at least 30 and at most 100. */
	@Test
	public void titanElementalChanceIsTheBonusPlus30()
	{
		assertEquals(0.3, MonsterRules.titanElementalChance(-60, false, false), DELTA);
		assertEquals(0.3, MonsterRules.titanElementalChance(-1, false, false), DELTA);
		assertEquals(0.3, MonsterRules.titanElementalChance(0, false, false), DELTA);
		assertEquals(0.31, MonsterRules.titanElementalChance(1, false, false), DELTA);
		assertEquals(0.69, MonsterRules.titanElementalChance(39, false, false), DELTA);
		assertEquals(0.99, MonsterRules.titanElementalChance(69, false, false), DELTA);
		assertEquals(1, MonsterRules.titanElementalChance(70, false, false), DELTA);
		assertEquals(1, MonsterRules.titanElementalChance(71, false, false), DELTA);
		assertEquals(1, MonsterRules.titanElementalChance(150, false, false), DELTA);
	}

	@Test
	public void titanElementalChanceWithTheVoidMageSet()
	{
		// 30 x 1.45 = 43.5
		assertEquals(0.435, MonsterRules.titanElementalChance(-60, true, false), DELTA);
		assertEquals(0.435, MonsterRules.titanElementalChance(-1, true, false), DELTA);
		assertEquals(0.435, MonsterRules.titanElementalChance(0, true, false), DELTA);
		// 31 x 1.45 = 44.95
		assertEquals(0.4495, MonsterRules.titanElementalChance(1, true, false), DELTA);
		// 68 x 1.45 = 98.6
		assertEquals(0.986, MonsterRules.titanElementalChance(38, true, false), DELTA);
		// 69 x 1.45 = 100.05
		assertEquals(1, MonsterRules.titanElementalChance(39, true, false), DELTA);
		assertEquals(1, MonsterRules.titanElementalChance(40, true, false), DELTA);
	}

	/** OSRS Wiki, Ice elemental (Royal Titans) and Fire elemental (Royal Titans): whatever the bonus is. */
	@Test
	public void windStrikeAlwaysLandsOnATitanElemental()
	{
		for (int bonus : new int[]{-60, -1, 0, 1, 38, 39, 69, 70, 150})
		{
			assertEquals("bonus " + bonus, 1, MonsterRules.titanElementalChance(bonus, false, true), DELTA);
			assertEquals("bonus " + bonus, 1, MonsterRules.titanElementalChance(bonus, true, true), DELTA);
		}
	}

	/** OSRS Wiki, Magic: these three and no other. */
	@Test
	public void magicDefenceFromTheDefenceLevelByName()
	{
		assertTrue(MonsterRules.magicDefenceFromDefence("Verzik Vitur"));
		assertTrue(MonsterRules.magicDefenceFromDefence("Ice demon"));
		assertTrue(MonsterRules.magicDefenceFromDefence("Xarth"));
		assertTrue(MonsterRules.magicDefenceFromDefence("VERZIK VITUR"));
		assertTrue(MonsterRules.magicDefenceFromDefence("Ice Demon"));
		assertTrue(MonsterRules.magicDefenceFromDefence("xarth"));

		// other monsters of the same fights or with a part of the name
		assertFalse(MonsterRules.magicDefenceFromDefence("Corpse (Xarth)"));
		assertFalse(MonsterRules.magicDefenceFromDefence("Nylocas Matomenos"));
		assertFalse(MonsterRules.magicDefenceFromDefence("Tormented Demon"));
		assertFalse(MonsterRules.magicDefenceFromDefence("Demon"));
		assertFalse(MonsterRules.magicDefenceFromDefence("Verzik"));
		assertFalse(MonsterRules.magicDefenceFromDefence(""));
		assertFalse(MonsterRules.magicDefenceFromDefence(null));
	}

	/** OSRS Wiki, Corpse (Xarth): 16688 is the doused one. */
	@Test
	public void crushAndLightRangedDealTheirMaxHitToADousedCorpse()
	{
		assertTrue(MonsterRules.dousedTakesMaxHit(16688, "crush", false));
		assertTrue(MonsterRules.dousedTakesMaxHit(16688, "ranged", true));
		assertTrue(MonsterRules.dousedTakesMaxHit(16688, "CRUSH", false));
		assertTrue(MonsterRules.dousedTakesMaxHit(16688, "Ranged", true));
	}

	@Test
	public void otherAttacksHitADousedCorpseAsUsual()
	{
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "stab", false));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "slash", false));
		// standard or heavy ranged
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "ranged", false));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "magic", false));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, null, false));
		// a light ranged weapon in hand counts only for a ranged attack
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "stab", true));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "slash", true));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, "magic", true));
		assertFalse(MonsterRules.dousedTakesMaxHit(16688, null, true));
	}

	@Test
	public void onlyADousedCorpseTakesMaxHits()
	{
		// the one not doused yet, the ids next to the two, other npcs with a rule and no npc
		for (int npcId : new int[]{16687, 16686, 16689, 8366, 12814, 0, -1})
		{
			assertFalse("npc " + npcId, MonsterRules.dousedTakesMaxHit(npcId, "crush", false));
			assertFalse("npc " + npcId, MonsterRules.dousedTakesMaxHit(npcId, "ranged", true));
		}
	}

	/** OSRS Wiki, Phosani's Nightmare: crush always deals its max hit to the husks and the weakened parasites. */
	@Test
	public void crushDealsItsMaxHitToPhosanisHusksAndWeakenedParasites()
	{
		for (int npcId : new int[]{9466, 9467, 9469})
		{
			assertTrue("npc " + npcId, MonsterRules.takesMaxHit(npcId, "crush", false));
			for (String type : new String[]{"stab", "slash", "ranged", "magic", null})
			{
				assertFalse("npc " + npcId + ", " + type, MonsterRules.takesMaxHit(npcId, type, true));
			}
		}
		// the parasite not weakened, and those of the Nightmare of a group, whose pages say nothing of it
		for (int npcId : new int[]{9468, 9452, 9453, 9454, 9455, 9465, 9470, 0, -1})
		{
			assertFalse("npc " + npcId, MonsterRules.takesMaxHit(npcId, "crush", false));
		}
	}

	/** OSRS Wiki, Baboon: every attack lands its max hit on Ba-Ba's baboons; not on those of the Path of Apmeken. */
	@Test
	public void everyAttackDealsItsMaxHitToBaBasBaboons()
	{
		for (String type : new String[]{"stab", "slash", "crush", "ranged", "magic"})
		{
			assertTrue(type, MonsterRules.takesMaxHit(11781, type, false));
			assertFalse(type, MonsterRules.takesMaxHit(11780, type, false));
			assertFalse(type, MonsterRules.takesMaxHit(11716, type, false));
		}
	}

	/** The doused corpse is one of them. */
	@Test
	public void aDousedCorpseIsOneThatTakesMaxHits()
	{
		assertTrue(MonsterRules.takesMaxHit(16688, "crush", false));
		assertTrue(MonsterRules.takesMaxHit(16688, "ranged", true));
		assertFalse(MonsterRules.takesMaxHit(16688, "ranged", false));
		assertFalse(MonsterRules.takesMaxHit(16688, "slash", false));
	}

	/** OSRS Wiki, Corpse (Xarth): 40% of the max hit, rounded down, for water before it is doused and for fire after. */
	@Test
	public void theSpellThatChangesACorpseHasALeastHit()
	{
		assertLeastHitOnACorpse(0, 0);
		// 0.4, 0.8 and 1.2
		assertLeastHitOnACorpse(0, 1);
		assertLeastHitOnACorpse(0, 2);
		assertLeastHitOnACorpse(1, 3);
		// 1.6, 2 and 2.4
		assertLeastHitOnACorpse(1, 4);
		assertLeastHitOnACorpse(2, 5);
		assertLeastHitOnACorpse(2, 6);
		// 19.6, 20 and 20.4
		assertLeastHitOnACorpse(19, 49);
		assertLeastHitOnACorpse(20, 50);
		assertLeastHitOnACorpse(20, 51);
		// 20.8 and 21.2
		assertLeastHitOnACorpse(20, 52);
		assertLeastHitOnACorpse(21, 53);
	}

	private static void assertLeastHitOnACorpse(long expected, long maxHit)
	{
		assertEquals("water, max hit " + maxHit, expected, MonsterRules.leastSpellHit(16687, "water", maxHit));
		assertEquals("fire, max hit " + maxHit, expected, MonsterRules.leastSpellHit(16688, "fire", maxHit));
	}

	@Test
	public void leastSpellHitInOtherCapitals()
	{
		assertEquals(20, MonsterRules.leastSpellHit(16687, "Water", 50));
		assertEquals(20, MonsterRules.leastSpellHit(16688, "FIRE", 50));
	}

	/** No page tells of one for water on a doused corpse or for fire on one that is not; the rule has no other element. */
	@Test
	public void otherSpellsOnACorpseHaveNoLeastHit()
	{
		assertEquals(0, MonsterRules.leastSpellHit(16687, "fire", 50));
		assertEquals(0, MonsterRules.leastSpellHit(16688, "water", 50));
		for (int npcId : new int[]{16687, 16688})
		{
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, "air", 50));
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, "earth", 50));
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, "", 50));
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, null, 50));
		}
	}

	@Test
	public void otherNpcsHaveNoLeastSpellHit()
	{
		for (int npcId : new int[]{16686, 16689, 8366, 12814, 0, -1})
		{
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, "water", 50));
			assertEquals("npc " + npcId, 0, MonsterRules.leastSpellHit(npcId, "fire", 50));
		}
	}

	/** OSRS Wiki, Guardian (Chambers of Xeric): the hit x (50 + Mining level + the pickaxe's level) / 150. */
	@Test
	public void guardianTakesMoreFromABetterMiner()
	{
		// (50 + 99 + 61) / 150 = 1.4
		int[] best = MonsterRules.guardianShare(99, 61);
		assertEquals(0, left(0, best));
		assertEquals(1, left(1, best));
		assertEquals(2, left(2, best));
		assertEquals(5, left(4, best));
		assertEquals(7, left(5, best));
		assertEquals(42, left(30, best));
		// (50 + 99 + 1) / 150 = 1
		assertEquals(7, left(7, MonsterRules.guardianShare(99, 1)));
		// (50 + 1 + 1) / 150: 0.69 of 2 and 1.04 of 3
		int[] worst = MonsterRules.guardianShare(1, 1);
		assertEquals(0, left(2, worst));
		assertEquals(1, left(3, worst));
	}

	/** Over 150: 50 + Mining level + the pickaxe's level, the last one 61 at most. */
	@Test
	public void guardianCountsThePickaxeUpTo61()
	{
		assertArrayEquals(new int[]{209, 150}, MonsterRules.guardianShare(99, 60));
		assertArrayEquals(new int[]{210, 150}, MonsterRules.guardianShare(99, 61));
		assertArrayEquals(new int[]{210, 150}, MonsterRules.guardianShare(99, 62));
		assertArrayEquals(new int[]{210, 150}, MonsterRules.guardianShare(99, 71));
		assertArrayEquals(new int[]{52, 150}, MonsterRules.guardianShare(1, 1));
	}

	@Test
	public void guardianTakesNothingWithoutAPickaxe()
	{
		assertEquals(0, MonsterRules.guardianShare(99, 0)[0]);
		assertEquals(0, MonsterRules.guardianShare(99, -1)[0]);
		assertEquals(0, left(150, MonsterRules.guardianShare(99, 0)));
		assertEquals(0, left(150, MonsterRules.guardianShare(99, -1)));
	}
}
