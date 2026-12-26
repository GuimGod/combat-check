/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Locale;

/** What the damage sums need to know about a weapon or a monster from its name alone. */
final class Weapons
{
	private Weapons()
	{
	}

	static boolean isFang(String weaponName)
	{
		return weaponName != null && weaponName.startsWith("Osmumten's fang");
	}

	/**
	 * The Tormented Demon's share of attacks that meet it without defence (every one of them lands, the calculator's
	 * phase "Shielded (Defenceless)"; the others meet its defence, "Shielded"). Its flames are not read from the game
	 * yet, so half of the attacks are taken to be without defence, in every class: the one place to change once they
	 * are read.
	 */
	static final double TORMENTED_DEMON_DEFENCELESS = 0.5;

	/**
	 * Xarpus in every mode and Verzik Vitur's second phase in every mode (with its transition), by NPC id (OSRS Wiki
	 * infoboxes: Xarpus Entry 10766-10769, normal 8338-8341, Hard 10770-10773; Verzik's Phase 2 10833-10834, 8372-8373,
	 * 10850-10851, the ids of the plugin's table and of DefenceDrains): a Scythe of vitur attacks there once every 16/3
	 * ticks, not every 5. Melee has to step back from Xarpus's poison and from Verzik's bombs, and a 5-tick weapon loses one
	 * tick of its cycle: Theatre of Blood/Strategies, Xarpus: "With a 5 tick weapon (Scythe or Soulreaper axe), players
	 * will only delay an attack once in their cycle. This uses 15/16 available ticks to damage the boss, or effectively a
	 * 5.33 tick attack speed". On these two, the Scythe always at 5.333, the damage it
	 * really deals; the other 5-tick weapons stay as they are.
	 */
	private static final int[] SCYTHE_WALKED = {10766, 10767, 10768, 10769, 8338, 8339, 8340, 8341, 10770, 10771,
		10772, 10773, 10833, 10834, 8372, 8373, 10850, 10851};
	/** The ticks a Scythe of vitur's attack takes on Xarpus and on Verzik's second phase, as the fight is played. */
	static final double SCYTHE_WALKED_SPEED = 16.0 / 3;

	/**
	 * The ticks a Scythe of vitur's attack takes on the monster of this NPC id: {@link #SCYTHE_WALKED_SPEED} on Xarpus
	 * and Verzik's second phase, 0 everywhere else (the weapon's own speed).
	 */
	static double scytheSpeed(int npcId)
	{
		for (int id : SCYTHE_WALKED)
		{
			if (id == npcId)
			{
				return SCYTHE_WALKED_SPEED;
			}
		}
		return 0;
	}

	/** The share of the attacks that meet the monster without defence, every one of them landing: 0 but on the Tormented Demon. */
	static double defencelessShare(String monsterName)
	{
		return MonsterRules.fireShield(monsterName) ? TORMENTED_DEMON_DEFENCELESS : 0;
	}

	/**
	 * Whether the weapon fires this ammunition. A weapon and an ammunition the OSRS Wiki's pages settle go by them, by item id
	 * ({@link Ammunition}); anything else by the word in the name ({@link #ammoKind}).
	 */
	static boolean canFire(int weaponId, String category, String weaponName, int ammoId, String ammoName)
	{
		// a weapon or ammunition in another dress is the item it is (Variants)
		weaponId = Ammunition.knownWeapon(weaponId) ? weaponId : Variants.base(weaponId);
		ammoId = Ammunition.knownAmmunition(ammoId) ? ammoId : Variants.base(ammoId);
		if (Ammunition.knownWeapon(weaponId) && Ammunition.knownAmmunition(ammoId))
		{
			return Ammunition.fits(weaponId, ammoId);
		}
		if (ArchiveItems.ascensionBolts(ammoName) != ArchiveItems.ascensionCrossbows(weaponName))
		{
			// the Ascension bolts are fired by the Ascension crossbows alone, and they fire nothing else (OSRS Wiki)
			return false;
		}
		String kind = ammoKind(category, weaponName);
		return kind != null && has(ammoName, kind);
	}

	/**
	 * The Eclipse atlatl and the Hunter's spear, ranged weapons whose max hit comes from the Strength level and the melee
	 * strength bonus (OSRS Wiki, a page each): that bonus is what a piece offers them.
	 */
	static boolean hitsByStrength(String weaponName)
	{
		String n = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		return n.startsWith("eclipse atlatl") || n.startsWith("hunter's spear");
	}

	/** The rod and the flails made to kill vampyres: staves by their type, but held for their melee styles. */
	static boolean meleeStaff(String weaponName)
	{
		String n = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		return n.startsWith("rod of ivandis") || n.startsWith("ivandis flail") || n.startsWith("blisterwood flail");
	}

	/** What a rat bone weapon adds to its max hit (OSRS Wiki, Bone mace: "effective against all types of rats"; it attacks no other). */
	static final int RAT_BONE = 10;

	/** The rat bone weapons: the Bone mace, the Bone shortbow and the Bone staff. */
	static boolean isRatBone(String weaponName)
	{
		return startsWith(weaponName, "bone mace") || startsWith(weaponName, "bone shortbow") || startsWith(weaponName, "bone staff");
	}

