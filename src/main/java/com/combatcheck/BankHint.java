/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The weapon of the bank that would deal the most to the monster fought: the weapon only, never a set or a shield,
 * against the set worn now. One weapon at a time goes in the place of the one in hand, everything else worn kept as it
 * is; a weapon of two hands takes the shield off. It is counted the way the weapon notice counts a carried weapon
 * (damage per second, each class with its own attack prayer) and shown only when it deals at least the minimum more,
 * outside the raids.
 *
 * <p>The bank is the one last seen open: until it is, there is no line. A weapon with no charges, or one that needs
 * ammunition the player does not have on (worn or in Dizana's quiver), is left out; another dress of a weapon (an
 * ornament kit, a recolour) is the weapon itself ({@link Variants}, the plugin's {@code itemOf}).
 */
final class BankHint
{
	/** The minimum gain by default, in percent. */
	static final double DEFAULT_MINIMUM = 10;
	/** The ticks an attack prayer still counts once it is off: the slowest weapon's attack, the Dark bow's. */
	static final int PRAYER_TICKS = 9;

	private BankHint()
	{
	}

	/**
	 * True outside the raids, where the line is shown: not inside the Chambers of Xeric, not in the Theatre of Blood
	 * (its party status 2 and up: inside or watching), not in a room of the Tombs of Amascut, not in a party of the
	 * Fractured Archive (its places that hold someone), and never on a monster of any of the four raids, wherever it is
	 * read.
	 */
	static boolean allowed(boolean inChambers, int theatreStatus, boolean inTombs, int archiveMembers, StyleData.Monster monster)
	{
		if (inChambers || theatreStatus >= 2 || inTombs || archiveMembers > 0)
		{
			return false;
		}
		return monster == null || !(monster.fracturedArchive || monster.coxScaling != 0 || monster.tobScaling != 0
			|| monster.toa);
	}

	/**
	 * The weapons among the carried pieces, by item. A weapon in the inventory is left out of the bank's line: it is a
	 * switch the weapon notice already names, not a trip to the bank.
	 */
	static List<Integer> carriedWeapons(List<SwitchSet.Piece> carried)
	{
		List<Integer> ids = new ArrayList<>();
		if (carried != null)
		{
			for (SwitchSet.Piece p : carried)
			{
				if (p != null && p.slot == SwitchSet.WEAPON && p.itemId > 0 && !ids.contains(p.itemId))
				{
					ids.add(p.itemId);
				}
			}
		}
		return ids;
	}

	/** True for a bank placeholder: none of it (the game shows it with 0) or the placeholder's own item. */
	static boolean placeholder(int quantity, int placeholderTemplateId)
	{
		return quantity <= 0 || placeholderTemplateId != -1;
	}

	/** True for a weapon of the bank that may be counted: not one without its charges. */
	static boolean usable(String weaponName)
	{
		return weaponName != null && !Weapons.uncharged(weaponName) && !Weapons.cannotAttackUncharged(weaponName);
	}

	/**
	 * True when the weapon can attack with what is on: one that shoots no ammunition, or a bow or a crossbow with
	 * ammunition it fires in the slot or in Dizana's quiver ({@code ammo}, the plugin's shotAmmo).
	 */
	static boolean firesWhatIsOn(int itemId, String category, String weaponName, SwitchSet.Piece ammo)
	{
		if (Weapons.ammoKind(category, weaponName) == null)
		{
			return true;
		}
		return ammo != null && Weapons.canFire(itemId, category, weaponName, ammo.itemId, ammo.name);
	}

	/**
	 * What is worn with the bank's weapon in hand: the same pieces, the weapon changed; a weapon of two hands takes the
	 * shield off.
	 */
	static SwitchSet.Piece[] withWeapon(SwitchSet.Piece[] worn, SwitchSet.Piece weapon)
	{
		SwitchSet.Piece[] with = worn.clone();
		with[SwitchSet.WEAPON] = weapon;
		if (weapon != null && weapon.twoHanded && with.length > SwitchSet.SHIELD)
		{
			with[SwitchSet.SHIELD] = null;
		}
		return with;
	}

	/**
	 * What the figures of the fight go by besides the items worn: the player's levels, attack prayers and fragments, the
	 * monster's levels, its magic defence, which the Eye of Ayak's special attack takes down, and what the place adds to
	 * it, and the ammunition in Dizana's quiver. Hitpoints change with every hit, so they are here only where a figure
	 * goes by them: with ruby bolts (e) on, the monster's and whether the player has the 10 their effect takes; with a
	 * piece of Dharok's on, the player's.
	 */
	static List<Object> fight(SetCalc.Player p, SetCalc.Target t, SwitchSet.Piece[] worn, SwitchSet.Piece quiverAmmo)
	{
		boolean ruby = quiverAmmo != null && SetCalc.boltKind(quiverAmmo.name) == SetCalc.RUBY;
		boolean dharoks = false;
		for (SwitchSet.Piece piece : worn)
		{
			ruby |= piece != null && SetCalc.boltKind(piece.name) == SetCalc.RUBY;
			dharoks |= piece != null && piece.name != null && piece.name.startsWith("Dharok's ");
		}
		return Arrays.asList(p.attack, p.strength, p.ranged, p.magic, p.prayerAttack, p.prayerStrength, p.prayerRanged,
			p.prayerRangedStrength, p.prayerMagic, p.prayerMagicDamage, p.fragments, t.defenceLevel, t.magicLevel, t.magic,
			t.tbowMagic, t.onTask, t.inWilderness, quiverAmmo == null ? 0 : quiverAmmo.itemId, ruby ? t.hitpointsNow : 0,
			ruby && p.hitpoints >= 10, dharoks ? p.hitpoints : 0);
	}

	/** One weapon of the bank as it would be counted: its item, its set and the figure per tick (-1 for none). */
	static final class Candidate
	{
		final int itemId;
		final String name;
		final SetCalc.Loadout loadout;
		double perTick = -1;

		Candidate(int itemId, String name, SetCalc.Loadout loadout)
		{
			this.itemId = itemId;
			this.name = name;
			this.loadout = loadout;
		}
	}

	/** The weapon the line names and how much more it deals, in percent. */
	static final class Result
	{
		final int itemId;
		final String name;
		final double gain;

		Result(int itemId, String name, double gain)
		{
			this.itemId = itemId;
			this.name = name;
			this.gain = gain;
		}
	}

	/**
	 * The best of the candidates over {@code current} (the figure per tick of what is worn now), when it deals at least
	 * {@code minimum} percent more; null otherwise. Each candidate is counted with the attack prayer of its own class
	 * ({@link SetCalc#withPrayerOf}), as the weapon notice counts a carried weapon; one that has no figure is left out.
	 */
	static Result best(double current, List<Candidate> candidates, SetCalc.Player stats, SetCalc.Target target,
		double minimum)
	{
		return best(current, candidates, stats, target, minimum, null);
	}

	/**
	 * {@link #best}, first among the weapons of {@code classFirst} (the class in hand) and only when none of them is
	 * pointed at among the others, as the weapon notice; null for all at
	 * once.
	 */
	static Result best(double current, List<Candidate> candidates, SetCalc.Player stats, SetCalc.Target target,
		double minimum, String classFirst)
	{
		if (current < 0)
		{
			return null;
		}
		Result best = null;
		for (int pass = 0; pass < (classFirst == null ? 1 : 2) && best == null; pass++)
		{
			best = best(current, candidates, stats, target, minimum, classFirst, pass);
		}
		return best;
	}

	private static Result best(double current, List<Candidate> candidates, SetCalc.Player stats, SetCalc.Target target,
		double minimum, String classFirst, int pass)
	{
		Result best = null;
		double most = -1;
		for (Candidate c : candidates)
		{
			if (!SetCalc.plain(c.loadout) || !SetCalc.counted(c.loadout))
			{
				continue;
			}
			String cls = SetCalc.combatClass(c.loadout);
			if (classFirst != null && !CombatCheckPlugin.inPass(pass, cls, classFirst))
			{
				continue;
			}
			c.perTick = SetCalc.perTick(c.loadout, SetCalc.withPrayerOf(stats, cls), target, false);
			if (c.perTick < 0)
			{
				continue;
			}
			double gain = current == 0 ? (c.perTick > 0 ? Double.POSITIVE_INFINITY : Double.NaN) : SetCalc.gain(current, c.perTick);
			// where the weapon in hand deals nothing every gain is the same: the figure says which deals the most
			if (CombatCheckPlugin.pointsAt(gain, minimum) && c.perTick > most)
			{
				best = new Result(c.itemId, c.name, gain);
				most = c.perTick;
			}
		}
		return best;
	}

	/**
	 * The weapons of the bank last seen open, by item (each dress as its weapon, once), and a count of the times it was
	 * read. The line is kept while nothing it goes by changes: it would weigh on the client worked out every tick.
	 */
	static final class Memory
	{
		private List<Integer> weapons;
		private int version;
		private Object key;
		private Result last;
		private SetCalc.Player prayed;
		private int prayedTick;

		/** The bank was seen open with these weapons in it. */
		void bank(List<Integer> weaponIds)
		{
			List<Integer> distinct = new ArrayList<>();
			for (Integer id : weaponIds)
			{
				if (id != null && id > 0 && !distinct.contains(id))
				{
					distinct.add(id);
				}
			}
			if (!distinct.equals(weapons))
			{
				weapons = Collections.unmodifiableList(distinct);
				version++;
			}
		}

		/** The weapons of the bank last seen, or null when it was never seen open. */
		List<Integer> weapons()
		{
			return weapons;
		}

		int version()
		{
			return version;
		}

		/**
		 * True when the line must be worked out again for this key (the monster, what is worn or carried, the spell on
		 * autocast, the bank's version, the settings, {@link #fight}): it is kept as it was otherwise.
		 */
		boolean changed(Object newKey)
		{
			return !Objects.equals(key, newKey);
		}

		/** The line worked out for this key. */
		void remember(Object newKey, Result result)
		{
			key = newKey;
			last = result;
		}

		Result last()
		{
			return last;
		}

		/**
		 * The player with the attack prayers that were on up to {@link #PRAYER_TICKS} ago, when none is on now. One turned on
		 * for each attack alone is off in between, and the line would come and go with it.
		 */
		SetCalc.Player prayed(SetCalc.Player now, int tick)
		{
			if (SetCalc.attackPrayerOn(now))
			{
				prayed = now;
				prayedTick = tick;
			}
			else if (prayed != null && tick - prayedTick <= PRAYER_TICKS)
			{
				now.prayerAttack = prayed.prayerAttack;
				now.prayerStrength = prayed.prayerStrength;
				now.prayerRanged = prayed.prayerRanged;
				now.prayerRangedStrength = prayed.prayerRangedStrength;
				now.prayerMagic = prayed.prayerMagic;
				now.prayerMagicDamage = prayed.prayerMagicDamage;
			}
			return now;
		}

		void forgetLine()
		{
			key = null;
			last = null;
			prayed = null;
		}

		/** Logged out: the next account's bank is not this one's, so nothing is named until it is seen open. */
		void clear()
		{
			weapons = null;
			version++;
			forgetLine();
		}
	}
}
