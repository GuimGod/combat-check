/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Objects;
import java.util.Set;

/**
 * The stats of the monsters of the Chambers of Xeric in a raid. Written from the OSRS Wiki: the pages "Chambers of Xeric",
 * "Chambers of Xeric/Challenge Mode", "Talk:Chambers of Xeric/Strategies" and the monsters' own. What a party adds is from
 * a player's guide there, "User:MoistAnchovy/CoX megascale guide". The pages only give the stats for a player with maxed
 * combat levels, so they are used for everyone.
 */
final class CoxScaling
{
	/** The titles of the monsters' pages; the Great Olm's claws are apart from his head. */
	private static final Set<String> MONSTERS = Set.of("Tekton", "Great Olm", "Great Olm (Left claw)",
		"Great Olm (Right claw)", "Guardian (Chambers of Xeric)", "Skeletal Mystic", "Deathly ranger", "Deathly mage",
		"Muttadile", "Vasa Nistirio", "Glowing crystal", "Vespula", "Abyssal portal", "Vanguard", "Ice demon",
		"Lizardman shaman (Chambers of Xeric)", "Scavenger beast", "Vespine soldier");

	static final class Raid
	{
		/** The size that the raid is scaled for, 1 to 100: it can be more than the players inside. */
		final int partySize;
		final boolean challengeMode;

		Raid(int partySize, boolean challengeMode)
		{
			this.partySize = Math.max(1, Math.min(100, partySize));
			this.challengeMode = challengeMode;
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Raid && partySize == ((Raid) o).partySize && challengeMode == ((Raid) o).challengeMode;
		}

		@Override
		public int hashCode()
		{
			return Objects.hash(partySize, challengeMode);
		}

		@Override
		public String toString()
		{
			return "party of " + partySize + (challengeMode ? ", Challenge Mode" : "");
		}
	}

	/** Whether the wiki gives what a damage figure needs. The Magic level is only needed when {@code magicMatters}. */
	static boolean known(StyleData.Monster m, Raid raid, boolean magicMatters)
	{
		if (raid == null || raid.partySize == 1)
		{
			return true;
		}
		switch (m.name)
		{
			case "Scavenger beast":
			case "Vespine soldier":
				// the guide does not cover them
				return false;
			case "Tekton":
				// his Defence grows less in Challenge Mode, and only the number for one player is published
				return !raid.challengeMode;
			case "Vespula":
			case "Abyssal portal":
			case "Deathly ranger":
			case "Glowing crystal":
			case "Great Olm (Left claw)":
			case "Great Olm (Right claw)":
				// for one player their Magic is their Defence, or half of it: it may grow as the Defence does, like Tekton's
				return !magicMatters;
			default:
				return true;
		}
	}

	/**
	 * The monster's stats in the raid, or its own with no raid or outside the Chambers. What no page gives for a party stays
	 * as it is for one player: ask {@link #known} first.
	 */
	static Levels levels(StyleData.Monster m, Raid raid)
	{
		Levels l = new Levels();
		l.attack = m.attack;
		l.strength = m.strength;
		l.defence = m.level;
		l.magic = m.magicLevel;
		l.ranged = m.ranged;
		l.magicDefence = m.magic;
		l.hitpoints = m.hitpoints;
		if (raid == null || !MONSTERS.contains(m.name))
		{
			return l;
		}
		boolean tekton = m.name.equals("Tekton");
		boolean crystal = m.name.equals("Glowing crystal");
		// No page says if the party or Challenge Mode goes first, nor how to round in between: a level may be off by one.
		if (known(m, raid, false))
		{
			int others = raid.partySize - 1;
			int root = (int) Math.sqrt(others);
			int offence = offence(raid);
			int defence = root + 7 * others / 10;
			// Tekton's Magic grows as his Defence: the example of the talk page
			int magic = tekton ? defence : offence;
			raise(l, offence, defence, known(m, raid, true) ? magic : 0);
			l.hitpoints = partyHitpoints(m, raid.partySize);
		}
		if (raid.challengeMode)
		{
			// Half more. But Tekton's page has 246 Defence and Magic for 205, and of the crystals only the Magic changes.
			// The pages of Vespula, the Abyssal portal and the Vanguards have other hitpoints: here they follow the rule.
			int more = tekton ? 20 : 50;
			raise(l, 50, crystal ? 0 : more, more);
			if (!crystal && !m.name.startsWith("Great Olm"))
			{
				l.hitpoints += l.hitpoints / 2;
			}
		}
		return l;
	}

	/** The percent a party adds to what a monster attacks with, most of the monsters' Magic included. */
	private static int offence(Raid raid)
	{
		int others = raid.partySize - 1;
		return 7 * (int) Math.sqrt(others) + others;
	}

	/**
	 * The most the Magic level may be where {@link #known} says that no page gives it: grown as most of the monsters' is. The
	 * least is what {@link #levels} leaves, the one for one player.
	 */
	static int mostMagic(StyleData.Monster m, Raid raid)
	{
		return plus(plus(m.magicLevel, offence(raid)), raid.challengeMode ? 50 : 0);
	}

	private static int partyHitpoints(StyleData.Monster m, int partySize)
	{
		if (m.name.startsWith("Great Olm"))
		{
			int most = m.name.equals("Great Olm") ? 13600 : 10200;
			return Math.min(most, m.hitpoints * (partySize + 1 - 3 * (partySize / 8)) / 2);
		}
		if (m.name.equals("Guardian (Chambers of Xeric)"))
		{
			// the formula of its page, with 99 Mining for everyone
			return 151 * (1 + partySize / 2) + 99 * partySize;
		}
		return m.hitpoints * (1 + partySize / 2);
	}

	/** Adds a percent to each level. */
	private static void raise(Levels l, int offence, int defence, int magic)
	{
		l.attack = plus(l.attack, offence);
		l.strength = plus(l.strength, offence);
		l.ranged = plus(l.ranged, offence);
		l.defence = plus(l.defence, defence);
		l.magic = plus(l.magic, magic);
	}

	/** Rounded down; a level of 1 stays 1. */
	private static int plus(int level, int percent)
	{
		return level == 1 ? 1 : level + level * percent / 100;
	}
}