	/** The staff of the Theatre of Blood that Verzik's first phase is fought with. */
	static boolean isDawnbringer(String weaponName)
	{
		return startsWith(weaponName, "dawnbringer");
	}

	/**
	 * A weapon that cannot attack without its charges (OSRS Wiki): the powered staves Tumeken's shadow, the Sanguinesti
	 * staff, the Eye of Ayak and the Warped sceptre when "(uncharged)", and Craw's bow and the Webweaver bow without
	 * revenant ether, "(u)", and the Bow of Faerdhinen and the Crystal bow "(inactive)", their charges of crystal used up
	 * (OSRS Wiki, Crystal bow: "Upon degrading, it reverts into an inactive version of itself, which can then be
	 * recharged"; Bow of Faerdhinen: the inactive bow is the one left without its shards). The Scythe of vitur, the
	 * Venator bow and the Tonalztics of Ralos still attack uncharged. Zorya's tome uncharged casts nothing (OSRS Wiki,
	 * Zorya's tome: "To use the tome's built-in spell, it must be charged").
	 */
	static boolean cannotAttackUncharged(String weaponName)
	{
		if (weaponName == null || !weaponName.endsWith(")"))
		{
			return false;
		}
		String n = weaponName.toLowerCase(Locale.ROOT);
		if (n.endsWith("(inactive)") && (n.startsWith("bow of faerdhinen") || n.startsWith("crystal bow")))
		{
			return true;
		}
		if (n.endsWith("(uncharged)"))
		{
			return n.contains("tumeken's shadow") || n.contains("sanguinesti staff") || n.contains("eye of ayak")
				|| n.contains("warped sceptre") || ArchiveItems.isTome(n);
		}
		return n.endsWith("(u)") && (n.startsWith("craw's bow") || n.startsWith("webweaver bow"));
	}

	/** A revenant weapon without revenant ether, "(u)": its extra 50% in the Wilderness needs the charges (the calculator's). */
	static boolean uncharged(String weaponName)
	{
		String n = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		return n.endsWith("(u)") || n.endsWith("(uncharged)");
	}

	/**
	 * The Keris partisan of amascut (item 30891): the RuneLite item data gives it no stab and no strength bonus, the
	 * OSRS Wiki (Keris partisan of amascut) +108 and +67 inside the Tombs of Amascut and +58 and +45 outside.
	 */
	static final int KERIS_PARTISAN_OF_AMASCUT = 30891;
	static final int KERIS_OF_AMASCUT_STAB = 108;
	static final int KERIS_OF_AMASCUT_STRENGTH = 67;

	static int stab(int itemId, int fromGame)
	{
		return itemId == KERIS_PARTISAN_OF_AMASCUT ? KERIS_OF_AMASCUT_STAB : fromGame;
	}

	static int strength(int itemId, int fromGame)
	{
		return itemId == KERIS_PARTISAN_OF_AMASCUT ? KERIS_OF_AMASCUT_STRENGTH : fromGame;
	}

	static int inquisitorWeight(String itemName)
	{
		if (itemName == null)
		{
			return 0;
		}
		if (itemName.startsWith("Inquisitor's great helm"))
		{
			return 1;
		}
		return itemName.startsWith("Inquisitor's hauberk") || itemName.startsWith("Inquisitor's plateskirt") ? 2 : 0;
	}

	/** The word in the name of the ammunition a weapon shoots: "bolts", "arrow", or null when it takes none from the slot. */
	static String ammoKind(String category, String weaponName)
	{
		if ("Crossbow".equals(category))
		{
			// Karil's crossbow shoots bolt racks and nothing else; no other crossbow shoots them
			return has(weaponName, "karil's crossbow") ? "bolt rack" : "bolts";
		}
		return "Bow".equals(category) && !shootsNoAmmo(category, weaponName) ? "arrow" : null;
	}

	/** A bow that makes its own arrows: what is in the ammunition slot gives it nothing. */
	static boolean shootsNoAmmo(String category, String weaponName)
	{
		String weapon = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		return "Bow".equals(category) && (weapon.contains("crystal bow") || weapon.contains("corrupted bow")
			|| weapon.contains("faerdhinen") || weapon.contains("craw's bow") || weapon.contains("webweaver bow"));
	}

	/** True for the weapons that are their own ammunition (thrown weapons, the blowpipe, chinchompas). */
	static boolean throwsItself(String category)
	{
		return "Thrown".equals(category) || "Chinchompas".equals(category);
	}

	/** True for what a bow, a crossbow or a ballista shoots. */
	static boolean isShotAmmo(String name)
	{
		return has(name, "arrow") || has(name, "bolts") || has(name, "bolt rack") || has(name, "javelin");
	}

	static boolean has(String name, String part)
	{
		return name != null && name.toLowerCase(Locale.ROOT).contains(part);
	}

	/** Whether the name starts so, in capitals or not: with no lower-case copy of it, as the figures ask it at every level. */
	static boolean startsWith(String name, String prefix)
	{
		return name != null && name.regionMatches(true, 0, prefix, 0, prefix.length());
	}
}
