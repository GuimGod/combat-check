/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Expected damage per game tick of a whole set of gear (weapon and armour) against a monster,
 * for melee, ranged and the staves that have their own attack. It exists to compare two sets
 * the player is carrying: the one worn and the one in the inventory.
 *
 * <p>Only the standard accuracy and max hit formulas are here (OSRS Wiki), with the handful of
 * weapon rules listed below, the Slayer helmet on a task and the Salve amulet against the undead
 * (the two do not stack: the amulet wins), and the weapons whose strength depends on what the
 * monster is: demonbane, dragon hunter, keris, leaf-bladed, the revenant weapons in the Wilderness,
 * the crystal bows with crystal armour, the Colossal blade, the Tonalztics and the Void sets.
 * Anything this class does not know is left out: such a weapon is reported by
 * {@link #plain(Loadout)} so that no figure is shown.
 *
 * <p>The chance to hit is {@link HitChance}'s, and what a weapon, a worn piece or a monster does by a rule of its own is in
 * {@link WeaponKinds}, {@link Vampyres}, {@link WornSets}, {@link WornBonuses} and {@link MonsterRules}, all written from the
 * OSRS Wiki's pages. The sums here take the steps in the order of the OSRS Wiki DPS calculator, and so do the rules that are
 * still in them: the Tombs of Amascut's (Tumeken's shadow four times, the Keris partisan of the sun below a quarter of the
 * hitpoints, the defence roll by the raid level), the Nightmare's totems (magic twice) and the monsters every attack of a
 * class lands at the max hit on. The Royal Titans get no ranged figure: their ranged accuracy depends on whether they stand
 * in melee distance, which is not known here. The Wardens of the Tombs' second phase get none at all: every attack lands
 * there and the accuracy goes to the damage, by a formula that is not published.
 *
 * <p>Ruby bolts (e) are counted with the monster's current health, diamond and onyx ones by their own rules; the effects of
 * the other enchanted bolts are not counted. Dizana's quiver charged, the blessed one and Dizana's max cape add 10 ranged accuracy and 1 ranged strength
 * to the arrows and bolts the weapon shoots ({@link #QUIVER_ACCURACY}; not to javelins, as the OSRS Wiki says and the
 * calculator does not). Not counted: anything a monster does during the fight.
 */
final class SetCalc
{
	/**
	 * What Dizana's quiver charged, the blessed one and Dizana's max cape add to the arrows and bolts the weapon shoots (OSRS
	 * Wiki, the page of each).
	 */
	static final int QUIVER_ACCURACY = 10;
	static final int QUIVER_STRENGTH = 1;

	/** The bonuses of everything worn, and the weapon. */
	static final class Loadout
	{
		int stab;
		int slash;
		int crush;
		int magic;
		int ranged;
		int strength;
		int rangedStrength;
		/** Magic damage, in percent. */
		double magicDamage;
		int inquisitor;
		String weaponName = "";
		/** The weapon's category in the bundled table ("Bow", "Powered Staff", "Scythe"...), or null. */
		String category;
		/** Ticks between attacks, as on the item. */
		int speed = 4;
		List<StyleData.Style> styles = Collections.emptyList();
		/** Enchanted bolts other than ruby, diamond and onyx: their effect is not counted, so a crossbow with them gets no figure. */
		boolean boltEffect;
		/** Ruby, diamond or onyx bolts (e) in the ammunition slot: {@link #RUBY}, {@link #DIAMOND}, {@link #ONYX}, or 0. */
		int bolt;
		/** Slayer helmet or Black mask worn: {@link SetEffects#MASK}, {@link SetEffects#MASK_IMBUED}, or 0. */
		int mask;
		/** Salve amulet worn: one of the {@code SetEffects.SALVE} kinds, or 0. */
		int salve;
		/** Amulet of avarice worn: a fifth more accuracy and damage against the revenants. */
		boolean avarice;
		/** Crystal armour worn, weighted as the game does (helm 1, legs 2, body 3): counts with a crystal bow. */
		int crystal;
		/** The whole Void set worn, for melee, for ranged and for magic: 0 none, 1 Void, 2 Elite Void. */
		int voidMelee;
		int voidRanged;
		int voidMagic;
		/** The spell on autocast, by its number in the game's autocast setting; 0 for none or not known. */
		int spell;
		/** The element of the charged tome in the shield slot ("fire", "water", "earth"), or null. */
		String tome;
		/** The Tome of Fire is charged with searing pages: a fire spell's least hit is a tenth of its max before the tome. */
		boolean searingPages;
		/** Dharok's whole set is worn: the max hit grows with the hitpoints the player has lost. */
		boolean dharokSet;
		/** Ahrim's whole set with the Amulet of the damned: a quarter of the spells deal 30% more. */
		boolean ahrimsSet;
		/** Karil's whole set with the Amulet of the damned: now and then a second hit ({@link WornSets#karilsSecondHit}). */
		boolean karilsSet;
		/** The whole obsidian armour: with a TzHaar weapon, a tenth more accuracy and max hit. */
		boolean obsidianSet;
		/** A Berserker necklace: with a TzHaar weapon, a fifth more damage on each hit. */
		boolean berserkerNecklace;
		/** The ranged strength of the ammunition shot alone: the ogre bows take theirs from it and nothing else. */
		int ammoRangedStrength;
		/** A blowpipe whose darts are known: their strength is already in {@link #rangedStrength}. */
		boolean dartKnown;
		/** The name of the ammunition the weapon shoots (from the slot or Dizana's quiver), or null for none. */
		String ammo;
		/** The name of what is in the ammunition slot, whatever the weapon shoots, or null for nothing. */
		String ammoWorn;
		/**
		 * Dizana's quiver charged, the Blessed Dizana's quiver or Dizana's max cape worn ({@link SetEffects#dizanaQuiver}):
		 * with arrows or bolts shot ({@link #ammo}), {@link #QUIVER_ACCURACY} and {@link #QUIVER_STRENGTH} more.
		 */
		boolean dizanaQuiver;
		/** Efaritay's aid worn, for the vampyres ({@link Vampyres}). */
		boolean efaritay;
		/** The Confliction gauntlets worn: with a weapon of one hand, magic rolls its accuracy their way. */
		boolean conflictionGauntlets;
		/** The Brimstone ring is worn ({@link SetCalc#magicChance}). */
		boolean brimstoneRing;
		/**
		 * The element of the amulet worn that adds 2 to the base max hit of a spell of its element ("fire" for the Amulet
		 * of fire), "all" for the Elemental amulet, null for none ({@link WornSets#amuletElement}).
		 */
		String elementalAmulet;
		/** The Chaos gauntlets worn: more on the base max hit of a bolt spell ({@link WornBonuses#CHAOS_GAUNTLETS}). */
		boolean chaosGauntlets;
		/** The weapon takes both hands (the game's item data). */
		boolean twoHanded;
		/** The Blood Moon set with the Dual macuahuitl: an attack can come a tick sooner ({@link WornSets#bloodMoonTicks}). */
		boolean bloodMoonSet;
		/** The Blue Moon set with its spear: after some spells it attacks in melee too ({@link WornSets#blueMoonAttacks}). */
		boolean blueMoonSet;
		/** A whole set is worn that adds damage this class does not count ({@link #weighed}). */
		boolean uncountedSet;
		/**
		 * The stab, slash, crush and ranged defence bonuses of everything worn, added up: Dinh's bulwark's strength
		 * ({@link #bulwarkStrength}).
		 */
		int defence;
	}

	/** Boosted levels and prayer multipliers (100 for none). */
	static final class Player
	{
		int attack;
		int strength;
		int ranged;
		int magic;
		/**
		 * The Magic level without a boost, for the most an elemental spell hits ({@link SetCalc#spellBase}) and the chance to
		 * freeze ({@link Target#freezeThreshold}); 0 for the boosted one.
		 */
		int magicUnboosted;
		int prayerAttack = 100;
		int prayerStrength = 100;
		int prayerRanged = 100;
		int prayerRangedStrength = 100;
		int prayerMagic = 100;
		/** Magic damage a prayer adds, in percent (4 for Augury). */
		double prayerMagicDamage;
		/** The Kandarin hard diary: enchanted bolt effects go off a tenth more often. */
		boolean kandarinDiary;
		/** The player's own hitpoints: the ruby effect does nothing under 10. */
		int hitpoints = 99;
		/** The player's Hitpoints level, for Dharok's set. */
		int hitpointsMax = 99;
		/** The Prayer level and the prayer scrolls read, to know the best attack prayer of each class. */
		int prayerLevel = 99;
		boolean piety = true;
		/** Zeal unlocked and usable ({@link ArchiveItems#ZEAL_ATTACK}): it takes Piety's place. */
		boolean zeal;
		boolean chivalry = true;
		boolean rigour = true;
		boolean deadeye = true;
		boolean augury = true;
		boolean vigour = true;
		/** The boosted Mining level: a pickaxe's damage on the Guardians of the Chambers of Xeric grows with it. */
		int mining = 99;
		/** The elements ("fire", "water", "earth", "air") whose fragment of the Fractured Archive the player broke. */
		final java.util.Set<String> fragments = new java.util.HashSet<>();
	}

	static final class Target
	{
		String name = "";
		/** Its npc id, for a rule of one form of a monster alone ({@link MonsterRules#takesMaxHit}). */
		int npcId;
		int defenceLevel;
		int stab;
		int slash;
		int crush;
		int magicLevel;
		int magic;
		int light;
		int standard;
		int heavy;
		int size = 1;
		/** How many of the three tiles of the Obligator's Thrust it stands on ({@link ArchiveItems#thrustTiles}); 0 for its size. */
		int thrustTiles;
		/** The higher of the monster's Magic level and magic attack bonus: what the Twisted bow scales with. */
		int tbowMagic;
		/** Taken off every melee and ranged hit that lands (negative adds to it). */
		int flatArmour;
		/** Taken off every magic hit that lands: Bork's, by the Smorks' health ({@link BorkArmour}). */
		int magicResistance;
		/**
		 * What cannot hurt it: 'M' no melee at all, 'f' melee only with a polearm (it flies or stays out of
		 * reach), 'r' no ranged, 'g' no magic, 'p' nothing but melee with a pickaxe (the Guardians of the
		 * Chambers of Xeric), 'b' nothing but a demonbane weapon (the Doom of Mokhaiotl's shield), 'i' nothing but
		 * ranged with Ice arrows on (the Fire Warrior of Lesarkus), 'w' no magic but a water spell (Fareed), 'a' no Ancient
		 * Magicks (the Archive Guardian).
		 */
		String immune = "";
		/** The Salve amulet works on it. */
		boolean undead;
		/** The player is on a Slayer task of this monster: the Slayer helmet works on it. */
		boolean onTask;
		boolean demon;
		boolean dragon;
		boolean kalphite;
		/** Only a leaf-bladed weapon, broad ammunition or Magic Dart hurts it (Kurask, Turoth). */
		boolean leafy;
		/** A monster of the Chambers of Xeric: the Twisted bow scales with up to 350 magic instead of 250. */
		boolean xerician;
		/** A vampyre's tier, 0 for none ({@link Vampyres}). */
		int vampyre;
		/** What each hit that lands is divided by, rounded down, for melee, ranged and magic (1 for no division). */
		int meleeDivisor = 1;
		int rangedDivisor = 1;
		int magicDivisor = 1;
		/** A hit of 1 or more that is divided stays at least 1 (Tekton against magic, the Kraken against ranged). */
		boolean divisionKeepsOne;
		/** No division for a fire spell or a demonbane weapon (the Ice demon). */
		boolean divisionSparesFire;
		/** No division with a pickaxe in hand (the Slagilith). */
		boolean divisionSparesPickaxe;
		/** The ogres' rule: half of a Crumble Undead spell's hit instead, all of a Comp ogre bow's with brutal arrows. */
		boolean ogreDivision;
		/** Every attack lands (the Doom of Mokhaiotl shielded and burrowed, the Spawn of the Abyssal Sire). */
		boolean everyAttackLands;
		/** Every melee attack lands, the others roll as usual (Bork stunned: {@link BorkStun#stun}). */
		boolean meleeLands;
		/**
		 * The Leviathan's enrage, in the abyssal pathfinder's light: every ranged attack lands and deals a fifth of its max hit
		 * at least (OSRS Wiki, The Leviathan/Strategies); what magic deals is in {@link #magicMultiplier}.
		 */
		boolean pathfinder;
		/** A hit that lands kills it, whatever the hit: every attack deals its hitpoints (Scurrius's rats, the Flowers). */
		boolean oneHit;
		/** One of Araxxor's araxytes that some attacks always deal their max hit to ({@link MonsterRules#araxyteTakesMaxHit}). */
		boolean araxyteMax;
		/**
		 * The Abyssal Sire's Respiratory systems: every hit that lands is at least half the max hit, and a demonbane weapon's
		 * hit that lands kills one ({@link MonsterRules#halfAtLeast}, {@link MonsterRules#diesToDemonbane}).
		 */
		boolean leastHalfMax;
		boolean demonbaneKills;
		/**
		 * The magic attack bonus from which a freeze always lands on it, whatever its defence ({@link
		 * MonsterRules#guaranteedFreezeBonus}); 0 for a monster a freeze rolls against as any spell.
		 */
		int freezeThreshold;
		/** A water spell holds it as a freeze does ({@link MonsterRules#waterHolds}). */
		boolean waterFreezes;
		/** Its magic defence is rolled with its Defence level, not its Magic level ({@link MonsterRules#magicDefenceFromDefence}). */
		boolean magicDefenceFromDefence;
		/** How much of a demonbane weapon's bonus a demon takes, in percent. */
		int demonbane = 100;
		/** The fight is in the Wilderness, where the revenant weapons are stronger. */
		boolean inWilderness;
		/** Its hitpoints, and how many it has left now (0 when not known: then it is taken at full health). */
		int hitpoints;
		int hitpointsNow;
		/** The element it is weak to and by how much, in percent; null and 0 for none. */
		String weakness;
		int weaknessSeverity;
		/**
		 * A monster of the Tombs of Amascut: Tumeken's shadow multiplies its bonuses by four instead of three, Osmumten's
		 * fang rolls its accuracy twice as the raid does it (1 - (1 - p)^2), and the Keris partisan of the sun is a
		 * quarter more accurate below a quarter of the monster's hitpoints.
		 */
		boolean toa;
		/** The raid level its defence roll is multiplied by, as (250 + it) / 250; 0 for none. */
		int toaInvocation;
		/** What each hit that lands is multiplied by, for melee, ranged and magic (the Nightmare's totems take magic twice). */
		int meleeMultiplier = 1;
		int rangedMultiplier = 1;
		int magicMultiplier = 1;
		/** Every attack of the class lands at the max hit (the calculator's ALWAYS_MAX_HIT_MONSTERS). */
		boolean alwaysMaxMelee;
		boolean alwaysMaxRanged;
		boolean alwaysMaxMagic;
		/** The Hueycoatl's tail: a hit deals no more than its cap, and a miss can deal 1 ({@link MonsterRules#hueycoatlTail}). */
		boolean hueycoatlTail;
		/** Verzik's first phase: a hit over its limit is rolled again ({@link MonsterRules#verzikFirstPhase}). */
		boolean verzikP1;
		/** The Royal Titans' elementals: a spell lands by the magic attack bonus alone ({@link MonsterRules#titanElementalChance}). */
		boolean titanElemental;
		/** The Wardens of the Tombs of Amascut's second phase: no figure ({@link SetCalc#perTick}). */
		boolean wardenP2;
		/**
		 * The raid changes its levels, or its Magic level alone, in a way that is not published ({@link CoxScaling#known}): no
		 * figure, or none for what goes by the Magic level.
		 */
		boolean levelsUnknown;
		boolean magicUnknown;
		/** No ranged figure: the Royal Titans' ranged accuracy depends on whether they stand in melee distance. */
		boolean noRangedFigure;
		/** The Tormented Demon's fire shield, which some weapons go through ({@link MonsterRules#fireShieldShare}). */
		boolean fireShield;
		/**
		 * The share of the attacks that meet it without defence, every one of them landing; the others roll against its
		 * defence. The Tormented Demon's ({@link Weapons#TORMENTED_DEMON_DEFENCELESS}) until the plugin reads it in game;
		 * 0 for every other monster.
		 */
		double defencelessShare;
		/**
		 * The ticks a Scythe of vitur's attack takes on it, on average, where the fight makes it slower than the weapon's
		 * 5: 16/3 on Xarpus and Verzik's second phase ({@link Weapons#scytheSpeed}); 0 for the weapon's own speed.
		 */
		double scytheSpeed;
	}

	/** The highest of the five attack bonuses worn, or null when two of them tie for it. */
	private static String highestBonus(Loadout l)
	{
		return WornBonuses.highestAttackBonus(l.stab, l.slash, l.crush, l.ranged, l.magic);
	}

	/** An attack's chance to land with the share of attacks that meet the monster without defence (and land). */
	static double withDefenceless(Target t, double chance)
	{
		return t.defencelessShare <= 0 ? chance : t.defencelessShare + (1 - t.defencelessShare) * chance;
	}

	/** What the Tormented Demon's shield leaves of a hit, on the monster's side (after a 0 is raised to 1). */
	static final Scale FIRE_SHIELD = new Scale(MonsterRules.fireShieldShare(), false, false);

	static final int RUBY = 1;
	static final int DIAMOND = 2;
	/** Onyx bolts (e), counted since 2026-11-19 as the calculator counts them. */
	static final int ONYX = 3;

	/** The bolts' name as the reminders show it: "Ruby", "Diamond", "Onyx"; "" for none. */
	static String boltName(int kind)
	{
		return kind == RUBY ? "Ruby" : kind == DIAMOND ? "Diamond" : kind == ONYX ? "Onyx" : "";
	}

	/**
	 * Magic Dart and Iban Blast by their number in the game's autocast setting (OSRS Wiki, Varbit 276). Named only:
	 * neither gets a figure here ({@link #spellBase} gives 0 for both).
	 */
	static final int MAGIC_DART = 18;
	static final int IBAN_BLAST = 47;
	/** Crumble Undead by its number in the game's autocast setting (OSRS Wiki, Varbit 276): no figure either. */
	static final int CRUMBLE_UNDEAD = 17;

	/** {@link #RUBY}, {@link #DIAMOND} or {@link #ONYX} for enchanted bolts of any tier, 0 for anything else. */
	static int boltKind(String itemName)
	{
		if (itemName == null || !itemName.endsWith("(e)"))
		{
			return 0;
		}
		if (itemName.startsWith("Ruby bolts") || itemName.startsWith("Ruby dragon bolts"))
		{
			return RUBY;
		}
		// the Diamond ascension bolts (e): the diamond's effect, half as often ({@link #withBolt})
		if (itemName.startsWith("Onyx bolts") || itemName.startsWith("Onyx dragon bolts")
			|| itemName.startsWith("Onyx ascension bolts"))
		{
			// the Onyx ascension bolts (e) are onyx bolts, at half the chance on the Ascension crossbows (the calculator's
			// 7116717: it took them for dragonstone before)
			return ONYX;
		}
		return itemName.startsWith("Diamond bolts") || itemName.startsWith("Diamond dragon bolts")
			|| itemName.startsWith("Diamond ascension bolts") ? DIAMOND : 0;
	}

	/**
	 * Expected damage of one crossbow shot with ruby, diamond or onyx bolts (e): the effect on its share of the
	 * shots, the ordinary hit on the rest (OSRS Wiki). Ruby: 6% of the shots deal 20% of the monster's
	 * current health, at most 100 (22% and 110 with a Zaryte crossbow). Diamond: 10% of the shots cannot
	 * miss and roll up to 115% of the max hit (126%). The Kandarin hard diary adds a tenth to either chance.
	 */
	static double withBolt(int bolt, boolean zaryte, Player p, Target t, long max, double normal)
	{
		return withBolt(bolt, zaryte, p, t, max, normal, NO_SCALE);
	}

	/** The same, with the effect's hits scaled as {@link #hitScale} says (the Great Olm's claws take a third). */
	static double withBolt(int bolt, boolean zaryte, Player p, Target t, long max, double normal, Scale scale)
	{
		return withBolt(bolt, zaryte, p, t, max, normal, scale, scale, null);
	}

	/**
	 * The same, with the diamond bolt's effect scaled as the monster's side of {@code diamondScale} says and the ruby
	 * bolt's as the monster's side of {@code rubyScale} (the effects come after the player's own scaling: {@link
	 * Scale#monsterPart}): the Corporeal Beast's half of a ruby's comes earlier ({@link #rubyHit}). Each effect is then taken as
	 * the monster's own rules take any hit ({@link #takes}: its flat armour, and a {@code limit} when it has one), as the
	 * calculator does.
	 */
	static double withBolt(int bolt, boolean zaryte, Player p, Target t, long max, double normal, Scale diamondScale,
		Scale rubyScale, int[] limit)
	{
		return withBolt(bolt, zaryte, false, p, t, max, normal, diamondScale, rubyScale, limit);
	}

	/**
	 * The same, the effect going off half as often with {@code halved}: the Ascension crossbows (the Fractured Archive's
	 * first rewards proposal, its infographic of the crossbows: the bolts' effect chance halved).
	 * The effect itself is taken as the diamond's, Armour Piercing (115% of the max hit, not missing): the Rewards Poll Blog
	 * of 2026-07-30 calls them "the armour-piercing Diamond bolts"; the wiki's page of the Diamond ascension bolts (e) does
	 * not give the numbers. The Kandarin diary's tenth is taken on the halved chance, as on any bolts.
	 */
	static double withBolt(int bolt, boolean zaryte, boolean halved, Player p, Target t, long max, double normal,
		Scale diamondScale, Scale rubyScale, int[] limit)
	{
		return withBolt(bolt, zaryte, halved, p, t, max, normal, diamondScale, rubyScale, limit, Double.NaN);
	}

	/**
	 * The same, with the shot's chance to land ({@code accuracy}), which the onyx bolts' effect needs: 11% of the shots
	 * that land roll up to 120% of the max hit instead (132% with a Zaryte crossbow), never on the undead; the Kandarin
	 * diary's tenth and the Ascension crossbows' half on the chance as for any bolts (the calculator's onyxBolts, with
	 * c446f2e and 7116717). Without {@code accuracy} the onyx bolts count as plain ones.
	 */
	static double withBolt(int bolt, boolean zaryte, boolean halved, Player p, Target t, long max, double normal,
		Scale diamondScale, Scale rubyScale, int[] limit, double accuracy)
	{
		double diary = (p.kandarinDiary ? 1.1 : 1.0) * (halved ? 0.5 : 1.0);
		if (bolt == ONYX)
		{
			if (t.undead || Double.isNaN(accuracy))
			{
				return normal;
			}
			double chance = 0.11 * diary;
			long top = max * (zaryte ? 132 : 120) / 100;
			double effect = landed(0, top, t, diamondScale.monsterPart(), limit);
			return (1 - chance) * normal + accuracy * chance * effect;
		}
		if (bolt == DIAMOND)
		{
			double chance = 0.10 * diary;
			long top = max * (zaryte ? 126 : 115) / 100;
			// the effect rolls from 0 to its top, a 0 raised to 1 like any hit that lands (the calculator's order)
			double effect = landed(0, top, t, diamondScale.monsterPart(), limit);
			return chance * effect + (1 - chance) * normal;
		}
		int health = t.hitpointsNow > 0 ? t.hitpointsNow : t.hitpoints;
		if (bolt != RUBY || health <= 0 || p.hitpoints < 10)
		{
			return normal;
		}
		double chance = 0.06 * diary;
		long hit = rubyScale.monsters(rubyHit(zaryte, t));
		return chance * takes(hit, t, limit) + (1 - chance) * normal;
	}

	/** Whether this is one of the revenants, which the Amulet of avarice works on. */
	static boolean revenant(String monsterName)
	{
		return monsterName != null && monsterName.startsWith("Revenant");
	}

	/** What the Slayer helmet, the Salve amulet or the Amulet of avarice worn does on this monster ({@link WornBonuses#headOrNeck}). */
	static int[] headOrNeck(Loadout l, Target t, String combatClass)
	{
		return WornBonuses.headOrNeck(combatClass, l.mask, l.salve, l.avarice, t.onTask, t.undead, revenant(t.name));
	}

	/**
	 * Weapons never compared with another: most have a rule of their own that is not modelled here. The rat bone weapons
	 * and the Dawnbringer have a figure, for the pieces worn with them, and are not compared all the same: the first attack
	 * nothing but rats (OSRS Wiki, Bone mace: "cannot be used against any other type of monster"; the table does not say
	 * which monsters are rats) and the second is the staff of Verzik's first phase. The Dark bow (bh) attacks only in Bounty
	 * Hunter's areas and a few minigames (OSRS Wiki, Dark bow (bh)), and the Drygore blowpipe of the leagues has two
	 * accuracy rolls the calculator does not have (OSRS Wiki, Drygore blowpipe).
	 */
	private static final String[] NOT_PLAIN = {
		"purging staff", "thammaron", "accursed", "soulreaper", "verac",
		"eclipse atlatl", "hunter's spear", "salamander", "swamp lizard", "chinchompa",
		"barronite", "blisterwood", "ivandis", "wilderness", "gadderhammer",
		"holy water", "ballista", "bone staff", "dawnbringer", "starter",
		"bone mace", "bone shortbow", "dark bow (bh)", "drygore blowpipe",
	};

	private SetCalc()
	{
	}

	/** Dinh's bulwark, and its dress the Dinh's blazing bulwark. */
	static boolean isBulwark(String weaponName)
	{
		String n = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		return n.startsWith("dinh's bulwark") || n.startsWith("dinh's blazing bulwark");
	}

	/** The strength Dinh's bulwark adds ({@link WornBonuses#bulwarkStrength}); 0 for any other weapon. */
	static int bulwarkStrength(Loadout l)
	{
		return isBulwark(l.weaponName) ? WornBonuses.bulwarkStrength(l.defence) : 0;
	}

	/**
	 * True for enchanted bolts whose effect adds no damage of its own (sapphire and topaz drain a stat, jade knocks
	 * down, emerald poisons): a crossbow with them is counted as with plain bolts.
	 */
	static boolean harmlessBolts(String name)
	{
		String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
		return n.endsWith("(e)") && (n.startsWith("sapphire") || n.startsWith("jade") || n.startsWith("topaz") || n.startsWith("emerald"));
	}

	/**
	 * The player as they would be with a weapon of another combat class in hand. While an attack prayer is on,
	 * the other weapon is counted with the best attack prayer the player has for its own class: with Rigour on
	 * and a bow in hand, a sword in the inventory is compared with Piety, not with no prayer at all. With no
	 * attack prayer on, nothing is added to either.
	 */
	static Player withPrayerOf(Player p, String combatClass)
	{
		boolean anyOn = attackPrayerOn(p);
		boolean ownOn = StyleCalc.MELEE.equals(combatClass) ? p.prayerAttack > 100 || p.prayerStrength > 100
			: StyleCalc.RANGED.equals(combatClass) ? p.prayerRanged > 100 : p.prayerMagic > 100;
		if (!anyOn || ownOn)
		{
			return p;
		}
		return withBestPrayer(p, combatClass);
	}

	/** True while an attack prayer of any class is on. */
	static boolean attackPrayerOn(Player p)
	{
		return p.prayerAttack > 100 || p.prayerStrength > 100 || p.prayerRanged > 100 || p.prayerMagic > 100;
	}

	/**
	 * The player with the best attack prayer they have for a combat class turned on, whatever is on now: Zeal, Piety or
	 * Chivalry, Rigour or the best ranged prayer of the level, Augury or the best magic one. The other classes'
	 * prayers stay as they are (they do nothing to this class's figure).
	 */
	static Player withBestPrayer(Player p, String combatClass)
	{
		Player q = new Player();
		q.attack = p.attack;
		q.strength = p.strength;
		q.ranged = p.ranged;
		q.magic = p.magic;
		q.magicUnboosted = p.magicUnboosted;
		q.prayerAttack = p.prayerAttack;
		q.prayerStrength = p.prayerStrength;
		q.prayerRanged = p.prayerRanged;
		q.prayerRangedStrength = p.prayerRangedStrength;
		q.prayerMagic = p.prayerMagic;
		q.prayerMagicDamage = p.prayerMagicDamage;
		q.kandarinDiary = p.kandarinDiary;
		q.hitpoints = p.hitpoints;
		q.hitpointsMax = p.hitpointsMax;
		q.prayerLevel = p.prayerLevel;
		q.piety = p.piety;
		q.zeal = p.zeal;
		q.chivalry = p.chivalry;
		q.rigour = p.rigour;
		q.deadeye = p.deadeye;
		q.augury = p.augury;
		q.vigour = p.vigour;
		q.mining = p.mining;
		// the elemental fragments broken are the player's, whatever prayer is on: a spell keeps their 2
		q.fragments.addAll(p.fragments);
		int level = p.prayerLevel;
		if (StyleCalc.MELEE.equals(combatClass))
		{
			// Zeal, Piety, Chivalry, or the two best single prayers of the level
			q.prayerAttack = p.zeal ? ArchiveItems.ZEAL_ATTACK : p.piety ? 120 : p.chivalry ? 115
				: level >= 34 ? 115 : level >= 16 ? 110 : level >= 7 ? 105 : 100;
			q.prayerStrength = p.zeal ? ArchiveItems.ZEAL_STRENGTH : p.piety ? 123 : p.chivalry ? 118
				: level >= 31 ? 115 : level >= 13 ? 110 : level >= 4 ? 105 : 100;
		}
		else if (StyleCalc.RANGED.equals(combatClass))
		{
			boolean top = level >= 74 && p.rigour;
			int other = level >= 62 && p.deadeye ? 118 : level >= 44 ? 115 : level >= 26 ? 110 : level >= 8 ? 105 : 100;
			q.prayerRanged = top ? 120 : other;
			q.prayerRangedStrength = top ? 123 : other;
		}
		else
		{
			boolean top = level >= 77 && p.augury;
			boolean second = level >= 63 && p.vigour;
			q.prayerMagic = top ? 125 : second ? 118 : level >= 45 ? 115 : level >= 27 ? 110 : level >= 9 ? 105 : 100;
			q.prayerMagicDamage = top ? 4 : second ? 3 : level >= 45 ? 2 : level >= 27 ? 1 : 0;
		}
		return q;
	}

	static String combatClass(Loadout l)
	{
		String c = l.category == null ? "" : l.category;
		if (c.equals("Bow") || c.equals("Crossbow") || c.equals("Thrown") || c.equals("Chinchompas"))
		{
			return StyleCalc.RANGED;
		}
		if (c.endsWith("Staff"))
		{
			return StyleCalc.MAGIC;
		}
		return c.equals("Salamander") ? null : StyleCalc.MELEE;
	}

	/** True when this class knows everything that matters about the weapon. */
	static boolean plain(Loadout l)
	{
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		for (String s : NOT_PLAIN)
		{
			if (n.contains(s))
			{
				return false;
			}
		}
		if (Weapons.cannotAttackUncharged(l.weaponName))
		{
			// a powered staff without charges, a revenant bow without ether: it does not attack (OSRS Wiki)
			return false;
		}
		if (ArchiveItems.noFigure(n))
		{
			// the Obligator without charges: the OSRS Wiki does not say whether it attacks. No figure
			return false;
		}
		if (n.contains("blowpipe") && !l.dartKnown)
		{
			// the darts inside are most of its damage, and the game only tells which they are when it is checked
			return false;
		}
		String cls = combatClass(l);
		if (cls == null)
		{
			return false;
		}
		if (StyleCalc.MAGIC.equals(cls))
		{
			// a staff that casts spells has a figure only with an elemental spell on autocast
			return staffBase(n, 99) > 0 || spellBase(l.spell, 99) > 0;
		}
		return !(StyleCalc.RANGED.equals(cls) && l.boltEffect);
	}

	/**
	 * Whether the figures tell which pieces deal more with the weapon: not with the two ranged weapons that hit by the Strength
	 * level nor with the Holy water, which have formulas of their own (OSRS Wiki, a page each), not with a blowpipe whose darts
	 * are not known, and not with a whole set on whose effect is left out.
	 */
	static boolean weighed(Loadout l)
	{
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		return !Weapons.hitsByStrength(l.weaponName) && !n.startsWith("holy water") && (!n.contains("blowpipe") || l.dartKnown)
			&& !l.uncountedSet;
	}

	/**
	 * Whether they can also say how much a piece or a prayer adds: not with the Blue Moon set's melee attacks, which are an
	 * estimate ({@link #blueMoonAttack}), nor with that set and no spell on autocast, as it may be cast by hand.
	 */
	static boolean counted(Loadout l)
	{
		return weighed(l) && !(l.blueMoonSet && (l.spell == 0 || WornSets.blueMoonAttacks(l.spell) > 0));
	}

	/**
	 * Expected damage per tick, or -1 when it cannot be worked out.
	 *
	 * @param lenient also give a figure for a staff on autocast, with a nominal spell: good enough to compare the
	 *                same weapon with and without a few pieces of armour, never to compare two weapons
	 */
	static double perTick(Loadout l, Player p, Target t, boolean lenient)
	{
		String cls = combatClass(l);
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		if (cls == null || l.speed <= 0 || Weapons.cannotAttackUncharged(l.weaponName) || ArchiveItems.noFigure(n))
		{
			// no figure, not even a lenient one: the Obligator uncharged (ArchiveItems.noFigure)
			return -1;
		}
		if (t.wardenP2)
		{
			// every attack lands and the player's accuracy goes to the damage (OSRS Wiki, Tombs of Amascut/Strategies), by a
			// formula that is not published
			return -1;
		}
		String immune = t.immune == null ? "" : t.immune;
		if (immune.contains("p"))
		{
			if (!(StyleCalc.MELEE.equals(cls) && PICKAXE.equals(l.category)))
			{
				return 0;
			}
			if (WeaponKinds.pickaxeLevel(l.weaponName) == 0)
			{
				// a pickaxe whose Mining level is not known: what it deals to the Guardians is not either
				return -1;
			}
		}
		if (immune.contains("s"))
		{
			// a Tanglefoot: only Magic secateurs in melee hurt it, by a max hit of their own from the Farming level (the
			// calculator's since 741f2f2), which is not read here: they get no figure, anything else 0
			return StyleCalc.MELEE.equals(cls) && n.startsWith("magic secateurs") ? -1 : 0;
		}
		// the monsters only some weapons hurt: the leafy ones, the vampyres of tiers 2 and 3, the Doom of Mokhaiotl's
		// shield, the Fire Warrior of Lesarkus
		if (t.leafy && !leafBladed(l, cls) || t.vampyre > 0 && !Vampyres.harms(t.vampyre, l.weaponName, l.ammo, l.efaritay)
			|| immune.contains("b") && !demonbaneWeapon(l, cls) && !(StyleCalc.MAGIC.equals(cls) && unknownSpell(l, n))
			|| immune.contains("i") && !(StyleCalc.RANGED.equals(cls) && "Ice arrows".equalsIgnoreCase(l.ammoWorn)))
		{
			return 0;
		}
		// a weapon that cannot hurt it deals nothing at any level: only what is rolled needs them
		boolean levelNotKnown = t.levelsUnknown
			|| t.magicUnknown && (StyleCalc.MAGIC.equals(cls) || Weapons.has(l.weaponName, "twisted bow"));
		Scale scale = hitScale(l, p, t, cls);
		if (StyleCalc.RANGED.equals(cls))
		{
			if (t.noRangedFigure)
			{
				return -1;
			}
			return immune.contains("r") ? 0 : levelNotKnown ? -1 : ranged(l, p, t, scale);
		}
		if (StyleCalc.MAGIC.equals(cls))
		{
			// Fareed takes magic only from a water spell: a powered staff casts none; the Archive Guardian takes no
			// Ancient Magicks (OSRS Wiki, Archive Guardian: "It is immune to Ancient Magicks")
			boolean casts = staffBase(n, 99) == 0;
			boolean water = casts && "water".equals(SetEffects.autocastElement(l.spell));
			boolean ancient = casts && l.spell >= 31 && l.spell <= 46;
			return immune.contains("g") || immune.contains("w") && !water || immune.contains("a") && ancient ? 0
				: levelNotKnown || MonsterRules.magicNotKnown(t.npcId) ? -1 : magic(l, p, t, lenient, scale);
		}
		if (immune.contains("M") || (immune.contains("f") && !"Polearm".equals(l.category)))
		{
			return 0;
		}
		return levelNotKnown ? -1 : melee(l, p, t, scale);
	}

	/**
	 * The figure of one style of the weapon alone, per tick ({@link #perTick} with that style only): the attack style
	 * notice of a weapon whose styles differ in more than the damage type (the Obligator's Thrust and Smash, in speed and
	 * in the Thrust's rolls), so that the notice and the figures agree on every monster's rules.
	 */
	static double styleFigure(Loadout l, Player p, Target t, StyleData.Style style)
	{
		List<StyleData.Style> all = l.styles;
		l.styles = Collections.singletonList(style);
		try
		{
			return perTick(l, p, t, false);
		}
		finally
		{
			l.styles = all;
		}
	}

	/**
	 * {@link #styleFigure} with the other monsters the Obligator's Thrust reaches too ({@link ArchiveItems#obligatorReach}),
	 * each by its own rules: the Thrust's figure is the sum on all of them, the Smash's the one fought's alone ("only
	 * being able to hit one target", OSRS Wiki, Obligator).
	 */
	static double styleFigure(Loadout l, Player p, Target t, List<Target> alsoHit, StyleData.Style style)
	{
		double figure = styleFigure(l, p, t, style);
		if (!ArchiveItems.smash(style.name))
		{
			for (Target other : alsoHit)
			{
				figure += styleFigure(l, p, other, style);
			}
		}
		return figure;
	}

	/**
	 * A staff on a spell this class has no figure for (a demonbane spell among them): left to {@link #magic}, which gives
	 * it none, rather than counted as harmless.
	 */
	private static boolean unknownSpell(Loadout l, String lowerName)
	{
		return staffBase(lowerName, 99) == 0 && spellBase(l.spell, 99) == 0;
	}

	/** What hurts a leafy monster: the weapon or its ammunition ({@link WeaponKinds#hurtsLeafy}), or the spell Magic Dart. */
	static boolean leafBladed(Loadout l, String cls)
	{
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		return StyleCalc.MAGIC.equals(cls) ? staffBase(n, 99) == 0 && l.spell == MAGIC_DART
			: WeaponKinds.hurtsLeafy(l.weaponName, l.ammo);
	}

	/** The weapon category of the pickaxes in the bundled table. */
	static final String PICKAXE = "Pickaxe";

	/**
	 * How each hit that lands is scaled against a monster, in the calculator's order: first the player's own multipliers
	 * ({@link #before}, each rounded down: a vampyrebane weapon's, Efaritay's aid's), then the part of it the monster takes
	 * ({@link MonsterRules#share}), on the player's side of the raise of a hit of 0 that landed to 1 or on the monster's.
	 */
	static final class Scale
	{
		final int numerator;
		final int divisor;
		/** A hit of 1 or more stays at least 1. */
		final boolean keepsOne;
		/** The numerator and divisor are the player's hit's (before the raise to 1), not the monster's (after it). */
		final boolean playerSide;
		/** The player's own multipliers, numerator and divisor in turn, each rounded down, before anything else. */
		final int[] before;
		/** The least a hit that landed is raised to after the player's own multipliers: 1, 3 with Seeking arrows shot. */
		final int least;

		/** @param share the part of the hit taken, as {numerator, divisor} */
		Scale(int[] share, boolean keepsOne, boolean playerSide)
		{
			this(share[0], share[1], keepsOne, playerSide, new int[0], 1);
		}

		private Scale(int numerator, int divisor, boolean keepsOne, boolean playerSide, int[] before, int least)
		{
			this.numerator = numerator;
			this.divisor = divisor;
			this.keepsOne = keepsOne;
			this.playerSide = playerSide;
			this.before = before;
			this.least = least;
		}

		/**
		 * The same with a hit that landed raised to at least {@code least} instead of 1: Seeking arrows, whose hits that
		 * land deal at least 3 (the calculator raises them after the player's own multipliers, before the raise to 1 and
		 * the monster's side).
		 */
		Scale raisedTo(int least)
		{
			return new Scale(numerator, divisor, keepsOne, playerSide, before, Math.max(this.least, least));
		}

		/**
		 * The same with one more of the player's own multipliers, before the others (the Berserker necklace's on a TzHaar
		 * weapon, Ahrim's set's 30%: the calculator applies them before a vampyre's).
		 */
		Scale first(int numerator, int divisor)
		{
			int[] b = new int[before.length + 2];
			b[0] = numerator;
			b[1] = divisor;
			System.arraycopy(before, 0, b, 2, before.length);
			return new Scale(this.numerator, this.divisor, keepsOne, playerSide, b, least);
		}

		/** True when it changes no hit. */
		boolean plain()
		{
			return numerator == divisor && before.length == 0 && least == 1;
		}

		private long main(long hit)
		{
			return MonsterRules.share(hit, numerator, divisor, keepsOne);
		}

		/** A hit rolled that landed: the player's multipliers, the raise of a 0 to 1 (or to {@link #least}), the monster's side. */
		long landed(long rolled)
		{
			long h = rolled;
			for (int i = 0; i + 1 < before.length; i += 2)
			{
				h = h * before[i] / before[i + 1];
			}
			return playerSide ? Math.max(least, main(h)) : main(Math.max(least, h));
		}

		/** A hit made once the others are raised to 1 (a ruby bolt's effect, the Twinflame staff's second hit): the monster's side. */
		long monsters(long hit)
		{
			return playerSide ? hit : main(hit);
		}

		/** The monster's side alone, for a hit made after the player's own scaling and before the raise (a diamond bolt's effect). */
		Scale monsterPart()
		{
			return playerSide ? new Scale(1, 1, false, false, new int[0], least)
				: before.length == 0 ? this : new Scale(numerator, divisor, keepsOne, false, new int[0], least);
		}
	}

	/** A hit left as it is. */
	static final Scale NO_SCALE = new Scale(new int[]{1, 1}, false, false);
	/** Half of every hit, on the monster's side: the Corporeal Beast's, a vampyre's of tier 2 with Efaritay's aid. */
	static final Scale HALF = new Scale(new int[]{1, 2}, false, false);

	/**
	 * How each hit that lands is scaled against this monster: a pickaxe on a Guardian of the Chambers of Xeric ({@link
	 * MonsterRules#guardianShare}); the Tormented Demon's fire shield ({@link MonsterRules#fireShieldShare}) for anything but
	 * a demonbane weapon or an abyssal one in melee; a vampyre's rules ({@link #vampyreScale}). The divisions and
	 * multiplications of the others are the bundled table's (the calculator's: Tekton, the Glowing crystal, the Great Olm and
	 * the Ice demon take a part of some classes' hits, the Ice demon of all of them but a fire spell's or a demonbane
	 * weapon's; the Kraken and the Cave kraken a seventh of a ranged hit, at least 1; the Slagilith a third of any hit but a
	 * pickaxe's; the Nightmare's totems twice the hits of magic), and the ogres' (Zogre, Skogre, Slash Bash) a quarter, half
	 * of Crumble Undead's, all of a Comp ogre bow's with brutal arrows.
	 */
	static Scale hitScale(Loadout l, Player p, Target t, String cls)
	{
		if (t.immune != null && t.immune.contains("p"))
		{
			return StyleCalc.MELEE.equals(cls) && PICKAXE.equals(l.category)
				? new Scale(MonsterRules.guardianShare(p.mining, WeaponKinds.pickaxeLevel(l.weaponName)), false, true) : NO_SCALE;
		}
		if (t.fireShield)
		{
			// the demon has no other rule for the hit
			boolean spared = demonbaneWeapon(l, cls) || StyleCalc.MELEE.equals(cls) && WeaponKinds.abyssal(l.weaponName);
			return spared ? NO_SCALE : FIRE_SHIELD;
		}
		if (t.vampyre > 0)
		{
			// no vampyre has another rule for the hit
			return vampyreScale(l, t, cls);
		}
		int divisor = StyleCalc.MELEE.equals(cls) ? t.meleeDivisor : StyleCalc.RANGED.equals(cls) ? t.rangedDivisor
			: t.magicDivisor;
		int multiplier = Math.max(1, StyleCalc.MELEE.equals(cls) ? t.meleeMultiplier : StyleCalc.RANGED.equals(cls)
			? t.rangedMultiplier : t.magicMultiplier);
		if (divisor <= 1 && multiplier <= 1)
		{
			return NO_SCALE;
		}
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		if (divisor > 1 && t.divisionSparesFire)
		{
			boolean fire = StyleCalc.MAGIC.equals(cls) && staffBase(n, 99) == 0
				&& "fire".equals(SetEffects.autocastElement(l.spell));
			if (fire || demonbaneWeapon(l, cls))
			{
				divisor = 1;
			}
		}
		if (divisor > 1 && t.divisionSparesPickaxe && PICKAXE.equals(l.category))
		{
			divisor = 1;
		}
		if (divisor > 1 && t.ogreDivision)
		{
			// the ogres: a Crumble Undead spell is halved instead, a Comp ogre bow's brutal arrows not at all
			if (StyleCalc.MAGIC.equals(cls) && staffBase(n, 99) == 0 && l.spell == CRUMBLE_UNDEAD)
			{
				divisor = 2;
			}
			else if (StyleCalc.RANGED.equals(cls) && n.equals("comp ogre bow") && l.ammoWorn != null
				&& l.ammoWorn.toLowerCase(Locale.ROOT).contains(" brutal"))
			{
				divisor = 1;
			}
		}
		if (divisor <= 1 && multiplier <= 1)
		{
			return NO_SCALE;
		}
		return new Scale(new int[]{multiplier, Math.max(1, divisor)}, divisor > 1 && t.divisionKeepsOne, false);
	}

	/**
	 * What a vampyre's rules do to each hit ({@link Vampyres}): the weapon's own bonus and Efaritay's aid's, then the half a
	 * weapon that is not silver deals with the aid on tier 2. The OSRS Wiki does not say whether the two bonuses are added up
	 * or multiplied: here each multiplies the hit, rounded down. A spell has nothing of the weapon's own bonus (OSRS Wiki,
	 * Ivandis flail and Blisterwood flail).
	 */
	static Scale vampyreScale(Loadout l, Target t, String cls)
	{
		int own = StyleCalc.MAGIC.equals(cls) ? 0 : Vampyres.damageBonus(t.vampyre, l.weaponName, l.ammo);
		int aid = l.efaritay ? Vampyres.aidDamageBonus(t.vampyre, l.weaponName, l.ammo) : 0;
		Scale scale = Vampyres.halved(t.vampyre, l.weaponName, l.ammo, l.efaritay) ? HALF : NO_SCALE;
		scale = own > 0 ? scale.first(100 + own, 100) : scale;
		return aid > 0 ? scale.first(100 + aid, 100) : scale;
	}

	/** What {@link #vampyreAccuracy} is over: whole numbers, so that 15% more of 11,000 is 12,650 and not a point less. */
	private static final int VAMPYRE_WHOLE = 10_000;

	/**
	 * What a vampyre's rules multiply the accuracy of an attack that is not a spell by, for the weapon and Efaritay's aid, in
	 * ten-thousandths: all of them ({@link #VAMPYRE_WHOLE}) for any other monster.
	 */
	static int vampyreAccuracy(Loadout l, Target t)
	{
		if (t.vampyre == 0)
		{
			return VAMPYRE_WHOLE;
		}
		int aid = l.efaritay ? Vampyres.aidAccuracyBonus(l.weaponName, l.ammo) : 0;
		return (100 + Vampyres.accuracyBonus(l.weaponName)) * (100 + aid);
	}

	/**
	 * Whether the monster is the Corporeal Beast and takes half of the attack's hits ({@link
	 * MonsterRules#corporealBeastHalves}): taken after a hit of 0 that landed is raised to 1, each rounded down on its own.
	 */
	static boolean corpHalves(Target t, String type, boolean corpbane)
	{
		return MonsterRules.corporealBeast(t.name) && MonsterRules.corporealBeastHalves(type, corpbane);
	}

	/**
	 * What the monster does to a hit over a limit, as {over, least, most} ({@link MonsterRules#afterRollingAgain}): Zulrah,
	 * the Fragment of Seren and Verzik's first phase roll it again; on the Hueycoatl's tail it deals the cap. Null for the
	 * others.
	 */
	static int[] hitLimit(Loadout l, Target t, String cls)
	{
		if (t.hueycoatlTail)
		{
			int most = MonsterRules.hueycoatlTail(StyleCalc.CRUSH.equals(highestBonus(l)));
			return new int[]{most, most, most};
		}
		return t.verzikP1 ? MonsterRules.verzikFirstPhase(cls) : MonsterRules.rollsAgain(t.name);
	}

	/** What each hit that misses deals: nothing, but on the Hueycoatl's tail ({@link MonsterRules#hueycoatlTailMissed}). */
	private static int missed(Loadout l, Target t)
	{
		return t.hueycoatlTail ? MonsterRules.hueycoatlTailMissed(StyleCalc.CRUSH.equals(highestBonus(l))) : 0;
	}

	/** A demonbane weapon of the class (the demonbane spells are not modelled here). */
	static boolean demonbaneWeapon(Loadout l, String cls)
	{
		return !StyleCalc.MAGIC.equals(cls) && WeaponKinds.demonbane(l.weaponName) > 0;
	}

	/** Mean damage of a hit rolled evenly from min to max that landed, after the monster's flat armour. */
	static double landed(long min, long max, Target t)
	{
		return landed(min, max, t, NO_SCALE);
	}

	/** The same, with each hit first scaled as {@link #hitScale} says. */
	static double landed(long min, long max, Target t, Scale scale)
	{
		return landed(min, max, t, scale, null);
	}

	/** The same, with what the monster does to a hit over its {@code limit} ({@link #hitLimit}), null for none. */
	static double landed(long min, long max, Target t, Scale scale, int[] limit)
	{
		boolean plain = scale.plain();
		if (plain && limit == null && t.flatArmour == 0)
		{
			return StyleCalc.averageBetween(min, max);
		}
		if (max < min)
		{
			return 0;
		}
		double sum = 0;
		for (long rolled = min; rolled <= max; rolled++)
		{
			// the calculator raises a hit of 0 that landed to 1: after the player's own scaling, before the monster's
			long h = plain ? Math.max(1, rolled) : scale.landed(rolled);
			sum += takes(h, t, limit);
		}
		return sum / (max - min + 1);
	}

	/**
	 * Mean damage of a hit rolled evenly from min to max that landed and was tripled, as the keris's hit in 51, after
	 * the monster's own rules: the calculator triples the hit (raised to 1 and scaled) before them.
	 */
	static double tripled(long min, long max, Target t, Scale scale, int[] limit)
	{
		if (max < min)
		{
			return 0;
		}
		double sum = 0;
		for (long rolled = min; rolled <= max; rolled++)
		{
			long h = scale.plain() ? Math.max(1, rolled) : scale.landed(rolled);
			sum += takes(3 * h, t, limit);
		}
		return sum / (max - min + 1);
	}

	/**
	 * What a hit deals once the monster's own rules have taken it: the {@code limit} ({@link #hitLimit}, null for none), and
	 * the flat armour last, which takes a hit down to 0 and no further (a negative one adds to it). No monster has both. The
	 * hit has been scaled already (its raise to 1 included, for a hit the player made).
	 */
	static double takes(long hit, Target t, int[] limit)
	{
		return Math.max(0, MonsterRules.afterRollingAgain(hit, limit) - t.flatArmour);
	}

	/**
	 * What a hit of exactly {@code hit} deals once it has landed: raised to 1, scaled as {@link #hitScale} says and taken
	 * down by the monster's flat armour. For the monsters every attack of a class lands at the max hit on.
	 */
	static double atMax(long hit, Target t, Scale scale)
	{
		return landed(hit, hit, t, scale);
	}

	/** {@link #atMax} as chances, while {@link #attack} listens; null while it does not. */
	private static double[] atMaxDamage(long hit, Target t, Scale scale)
	{
		return listening() ? landedDamage(hit, hit, t, scale) : null;
	}

	/** How much more {@code b} deals than {@code a}, in percent; NaN when either is unknown. */
	static double gain(double a, double b)
	{
		return a <= 0 || b < 0 ? Double.NaN : (b / a - 1) * 100;
	}

	/**
	 * How much more the gear worn deals to the target with the best attack prayer the player has for the weapon's
	 * class than with the prayers on now, in percent; NaN when there is no figure ({@link #counted}). Against a target
	 * whose defence is low for the class the accuracy is near the top already and the prayer adds little (Augury's +25%
	 * accuracy and +4% damage can come to a couple of percent); against a high one it adds much more.
	 */
	static double prayerGain(Loadout l, Player p, Target t)
	{
		String cls = combatClass(l);
		if (cls == null || !counted(l))
		{
			return Double.NaN;
		}
		return gain(perTick(l, p, t, true), perTick(l, withBestPrayer(p, cls), t, true));
	}

	/**
	 * Dinh's bulwark's special attack, Shield Bash, on one monster (OSRS Wiki, Dinh's bulwark, "Special attack"): an
	 * attack of the Pummel style, crush, rolled with 20% more accuracy against the monster's crush defence, at the
	 * bulwark's usual max hit. Returns {mean damage of one hit, max hit}, after what the monster does to any crush attack,
	 * or null when the weapon is not a bulwark or the monster takes nothing from it. The monster attacked takes two of
	 * these hits and every other monster hit one ({@link #BULWARK_SPEC_TARGETS}); the calculator has no figure for this
	 * special attack (its UNIMPLEMENTED_SPECS lists it).
	 */
	static double[] bulwarkSpec(Loadout l, Player p, Target t)
	{
		if (!isBulwark(l.weaponName) || perTick(l, p, t, false) <= 0)
		{
			return null;
		}
		StyleCalc.Input in = new StyleCalc.Input();
		in.attackLevel = p.attack;
		in.strengthLevel = p.strength;
		in.prayerAttack = p.prayerAttack;
		in.prayerStrength = p.prayerStrength;
		in.stab = l.stab;
		in.slash = l.slash;
		in.crush = l.crush;
		in.strength = l.strength + bulwarkStrength(l);
		in.defenceLevel = t.defenceLevel;
		in.defenceStab = t.stab;
		in.defenceSlash = t.slash;
		in.defenceCrush = t.crush;
		in.alwaysHit = t.everyAttackLands || t.meleeLands;
		in.defencelessShare = t.defencelessShare;
		in.toa = t.toa;
		in.defenceRollInvocation = t.toaInvocation;
		in.voidMelee = l.voidMelee > 0;
		in.inquisitor = l.inquisitor;
		int[] bonus = headOrNeck(l, t, StyleCalc.MELEE);
		in.bonusNumerator = bonus[0];
		in.bonusDenominator = bonus[1];
		// "20% increased accuracy": the attack roll times 6/5, rounded down
		in.accuracyNumerator = 6;
		in.accuracyDenominator = 5;
		double[] cm = StyleCalc.chanceAndMax(in, StyleCalc.CRUSH, "Accurate");
		long max = (long) cm[1];
		Scale scale = corpHalves(t, StyleCalc.CRUSH, false) ? HALF : hitScale(l, p, t, StyleCalc.MELEE);
		if (t.oneHit)
		{
			// a hit kills it, and is counted as its hitpoints
			double all = monsterSide(t.hitpoints, t, scale, null);
			return new double[]{all, all};
		}
		int[] limit = hitLimit(l, t, StyleCalc.MELEE);
		// the most it may deal: over the monster's limit, the most of what it is rolled again to
		double most = limit == null || max <= limit[0] ? atMax(max, t, scale) : takes(limit[2], t, null);
		if (t.alwaysMaxMelee || MonsterRules.takesMaxHit(t.npcId, StyleCalc.CRUSH, false)
			|| t.araxyteMax && MonsterRules.araxyteTakesMaxHit(l.weaponName, StyleCalc.CRUSH, false, highestBonus(l)))
		{
			return new double[]{most, most};
		}
		return new double[]{cm[0] * landed(leastHit(t, 0, max), max, t, scale, limit) + (1 - cm[0]) * missed(l, t), most};
	}

	/** Shield Bash hits up to this many monsters in a multicombat area, within 5 tiles of the player (11 by 11). */
	static final int BULWARK_SPEC_TARGETS = 10;
	/** How far from the player Shield Bash reaches, in tiles. */
	static final int BULWARK_SPEC_REACH = 5;
	/** Its cost, in tenths of a percent of special attack energy (the game's varp): 50%. */
	static final int BULWARK_SPEC_COST = 500;

	private static double melee(Loadout l, Player p, Target t, Scale perHit)
	{
		StyleCalc.Input in = new StyleCalc.Input();
		in.attackLevel = p.attack;
		in.strengthLevel = p.strength;
		in.prayerAttack = p.prayerAttack;
		in.prayerStrength = p.prayerStrength;
		in.stab = l.stab;
		in.slash = l.slash;
		in.crush = l.crush;
		in.strength = l.strength + bulwarkStrength(l);
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		if (n.startsWith("keris partisan of amascut") && !t.toa)
		{
			// outside the Tombs of Amascut its bonuses are an ordinary keris partisan's: 58 stab and 45 strength, not 108 and
			// 67 (OSRS Wiki, Keris partisan of amascut)
			in.stab -= 50;
			in.strength -= 22;
		}
		in.inquisitor = l.inquisitor;
		in.fang = Weapons.isFang(l.weaponName);
		boolean corpbane = WeaponKinds.corpbane(l.weaponName);
		in.defenceLevel = t.defenceLevel;
		in.defenceStab = t.stab;
		in.defenceSlash = t.slash;
		in.defenceCrush = t.crush;
		in.alwaysHit = t.everyAttackLands || t.meleeLands;
		// the Tormented Demon: a share of the attacks meets it without defence and lands
		in.defencelessShare = t.defencelessShare;
		int[] bonus = headOrNeck(l, t, StyleCalc.MELEE);
		in.bonusNumerator = bonus[0];
		in.bonusDenominator = bonus[1];
		// weapons with a rule of their own (OSRS Wiki): what they add depends on what the monster is
		double keris = 1;
		if (t.demon && WeaponKinds.demonbane(l.weaponName) > 0)
		{
			in.demonbane = WeaponKinds.demonbane(l.weaponName);
			in.demonbaneVulnerability = t.demonbane;
		}
		else if (n.contains("dragon hunter lance") && t.dragon)
		{
			in.weaponAccuracy = in.weaponDamage = 1.2;
		}
		else if (n.contains("keris") && t.kalphite)
		{
			// in whole numbers, as the calculator rounds them: 115/100 of a max hit of 100 is 115, not 114
			in.damageNumerator = n.contains("amascut") ? 115 : 133;
			in.damageDenominator = 100;
			in.accuracyNumerator = n.contains("breaching") ? 133 : 1;
			in.accuracyDenominator = n.contains("breaching") ? 100 : 1;
			keris = 53 / 51.0; // one hit in 51 deals three times as much
		}
		else if (n.contains("leaf-bladed battleaxe") && t.leafy)
		{
			in.weaponDamage = 47 / 40.0;
		}
		else if (n.contains("colossal blade"))
		{
			in.maxAdd = Math.min(10, 2 * t.size);
		}
		else if (Weapons.isRatBone(n))
		{
			in.maxAdd = Weapons.RAT_BONE;
		}
		else if ((n.contains("viggora") || n.contains("ursine")) && t.inWilderness && !Weapons.uncharged(l.weaponName))
		{
			// only with revenant ether in it (the calculator's isRevWeaponBuffApplicable: version Charged)
			in.weaponAccuracy = in.weaponDamage = 1.5;
		}
		in.accuracyNumerator *= vampyreAccuracy(l, t);
		in.accuracyDenominator *= VAMPYRE_WHOLE;
		if (n.contains("keris partisan of the sun") && sunKerisRule(t))
		{
			// in the Tombs of Amascut, below a quarter of the monster's hitpoints: a quarter more accuracy, after the
			// keris's own rule on a kalphite (OSRS Wiki, Keris partisan of the sun; the calculator's order)
			in.weaponAccuracy *= 1.25;
		}
		if (l.voidMelee > 0)
		{
			// the set raises the effective Attack and Strength levels by a tenth
			in.voidMelee = true;
		}
		// an obsidian weapon: the obsidian armour adds a tenth of the accuracy and max hit, the Berserker necklace a fifth
		// (OSRS Wiki, Obsidian armour and Berserker necklace), to each hit as the calculator does
		boolean tzhaar = WeaponKinds.obsidian(l.weaponName);
		in.obsidian = tzhaar && l.obsidianSet;
		boolean berserker = tzhaar && l.berserkerNecklace;
		// the Tombs of Amascut: the raid level's defence roll and the fang's double roll the raid's way
		in.toa = t.toa;
		in.defenceRollInvocation = t.toaInvocation;
		// the Scythe of vitur hits a large monster up to three times: full, half and a quarter, each rolled on its own
		int hits = !n.contains("scythe of vitur") || MonsterRules.firstHitOnly(t.npcId) ? 1 : t.size >= 3 ? 3 : t.size == 2 ? 2 : 1;
		int[] limit = hitLimit(l, t, StyleCalc.MELEE);
		int missed = missed(l, t);
		// two hits, up to half the max each, rolled on their own
		boolean twoHits = WeaponKinds.twoHits(l.weaponName);
		// the Dual macuahuitl: two hits, up to half the max each; the second only when the first lands (OSRS Wiki, Dual
		// macuahuitl and Multi-hit weapons)
		boolean dualMacuahuitl = n.startsWith("dual macuahuitl");
		String highest = highestBonus(l);
		// the Scythe on Xarpus and Verzik's second phase: one attack every 16/3 ticks, as the fight is played
		double weaponSpeed = t.scytheSpeed > 0 && n.contains("scythe of vitur") ? t.scytheSpeed : l.speed;
		// the Obligator: its Thrust rolls the damage more than once, larger monsters take more of it; its Smash is faster
		boolean obligator = ArchiveItems.isObligator(n);
		// the best damage per tick so far (the styles of one weapon can differ in speed: the Obligator's)
		double best = -1;
		for (StyleData.Style s : l.styles)
		{
			if (!StyleCalc.melee(s.type))
			{
				continue;
			}
			boolean thrust = obligator && !ArchiveItems.smash(s.name);
			double speed = obligator && !thrust ? ArchiveItems.OBLIGATOR_SMASH_SPEED : weaponSpeed;
			double[] cm = StyleCalc.chanceAndMax(in, s.type, s.stance);
			long max = (long) cm[1];
			boolean araxyte = t.araxyteMax && MonsterRules.araxyteTakesMaxHit(l.weaponName, s.type, false, highest);
			boolean atMax = t.alwaysMaxMelee || MonsterRules.takesMaxHit(t.npcId, s.type, false);
			if (dualMacuahuitl && l.bloodMoonSet)
			{
				speed -= WornSets.bloodMoonTicks(t.oneHit || araxyte || atMax ? 1 : cm[0]);
			}
			// Osmumten's fang deals 15% to 85% of its max hit with every style (its double roll is for stab only)
			long min = in.fang ? max * 3 / 20 : 0;
			long top = max - min;
			long least = leastHit(t, min, top);
			Scale scale = corpHalves(t, s.type, corpbane) ? HALF : perHit;
			if (t.oneHit)
			{
				// a hit kills it: every attack that can deal anything deals its hitpoints, then the monster's own rules take
				// it (the calculator returns before every other rule of the weapon)
				best = better(best, (top > 0 ? monsterSide(t.hitpoints, t, scale, null) : 0) / speed, null, speed);
				continue;
			}
			if (t.demonbaneKills && demonbaneWeapon(l, StyleCalc.MELEE))
			{
				// a demonbane weapon's hit that lands kills it
				best = better(best, cm[0] * monsterSide(t.hitpoints, t, scale, null) / speed, null, speed);
				continue;
			}
			if (araxyte)
			{
				// every attack lands at the max hit, a single hit whatever the weapon (the calculator returns before the
				// Scythe's other hits, the two-hit weapons' split and Dharok's set)
				best = better(best, atMax(top, t, scale) / speed, l.dharokSet ? null : atMaxDamage(top, t, scale), speed);
				continue;
			}
			if (berserker)
			{
				// each hit a fifth more, rounded down, before a hit of 0 becomes 1
				scale = scale.first(6, 5);
			}
			if (atMax)
			{
				// every attack lands at the max hit of all its hits together, then the monster's own rules take it
				long all = MonsterRules.firstHitOnly(t.npcId) && (dualMacuahuitl || twoHits) ? top / 2 : top;
				if (l.dharokSet)
				{
					all = all * (10000 + (long) Math.max(0, p.hitpointsMax - p.hitpoints) * p.hitpointsMax) / 10000;
				}
				for (int h = 1; h < hits; h++)
				{
					all += max >> h;
				}
				// the Obligator's Thrust: the larger monster's share more on that hit
				Scale whole = thrust ? obligatorSized(scale, t) : scale;
				best = better(best, atMax(all, t, whole) / speed, l.dharokSet ? null : atMaxDamage(all, t, whole), speed);
				continue;
			}
			if (thrust)
			{
				// the best of its damage rolls, each the larger monster's share more, after one roll of accuracy
				int rolls = ArchiveItems.obligatorRolls(t.stab, t.slash, t.crush);
				Scale sized = obligatorSized(scale, t);
				double value = cm[0] * bestOfRolls(least, top, rolls, t, sized, limit) + (1 - cm[0]) * missed;
				double[] damage = value / speed > best && listening() && limit == null
					? KillTime.withChance(cm[0], bestOfRollsDamage(least, top, rolls, t, sized)) : null;
				best = better(best, value / speed, damage, speed);
				continue;
			}
			double average;
			if (dualMacuahuitl || twoHits)
			{
				long half = max / 2;
				average = landed(leastHit(t, 0, half), half, t, scale, limit) + (dualMacuahuitl ? cm[0] : 1)
					* landed(leastHit(t, 0, max - half), max - half, t, scale, limit);
			}
			else
			{
				average = landed(least, top, t, scale, limit);
			}
			if (l.dharokSet)
			{
				// Dharok's set: 1% more for each hitpoint lost, scaled by the Hitpoints level over 100. Each hit
				// is scaled and rounded down on its own, as in the game, not the max hit alone
				long dharok = 10000 + (long) Math.max(0, p.hitpointsMax - p.hitpoints) * p.hitpointsMax;
				double sum = 0;
				for (long h = least; h <= top; h++)
				{
					long scaled = h * dharok / 10000;
					sum += landed(scaled, scaled, t, scale, limit);
				}
				average = sum / (top - least + 1);
			}
			for (int h = 1; h < hits; h++)
			{
				average += landed(leastHit(t, 0, max >> h), max >> h, t, scale, limit);
			}
			// the hits rolled: the Dual macuahuitl's second only when the first lands
			double misses = (dualMacuahuitl ? 1 + cm[0] : twoHits ? 2 : hits) * (1 - cm[0]) * missed;
			// the keris's hit in 51 is tripled before the monster's own rules take it (the calculator's order): a flat
			// armour comes off the tripled hit once, not three times (the Locust riders' -2 adds 2, not 6)
			double value = keris > 1 && (t.flatArmour != 0 || limit != null)
				? cm[0] * (average * 50 / 51.0 + tripled(least, top, t, scale, limit) / 51.0) + misses
				: cm[0] * average * keris + misses;
			// the damage as chances, while ticksToKill listens: not with the rules that make a hit random beyond its roll
			double[] damage = value / speed > best && listening() && keris == 1 && limit == null && !l.dharokSet
				? meleeDamage(cm[0], least, top, max, hits, twoHits, dualMacuahuitl, t, scale) : null;
			best = better(best, value / speed, damage, speed);
		}
		return best < 0 ? -1 : best;
	}

	/**
	 * The least a hit that lands deals, one rolled from {@code least} to {@code most}: half of it on the Respiratory systems,
	 * 3 less on an Undead binder.
	 */
	private static long leastHit(Target t, long least, long most)
	{
		return Math.max(least, t.leastHalfMax ? MonsterRules.halfOf(most) : MonsterRules.leastHit(t.npcId, most));
	}

	/**
	 * A hit's scaling with the Obligator's Thrust's 20% or 40% more on a large monster first, rounded down: by the tiles of
	 * it in the Thrust's reach where they are fewer than its size ({@link Target#thrustTiles}).
	 */
	static Scale obligatorSized(Scale scale, Target t)
	{
		int[] size = ArchiveItems.obligatorSize(t.thrustTiles > 0 ? Math.min(t.size, t.thrustTiles) : t.size);
		return size[0] == size[1] ? scale : scale.first(size[0], size[1]);
	}

	/**
	 * The chance the best of {@code rolls} rolls, each evenly from 0 to {@code max}, is {@code k} (the Obligator's Thrust):
	 * ((k + 1)^rolls - k^rolls) / (max + 1)^rolls.
	 */
	static double bestRollChance(long k, long max, int rolls)
	{
		double all = Math.pow(max + 1, rolls);
		return (Math.pow(k + 1, rolls) - Math.pow(k, rolls)) / all;
	}

	/**
	 * Mean damage of the Obligator's Thrust once it has landed: the best of {@code rolls} damage rolls from {@code least} to
	 * {@code max}, that roll scaled as {@code scale} says (the larger monster's 20% or 40% first, each roll rounded down),
	 * raised to 1, and then taken by the monster's own rules, its flat armour once (off the final hit, once). One roll
	 * of accuracy for all the damage rolls: a premise the game's posts do not state.
	 */
	static double bestOfRolls(long least, long max, int rolls, Target t, Scale scale, int[] limit)
	{
		double sum = 0;
		for (long k = least; k <= max; k++)
		{
			sum += bestRollChance(k - least, max - least, rolls) * landed(k, k, t, scale, limit);
		}
		return sum;
	}

	/** {@link #bestOfRolls} as chances, the damage of a landed Thrust on a monster with no {@link #hitLimit}. */
	static double[] bestOfRollsDamage(long least, long max, int rolls, Target t, Scale scale)
	{
		int top = 0;
		for (long k = least; k <= max; k++)
		{
			top = Math.max(top, dealt(k, t, scale));
		}
		double[] p = new double[top + 1];
		for (long k = least; k <= max; k++)
		{
			p[dealt(k, t, scale)] += bestRollChance(k - least, max - least, rolls);
		}
		return p;
	}

	/** A spell of the standard spellbook by its autocast number: the strikes, bolts, blasts, waves and surges. */
	static boolean standardSpell(int spell)
	{
		return spell >= 1 && spell <= 16 || spell >= 48 && spell <= 51;
	}

	/** The Keris partisan of the sun's rule: a monster of the Tombs of Amascut below a quarter of its hitpoints. */
	static boolean sunKerisRule(Target t)
	{
		return t.toa && t.hitpointsNow > 0 && t.hitpointsNow < t.hitpoints / 4;
	}

	/** Dizana's quiver charged worn and the weapon shooting what it holds ({@link WornBonuses#quiverCounts}). */
	static boolean quiverApplies(Loadout l)
	{
		return l.dizanaQuiver && WornBonuses.quiverCounts(l.ammo);
	}

	/** The least a hit of Seeking arrows deals when it lands. */
	static final int SEEKING_LEAST = 3;
	/** The least a ranged hit deals in the abyssal pathfinder's light: the max hit divided by this. */
	static final int PATHFINDER_LEAST = 5;

	/**
	 * True when the weapon shoots Seeking arrows ("Seeking bronze arrow" to "Seeking dragon arrow" and Seeking broad arrows):
	 * a hit that lands and would deal less than 3 deals 3 (OSRS Wiki, Arrows). The loadout's ammunition is only ever what the
	 * weapon shoots.
	 */
	static boolean seekingArrows(Loadout l)
	{
		return l.ammo != null && l.ammo.startsWith("Seeking ");
	}

	private static double ranged(Loadout l, Player p, Target t, Scale perHit)
	{
		String c = l.category;
		int defence = "Bow".equals(c) ? t.standard : "Thrown".equals(c) ? t.light : t.heavy;
		// in the Tombs of Amascut the roll grows with the raid level, after the drains (the calculator's order)
		long defenceRoll = ToaScaling.defenceRoll((long) (t.defenceLevel + 9) * (defence + 64), t.toaInvocation);
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		boolean tbow = n.contains("twisted bow");
		int[] bonus = headOrNeck(l, t, StyleCalc.RANGED);
		boolean crystalBow = WornSets.crystalBow(l.weaponName);
		boolean hunter = n.contains("dragon hunter crossbow") && t.dragon;
		int demonbane = t.demon ? WeaponKinds.demonbane(l.weaponName) : 0;
		boolean revenant = (n.contains("craw's bow") || n.contains("webweaver")) && t.inWilderness && !Weapons.uncharged(l.weaponName);
		boolean tonalztics = n.contains("tonalztics");
		// two hits, each rolled on its own: the charged Tonalztics of Ralos (uncharged it hits once) and the Dark bow's two
		// arrows (the calculator's)
		int shots = (tonalztics && !Weapons.uncharged(l.weaponName) || n.startsWith("dark bow"))
			&& !MonsterRules.firstHitOnly(t.npcId) ? 2 : 1;
		// the ogre bows: their max hit is the ranged level and 10 with the ammunition's strength alone, nothing else
		boolean ogreBow = n.equals("ogre bow") || n.equals("comp ogre bow");
		boolean ratBone = Weapons.isRatBone(n);
		// with an imbued Slayer helmet on a task (the only 115%: the amulets give 7/6 and 120%) the damage of these weapons
		// adds to its bonus instead of multiplying after it, in ten-thousandths, and so does the accuracy of the Dragon
		// hunter crossbow (OSRS Wiki, Dragon hunter crossbow and Scorching bow; on the revenant bows its pages disagree)
		boolean withHelmet = bonus[0] == 115;
		long helmet = 11500 + (hunter ? 2500 : 0) + demonbane * t.demonbane + (revenant ? 5000 : 0);
		// Dizana's quiver on the arrows and bolts shot (the calculator adds it to the gear's bonuses)
		boolean quiver = quiverApplies(l);
		int rangedAttack = l.ranged + (quiver ? QUIVER_ACCURACY : 0);
		int rangedStrength = l.rangedStrength + (quiver ? QUIVER_STRENGTH : 0);
		double best = -1;
		for (int accurate = 0; accurate <= 1; accurate++)
		{
			long effective = (long) p.ranged * p.prayerRanged / 100 + 8 + (accurate == 1 ? 3 : 0);
			long effectiveStrength = (long) p.ranged * p.prayerRangedStrength / 100 + 8 + (accurate == 1 ? 3 : 0);
			if (l.voidRanged > 0)
			{
				// the set raises the effective levels, rounded down, before the gear's bonus: Elite Void an eighth of the strength
				effective = effective * 11 / 10;
				effectiveStrength = l.voidRanged == 2 ? effectiveStrength * 9 / 8 : effectiveStrength * 11 / 10;
			}
			long roll = effective * (rangedAttack + 64);
			long max = (effectiveStrength * (rangedStrength + 64) + 320) / 640;
			if (crystalBow)
			{
				roll = roll * (20 + l.crystal) / 20;
				max = max * (40 + l.crystal) / 40;
			}
			roll = roll * (bonus[0] + (withHelmet && hunter ? 30 : 0)) / bonus[1];
			max = withHelmet ? max * helmet / 10000 : max * bonus[0] / bonus[1];
			if (hunter && !withHelmet)
			{
				roll = roll * 13 / 10;
				max = max * 5 / 4;
			}
			roll = WeaponKinds.withDemonbane(roll, demonbane, t.demonbane);
			max = withHelmet ? max : WeaponKinds.withDemonbane(max, demonbane, t.demonbane);
			if (revenant)
			{
				roll = roll * 3 / 2;
				max = withHelmet ? max : max * 3 / 2;
			}
			if (tonalztics)
			{
				// each hit rolled up to the max less a quarter of it, rounded down (the calculator's since 013ff38,
				// 2026-10-23: a max of 50 rolls up to 38, not the 37 of three quarters)
				max = max - max / 4;
			}
			if (tbow)
			{
				roll = roll * TwistedBow.accuracyPercent(t.tbowMagic, t.xerician) / 100;
				max = max * TwistedBow.damagePercent(t.tbowMagic, t.xerician) / 100;
			}
			roll = roll * vampyreAccuracy(l, t) / VAMPYRE_WHOLE;
			if (ogreBow)
			{
				// the calculator's: the boosted level and 10, no prayer, no stance, no helmet, the ammunition's strength alone
				max = (((long) p.ranged + 10) * (l.ammoRangedStrength + 64) + 320) / 640;
			}
			if (ratBone)
			{
				max += Weapons.RAT_BONE;
			}
			int speed = accurate == 1 ? l.speed : Math.max(1, l.speed - 1); // Rapid attacks one tick sooner
			if (t.oneHit)
			{
				// a hit kills it: every shot deals its hitpoints, no bolt's effect or second hit counted (the calculator's)
				best = better(best, (max > 0 ? monsterSide(t.hitpoints, t, perHit, null) : 0) / speed, null, speed);
				continue;
			}
			if (t.araxyteMax && MonsterRules.araxyteTakesMaxHit(l.weaponName, StyleCalc.RANGED, "Crossbow".equals(c),
				WornBonuses.highestAttackBonus(l.stab, l.slash, l.crush, rangedAttack, l.magic)))
			{
				// every shot lands at its max hit, with no bolt's effect (the calculator returns before them)
				best = better(best, (atMax(max, t, perHit) + secondHit(l, max, max, t, perHit, null)) / speed,
					l.karilsSet ? null : atMaxDamage(max, t, perHit), speed);
				continue;
			}
			boolean bolts = l.bolt != 0 && "Crossbow".equals(c);
			boolean zaryte = n.contains("zaryte crossbow");
			if (t.alwaysMaxRanged || MonsterRules.takesMaxHit(t.npcId, StyleCalc.RANGED, "Thrown".equals(c))
				|| MonsterRules.takesMaxHitAtHighest(t.npcId, StyleCalc.RANGED,
				WornBonuses.highestAttackBonus(l.stab, l.slash, l.crush, rangedAttack, l.magic)))
			{
				// every attack lands at the highest hit it can deal, a bolt's effect included
				long top = shots * max;
				if (bolts && l.bolt == DIAMOND)
				{
					top = Math.max(top, max * (zaryte ? 126 : 115) / 100);
				}
				else if (bolts && l.bolt == RUBY && p.hitpoints >= 10)
				{
					top = Math.max(top, rubyHit(zaryte, t));
				}
				else if (bolts && l.bolt == ONYX && !t.undead)
				{
					top = Math.max(top, max * (zaryte ? 132 : 120) / 100);
				}
				// (a ruby bolt's effect goes down with the monster's health: where it is the higher hit at full health, the time
				// from there is not put as chances)
				boolean ruby = bolts && l.bolt == RUBY && t.hitpoints * (zaryte ? 22L : 20L) / 100 > shots * max;
				best = better(best, (atMax(top, t, perHit) + secondHit(l, top, top, t, perHit, null)) / speed,
					ruby || l.karilsSet ? null : atMaxDamage(top, t, perHit), speed);
				continue;
			}
			// the Corporeal Beast halves the shot and a diamond bolt's effect here, a ruby bolt's before its cap (rubyHit)
			Scale scale = corpHalves(t, StyleCalc.RANGED, false) ? HALF : perHit;
			if (seekingArrows(l))
			{
				scale = scale.raisedTo(SEEKING_LEAST);
			}
			if (t.pathfinder)
			{
				// "ensuring you hit for at least 20% of your max": a lower hit is raised to it, as Seeking arrows raise theirs
				scale = scale.raisedTo((int) (max / PATHFINDER_LEAST));
			}
			int[] limit = hitLimit(l, t, StyleCalc.RANGED);
			double chance = t.everyAttackLands || t.pathfinder ? 1 : withDefenceless(t, HitChance.standard(roll, defenceRoll));
			if (t.demonbaneKills && demonbaneWeapon(l, StyleCalc.RANGED))
			{
				// a demonbane weapon's shot that lands kills it, no bolt's effect or second hit counted (the calculator's)
				best = better(best, chance * monsterSide(t.hitpoints, t, scale, null) / speed, null, speed);
				continue;
			}
			long least = leastHit(t, 0, max);
			double shot = (chance * landed(least, max, t, scale, limit) + (1 - chance) * missed(l, t)) * shots
				+ chance * secondHit(l, least, max, t, scale, limit);
			if (bolts)
			{
				shot = withBolt(l.bolt, zaryte, ArchiveItems.ascensionCrossbows(l.weaponName), p, t, max, shot, scale,
					perHit, limit, chance);
			}
			// the damage as chances, while ticksToKill listens: each shot rolled on its own; not with a bolt's effect or
			// Karil's second hit
			double[] damage = shot / speed > best && listening() && !bolts && limit == null && !l.karilsSet
				? shots(chance, landedDamage(least, max, t, scale), shots) : null;
			best = better(best, shot / speed, damage, speed);
		}
		return best;
	}

	/**
	 * What Karil's set, if it is worn, adds to a hit rolled evenly from min to max that landed: its second hit goes by what
	 * the first one dealt ({@link WornSets#karilsSecondHit}).
	 */
	private static double secondHit(Loadout l, long min, long max, Target t, Scale scale, int[] limit)
	{
		if (!l.karilsSet || MonsterRules.firstHitOnly(t.npcId) || max < min)
		{
			return 0;
		}
		double sum = 0;
		for (long rolled = min; rolled <= max; rolled++)
		{
			sum += WornSets.karilsSecondHit(Math.round(landed(rolled, rolled, t, scale, limit)));
		}
		return sum / (max - min + 1);
	}

	/**
	 * A ruby bolt's effect: 20% of the monster's health now (22% with a Zaryte crossbow), at most 100 (110), or 60 (66) on
	 * the Gemstone Crab, whose health never runs out. The Corporeal Beast takes half of it "before the cap of 100 damage is
	 * calculated" (OSRS Wiki, Corporeal Beast/Strategies).
	 */
	static long rubyHit(boolean zaryte, Target t)
	{
		int health = t.hitpointsNow > 0 ? t.hitpointsNow : t.hitpoints;
		boolean crab = "Gemstone Crab".equalsIgnoreCase(t.name);
		long cap = crab ? (zaryte ? 66 : 60) : (zaryte ? 110 : 100);
		long effect = (long) Math.max(0, health) * (zaryte ? 22 : 20) / 100;
		return Math.min(cap, corpHalves(t, StyleCalc.RANGED, false) ? effect / 2 : effect);
	}

	private static double magic(Loadout l, Player p, Target t, boolean lenient, Scale perHit)
	{
		String n = l.weaponName == null ? "" : l.weaponName.toLowerCase(Locale.ROOT);
		long base = staffBase(n, p.magic);
		boolean powered = base > 0;
		// an elemental spell on autocast: its own max hit, the monster's weakness to its element, the tome of the element
		String element = powered ? null : SetEffects.autocastElement(l.spell);
		if (!powered)
		{
			// a boost helps a spell to land, and does not raise the most an elemental one hits (the wiki's calculator)
			int spell = spellBase(l.spell, p.magicUnboosted > 0 ? p.magicUnboosted : p.magic);
			if (spell > 0)
			{
				// an elemental spell of the standard spellbook, or one of the Ancient Magicks
				base = spell;
			}
			else if (!lenient)
			{
				return -1;
			}
			else
			{
				base = 30; // a nominal spell
			}
		}
		if (element != null && ("all".equals(l.elementalAmulet) || element.equals(l.elementalAmulet)))
		{
			// the Elemental amulet, or the amulet of the spell's element: 2 more on the spell's base, before the magic
			// damage and the weakness (OSRS Wiki, Elemental amulet and Maximum magic hit)
			base += 2;
		}
		if (l.chaosGauntlets && !powered && boltSpell(l.spell))
		{
			// added to the amulet's and the fragment's (OSRS Wiki, Maximum magic hit)
			base += WornBonuses.CHAOS_GAUNTLETS;
		}
		if (element != null && p.fragments.contains(element))
		{
			// an elemental fragment the player broke: 2 more on the base of the spells of its element, everywhere, before
			// the magic damage and the weakness (OSRS Wiki, Elemental fragments)
			base += 2;
		}
		boolean weak = element != null && element.equals(t.weakness) && t.weaknessSeverity > 0;
		int bonus = l.magic;
		double damage = l.magicDamage;
		if (n.contains("tumeken's shadow"))
		{
			// three times the magic attack and damage bonuses, four times inside the Tombs of Amascut (damage up to 100%)
			int factor = t.toa ? 4 : 3;
			bonus *= factor;
			damage = Math.min(100, damage * factor);
		}
		if (l.voidMagic == 2)
		{
			// the Elite Void mage set: 5% more magic damage (the calculator's, on top of the gear's)
			damage += 5;
		}
		long effective = (long) p.magic * p.prayerMagic / 100 + 9 + (powered ? 2 : 0); // a powered staff on Accurate
		if (l.voidMagic > 0)
		{
			// the Void mage set: the effective Magic level 45% higher, rounded down, the 9 included. That is the calculator's
			// order, and the wiki's page of the Fremennik warband berserker fits it; its Damage per second/Magic and the
			// table of the Nylocas Matomenos have the 45% before the 9
			effective = effective * 29 / 20;
		}
		int[] headOrNeck = headOrNeck(l, t, StyleCalc.MAGIC);
		// a smoke staff (the Twinflame staff among them) adds a tenth to the accuracy and the damage of the standard
		// spellbook's spells, as the Salve amulet adds its own
		int smoke = !powered && WeaponKinds.smokeStaff(l.weaponName) && standardSpell(l.spell) ? 10 : 0;
		// the Dragon hunter wand against a dragon: 75% more accuracy, before the Slayer helmet, and 40% more damage, after
		// it (the calculator's order)
		boolean dragonHunterWand = n.startsWith("dragon hunter wand") && t.dragon;
		long roll = effective * (bonus + 64) * (100 + headOrNeck[2] + smoke) / 100;
		if (dragonHunterWand)
		{
			roll = roll * 7 / 4;
		}
		roll = roll * headOrNeck[0] / headOrNeck[1];
		long max = (long) Math.floor(base * (100 + damage + headOrNeck[2] + smoke + p.prayerMagicDamage) / 100.0)
			* headOrNeck[0] / headOrNeck[1];
		if (dragonHunterWand)
		{
			max = max * 7 / 5;
		}
		// the Dawnbringer: the Trident of the swamp's max hit halved and rounded down, never under 2 (OSRS Wiki, Dawnbringer,
		// "Maximum hit")
		boolean dawnbringer = Weapons.isDawnbringer(n);
		if (dawnbringer)
		{
			max = Math.max(2, max / 2);
		}
		if (element != null && "water".equals(element) && element.equals(l.tome))
		{
			roll = roll * 6 / 5;
		}
		if (weak)
		{
			roll += effective * (bonus + 64) * t.weaknessSeverity / 100;
			max += base * t.weaknessSeverity / 100;
		}
		// the Tome of Fire charged with searing pages: a fire spell's least hit is a tenth of its max before the tome's
		// tenth (OSRS Wiki, Searing page; the calculator's sunfire runes)
		long least = "fire".equals(element) && "fire".equals(l.tome) && l.searingPages ? max / 10 : 0;
		if (element != null && element.equals(l.tome))
		{
			max = max * 11 / 10;
		}
		long defenceRoll = ToaScaling.defenceRoll(
			(long) ((t.magicDefenceFromDefence ? t.defenceLevel : t.magicLevel) + 9) * (t.magic + 64), t.toaInvocation);
		// a spell is cast every 5 ticks; the Harmonised nightmare staff casts the standard spellbook's every 4, the
		// Twinflame staff anything every 6
		boolean twinflameStaff = !powered && n.contains("twinflame staff");
		int speed = powered ? l.speed : twinflameStaff ? 6 : element != null && n.contains("harmonised nightmare staff") ? 4 : 5;
		// the Twinflame staff's bolts, blasts and waves hit twice: the second hit is four tenths of the first
		boolean twinflame = twinflameStaff && l.spell >= 5 && l.spell <= 16;
		boolean sanguinesti = n.contains("sanguinesti staff");
		// flat armour does not apply to magic; a magic resistance does, as flat armour
		Target noArmour = new Target();
		noArmour.flatArmour = t.magicResistance;
		// Verzik's first phase limits every weapon but the Dawnbringer, which never misses there (OSRS Wiki, Theatre of
		// Blood/Strategies: "the lone exception, which also ignores accuracy rolls")
		int[] limit = dawnbringer ? null : hitLimit(l, t, StyleCalc.MAGIC);
		// Ahrim's set with the Amulet of the damned: a quarter of the spells deal 30% more, rounded down, before a hit of 0
		// becomes 1 (the calculator's)
		boolean ahrims = l.ahrimsSet && n.startsWith("ahrim's staff");
		Scale ahrimsHit = perHit.first(13, 10);
		if (t.oneHit)
		{
			// a hit kills it: every cast deals its hitpoints
			return better(-1, (max > 0 ? monsterSide(t.hitpoints, noArmour, perHit, null) : 0) / speed, null, speed);
		}
		// a spell that holds the monster: known from the roll it is guaranteed from, no figure below it. An ice spell gets a
		// tenth more accuracy from the Ice ancient sceptre, on what is not frozen yet
		boolean ice = !powered && iceSpell(l.spell);
		boolean freezes = t.freezeThreshold > 0 && (ice || t.waterFreezes && "water".equals(element));
		double freeze = !freezes ? Double.NaN : HitChance.freeze(
			ice ? roll * (100 + WeaponKinds.iceSpellAccuracy(l.weaponName)) / 100 : roll,
			p.magicUnboosted > 0 ? p.magicUnboosted : p.magic, t.freezeThreshold);
		if (t.alwaysMaxMagic || MonsterRules.takesMaxHit(t.npcId, StyleCalc.MAGIC, false) || MonsterRules.takesMaxSpell(t.npcId, element)
			|| MonsterRules.takesMaxHitAtHighest(t.npcId, StyleCalc.MAGIC, highestBonus(l)))
		{
			// every cast that lands is at its highest hit: the second hit of the Twinflame staff included
			long top = twinflame && !MonsterRules.firstHitOnly(t.npcId) ? Math.max(1, max) + Math.max(1, max) * 4 / 10 : max;
			// every spell lands but Ice Barrage on the warband's berserker, which has to freeze him (OSRS Wiki, Fremennik
			// warband berserker), and those on the titans' elementals
			double lands = freezes && l.spell == ICE_BARRAGE ? freeze : !t.titanElemental ? 1
				: MonsterRules.titanElementalChance(bonus, l.voidMagic > 0, !powered && l.spell == WIND_STRIKE);
			// the Sanguinesti staff: its 8 more on one cast in five, the others at the max (the calculator's since d20a3d9,
			// 2026-10-24; before, every cast at the max and 8 more)
			double atTop = ahrims ? 0.75 * atMax(top, noArmour, perHit) + 0.25 * atMax(top, noArmour, ahrimsHit)
				: sanguinesti ? 0.8 * atMax(top, noArmour, perHit) + 0.2 * atMax(top + 8, noArmour, perHit)
				: atMax(top, noArmour, perHit);
			double[] chances = !listening() || ahrims || twinflame ? null : KillTime.withChance(lands, sanguinesti
				? sanguinestiDamage(top, top, noArmour, perHit) : atMaxDamage(top, noArmour, perHit));
			return better(-1, lands * atTop / speed, chances, speed);
		}
		// the water spell that douses a corpse of Xarth's fight, the fire spell that sets it alight again: a least hit
		long low = Math.max(leastHit(t, least, max), MonsterRules.leastSpellHit(t.npcId, element, max));
		double average = landed(low, max, noArmour, perHit, limit);
		if (ahrims)
		{
			average = 0.75 * average + 0.25 * landed(low, max, noArmour, ahrimsHit, limit);
		}
		if (sanguinesti)
		{
			// the calculator's rule for the staff: one hit in five deals 8 more, added before a hit of 0 becomes 1
			// and before Zulrah's cap
			double sum = 0;
			for (long h = low; h <= max; h++)
			{
				sum += 0.8 * landed(h, h, noArmour, perHit, limit) + 0.2 * landed(h + 8, h + 8, noArmour, perHit, limit);
			}
			average = max < low ? 0 : sum / (max - low + 1);
		}
		else if (twinflame)
		{
			// the second hit is made from the first once a hit of 0 has become 1, and is not raised itself
			double sum = 0;
			for (long h = low; h <= max; h++)
			{
				long first = Math.max(1, h);
				sum += landed(first, first, noArmour, perHit, limit) + monsterSide(first * 4 / 10, noArmour, perHit, limit);
			}
			average = max < low ? 0 : sum / (max - low + 1);
		}
		double chance = freezes ? freeze : t.everyAttackLands || dawnbringer && t.verzikP1 ? 1
			: withDefenceless(t, magicChance(l, roll, defenceRoll));
		// the Blue Moon set: some of the spells that land are followed by an attack in melee
		double attacks = l.blueMoonSet ? chance * WornSets.blueMoonAttacks(l.spell) : 0;
		double inMelee = attacks > 0 ? attacks * blueMoonAttack(l, p, t) : 0;
		// the damage as chances, while ticksToKill listens: the Sanguinesti staff's 8 more in one hit of five included
		double[] chances = !listening() || ahrims || twinflame || limit != null || attacks > 0 ? null
			: sanguinesti ? KillTime.withChance(chance, sanguinestiDamage(low, max, noArmour, perHit))
			: KillTime.withChance(chance, landedDamage(low, max, noArmour, perHit));
		return better(-1, (chance * average + (1 - chance) * missed(l, t) + inMelee) / speed, chances, speed);
	}

	/**
	 * What an attack in melee of the Blue Moon spear deals, on average, with the best of its styles. An estimate: the OSRS
	 * Wiki (Blue Moon armour) does not tell which one it uses.
	 */
	private static double blueMoonAttack(Loadout l, Player p, Target t)
	{
		String immune = t.immune == null ? "" : t.immune;
		return immune.contains("M") || immune.contains("f") ? 0
			: Math.max(0, melee(l, p, t, hitScale(l, p, t, StyleCalc.MELEE))) * l.speed;
	}

	/** Wind Strike by its number in the game's autocast setting (OSRS Wiki, Varbit 276). */
	private static final int WIND_STRIKE = 1;
	/** Ice Barrage by the same number. */
	private static final int ICE_BARRAGE = 46;

	/** Wind, Water, Earth and Fire Bolt by their autocast number. */
	static boolean boltSpell(int spell)
	{
		return spell >= 5 && spell <= 8;
	}

	/** Ice Rush, Burst, Blitz and Barrage by their autocast number: the last of each four of the Ancient Magicks. */
	static boolean iceSpell(int spell)
	{
		return spell >= 31 && spell <= 46 && (spell - 31) % 4 == 3;
	}

	/**
	 * The chance a cast lands: {@link HitChance#confliction} with the Confliction gauntlets and a weapon of one hand (the Eye
	 * of Ayak, the Sanguinesti staff, the Kodai wand; not Tumeken's shadow), the standard one otherwise. With the Brimstone
	 * ring, one cast in four meets a defence roll a tenth lower (OSRS Wiki, Brimstone ring).
	 */
	static double magicChance(Loadout l, long roll, long defenceRoll)
	{
		if (l.brimstoneRing)
		{
			return 0.75 * castChance(l, roll, defenceRoll) + 0.25 * castChance(l, roll, defenceRoll * 9 / 10);
		}
		return castChance(l, roll, defenceRoll);
	}

	private static double castChance(Loadout l, long roll, long defenceRoll)
	{
		return l.conflictionGauntlets && !l.twoHanded ? HitChance.confliction(roll, defenceRoll)
			: HitChance.standard(roll, defenceRoll);
	}

	/**
	 * One attack's damage as chances (index: the damage, all its hitsplats summed), with the ticks between attacks, as
	 * {@link #perTick} counts the attack: the best style's.
	 */
	static final class Attack
	{
		final double[] damage;
		final double speed;

		Attack(double[] damage, double speed)
		{
			this.damage = damage;
			this.speed = speed;
		}
	}

	/** What the attack counted is, while {@link #attack} listens to {@link #perTick}. */
	private static final class Listener
	{
		double[] damage;
		double speed;
	}

	private static final ThreadLocal<Listener> LISTENER = new ThreadLocal<>();

	private static boolean listening()
	{
		return LISTENER.get() != null;
	}

	/**
	 * The larger of the best figure so far and {@code value}; while {@link #attack} listens, the damage of the attack the
	 * larger one counts ({@code damage}, null for an attack whose damage is not put as chances here). A value that is not
	 * known (NaN) is never the larger.
	 */
	private static double better(double best, double value, double[] damage, double speed)
	{
		if (value > best)
		{
			Listener listener = LISTENER.get();
			if (listener != null)
			{
				listener.damage = damage;
				listener.speed = speed;
			}
			return value;
		}
		return best;
	}

	/**
	 * The damage of one attack of the figure {@link #perTick} gives, as chances, or null when it is not put as chances:
	 * a bolt's effect, Dharok's set, the keris on a kalphite, a monster with a {@link #hitLimit}, the Twinflame staff,
	 * Ahrim's and Karil's sets, the Blue Moon set's melee attacks, the monsters a hit kills. The chances must give the figure
	 * itself (their mean over the ticks between attacks, to a thousandth): a rule this left out would not.
	 */
	static Attack attack(Loadout l, Player p, Target t)
	{
		Listener listener = new Listener();
		LISTENER.set(listener);
		double figure;
		try
		{
			figure = perTick(l, p, t, false);
		}
		finally
		{
			LISTENER.remove();
		}
		if (figure <= 0 || listener.damage == null || listener.speed <= 0)
		{
			return null;
		}
		double mean = KillTime.mean(listener.damage) / listener.speed;
		if (Math.abs(mean - figure) > 0.001 * figure)
		{
			return null;
		}
		return new Attack(listener.damage, listener.speed);
	}

	/**
	 * The mean ticks the weapon takes to kill the monster from its full hitpoints (the calculator's getTtk, in ticks):
	 * the attacks it takes, each wasting what it deals beyond the hitpoints left, times the ticks between them. NaN when
	 * the attack's damage is not put as chances ({@link #attack}) or the monster has more than {@link
	 * KillTime#MOST_HITPOINTS}; infinite when no attack can deal anything.
	 */
	static double ticksToKill(Loadout l, Player p, Target t)
	{
		if (t.hitpoints <= 0 || t.hitpoints > KillTime.MOST_HITPOINTS)
		{
			return Double.NaN;
		}
		Attack a = attack(l, p, t);
		return a == null ? Double.NaN : KillTime.hitsToKill(a.damage, t.hitpoints) * a.speed;
	}

	/** {@code shots} shots, each landing with {@code chance} on its own. */
	private static double[] shots(double chance, double[] landed, int shots)
	{
		double[] one = KillTime.withChance(chance, landed);
		double[] all = one;
		for (int i = 1; i < shots; i++)
		{
			all = KillTime.sum(all, one);
		}
		return all;
	}

	/**
	 * A melee attack's damage as chances: each hit lands on its own roll (the calculator's: the Scythe's hits, the two-hit
	 * weapons'), but the Dual macuahuitl's second only when its first lands.
	 */
	private static double[] meleeDamage(double chance, long least, long top, long max, int hits, boolean twoHits,
		boolean dualMacuahuitl, Target t, Scale scale)
	{
		if (dualMacuahuitl || twoHits)
		{
			long half = max / 2;
			double[] first = landedDamage(leastHit(t, 0, half), half, t, scale);
			double[] second = KillTime.withChance(chance, landedDamage(leastHit(t, 0, max - half), max - half, t, scale));
			return dualMacuahuitl ? KillTime.withChance(chance, KillTime.sum(first, second))
				: KillTime.sum(KillTime.withChance(chance, first), second);
		}
		double[] damage = KillTime.withChance(chance, landedDamage(least, top, t, scale));
		for (int h = 1; h < hits; h++)
		{
			damage = KillTime.sum(damage,
				KillTime.withChance(chance, landedDamage(leastHit(t, 0, max >> h), max >> h, t, scale)));
		}
		return damage;
	}

	/** What a landed hit rolled as {@code rolled} deals: raised to 1 and scaled as {@link #landed} does, less flat armour. */
	private static int dealt(long rolled, Target t, Scale scale)
	{
		long h = scale.plain() ? Math.max(1, rolled) : scale.landed(rolled);
		return (int) Math.max(0, h - t.flatArmour);
	}

	/**
	 * The damage of a hit that lands, rolled evenly from {@code min} to {@code max}, as chances, as {@link #landed} takes
	 * it on a monster with no {@link #hitLimit}.
	 */
	static double[] landedDamage(long min, long max, Target t, Scale scale)
	{
		if (max < min)
		{
			return KillTime.certain(0);
		}
		int n = (int) (max - min + 1);
		int[] dealt = new int[n];
		int top = 0;
		for (int i = 0; i < n; i++)
		{
			dealt[i] = dealt(min + i, t, scale);
			top = Math.max(top, dealt[i]);
		}
		double[] p = new double[top + 1];
		for (int d : dealt)
		{
			p[d] += 1.0 / n;
		}
		return p;
	}

	/** The Sanguinesti staff's landed damage as chances: one hit in five 8 more, before it is raised and scaled. */
	static double[] sanguinestiDamage(long min, long max, Target t, Scale scale)
	{
		if (max < min)
		{
			return KillTime.certain(0);
		}
		int n = (int) (max - min + 1);
		int top = 0;
		for (long h = min; h <= max; h++)
		{
			top = Math.max(top, Math.max(dealt(h, t, scale), dealt(h + 8, t, scale)));
		}
		double[] p = new double[top + 1];
		for (long h = min; h <= max; h++)
		{
			p[dealt(h, t, scale)] += 0.8 / n;
			p[dealt(h + 8, t, scale)] += 0.2 / n;
		}
		return p;
	}

	/** A hit as the monster's own rules take it, with no raise of a 0 to 1: its scaling, then {@link #takes}. */
	static double monsterSide(long hit, Target t, Scale scale, int[] limit)
	{
		return takes(scale.monsters(hit), t, limit);
	}

	/**
	 * The max hit of an elemental spell of the standard spellbook, by its autocast number and the Magic level
	 * without a boost: every spell of a tier hits as hard as the strongest one the level allows (OSRS Wiki). 0 for anything else.
	 */
	static int spellBase(int spell, int magicLevel)
	{
		if (spell >= 31 && spell <= 46)
		{
			// the Ancient Magicks: rush, burst, blitz and barrage of smoke, shadow, blood and ice, in the order
			// of the game's autocast setting. Their max hits do not depend on the Magic level
			int[][] ancient = {{13, 14, 15, 16}, {17, 18, 21, 22}, {23, 24, 25, 26}, {27, 28, 29, 30}};
			return ancient[(spell - 31) / 4][(spell - 31) % 4];
		}
		int tier = spell >= 1 && spell <= 16 ? (spell - 1) / 4 : spell >= 48 && spell <= 51 ? 4 : -1;
		if (tier < 0)
		{
			return 0;
		}
		// the level of the water, earth and fire spell of each tier, and the wind spell's max hit
		int[][] levels = {{5, 9, 13}, {23, 29, 35}, {47, 53, 59}, {65, 70, 75}, {85, 90, 95}};
		int[] wind = {2, 9, 13, 17, 21};
		int steps = 0;
		for (int level : levels[tier])
		{
			steps += magicLevel >= level ? 1 : 0;
		}
		return wind[tier] + steps * (tier == 0 ? 2 : 1);
	}

	/** The max hit of a staff with its own attack before magic damage, or 0 for a staff that casts spells. */
	static long staffBase(String lowerName, int magicLevel)
	{
		if (lowerName.contains("tumeken's shadow"))
		{
			return Math.max(1, magicLevel / 3 + 1);
		}
		if (lowerName.contains("sanguinesti staff"))
		{
			return Math.max(1, magicLevel / 3);
		}
		if (lowerName.contains("trident of the swamp"))
		{
			return Math.max(1, magicLevel / 3 - 2);
		}
		if (lowerName.contains("trident of the seas"))
		{
			return Math.max(1, magicLevel / 3 - 5);
		}
		if (lowerName.contains("eye of ayak"))
		{
			return Math.max(1, magicLevel / 3 - 6);
		}
		if (ArchiveItems.isTome(lowerName))
		{
			// Zorya's tome: a third of the Magic level less 10 (OSRS Wiki, Zorya's tome; the calculator's), its +15% magic
			// damage in its bonuses
			return Math.max(1, magicLevel / 3 - 10);
		}
		if (lowerName.contains("warped sceptre"))
		{
			return Math.max(1, (8L * magicLevel + 96) / 37);
		}
		if (Weapons.isDawnbringer(lowerName))
		{
			// the Trident of the swamp's, halved once the magic damage is counted ({@link #magic})
			return Math.max(1, magicLevel / 3 - 2);
		}
		if (lowerName.startsWith("bone staff"))
		{
			// a third of the Magic level and 5 (OSRS Wiki, Bone staff, "Maximum hit"), the 10 of the rat bone weapons in it
			return Math.max(1, magicLevel / 3 - 5) + Weapons.RAT_BONE;
		}
		if (lowerName.startsWith("crystal staff (") || lowerName.startsWith("corrupted staff ("))
		{
			// the Gauntlet's staves: a max hit of their own by their tier (the calculator's)
			return lowerName.endsWith("(basic)") ? 23 : lowerName.endsWith("(attuned)") ? 31
				: lowerName.endsWith("(perfected)") ? 39 : 0;
		}
		return 0;
	}
}
