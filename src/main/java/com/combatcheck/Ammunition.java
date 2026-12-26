/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/**
 * Which ammunition a weapon fires, from the OSRS Wiki. The name beside an id is the wiki page of that item, and a name in
 * quotes is a page that has a rule.
 * <p>
 * A rule is one number: kinds of ammunition, one bit each, plus a metal. A weapon fires its kinds up to its metal, and
 * ammunition asks for a weapon of its metal or a stronger one. Where there is no metal, the kind alone decides.
 */
final class Ammunition
{
	// The metals, weakest first ("Arrows", "Bolts"), in the low four bits of a rule
	private static final int BRONZE = 1;
	private static final int BLURITE = 2;
	private static final int IRON = 3;
	private static final int STEEL = 4;
	private static final int MITHRIL = 5;
	private static final int ADAMANT = 6;
	private static final int RUNE = 7;
	private static final int AMETHYST = 8;
	private static final int DRAGON = 9;
	private static final int METAL_BITS = 15;

	// The kinds, in the bits above the metal
	private static final int ARROW = 1 << 4;
	private static final int OGRE_ARROW = 1 << 5;
	private static final int BRUTAL_ARROW = 1 << 6;
	private static final int TRAINING_ARROW = 1 << 7;
	private static final int ATLATL_DART = 1 << 8;
	private static final int BOLT = 1 << 9;
	private static final int GEM_BOLT = 1 << 10;
	private static final int SILVER_BOLT = 1 << 11;
	private static final int BONE_BOLT = 1 << 12;
	private static final int KEBBIT_BOLT = 1 << 13;
	private static final int ANTLER_BOLT = 1 << 14;
	private static final int BOLT_RACK = 1 << 15;
	private static final int ASCENSION_BOLT = 1 << 16;
	private static final int JAVELIN = 1 << 17;
	private static final int SILVTHRILL_JAVELIN = 1 << 18;
	private static final int GUAM_TAR = 1 << 19;
	private static final int MARRENTILL_TAR = 1 << 20;
	private static final int TARROMIN_TAR = 1 << 21;
	private static final int HARRALANDER_TAR = 1 << 22;
	private static final int IRIT_TAR = 1 << 23;

	/** For the weapons that take nothing from the slot. No ammunition is of this kind. */
	private static final int NOTHING = 1 << 24;

	/** What a standard crossbow fires. */
	private static final int ANY_BOLT = BOLT | GEM_BOLT | SILVER_BOLT;

	private Ammunition()
	{
	}

	/** Whether the wiki says what this weapon fires, or that it takes nothing from the ammunition slot. */
	static boolean knownWeapon(int weaponId)
	{
		return weaponRule(weaponId) != 0;
	}

	/** Whether the wiki says that this weapon attacks only with ammunition from the slot or from Dizana's quiver. */
	static boolean needsAmmunition(int weaponId)
	{
		int rule = weaponRule(weaponId);
		return rule != 0 && rule != NOTHING;
	}

	/** Whether the wiki says which weapons fire this ammunition. */
	static boolean knownAmmunition(int ammoId)
	{
		return ammunitionRule(ammoId) != 0;
	}

	/**
	 * Whether this weapon fires this ammunition. False when either is not known, and for a weapon that takes nothing from
	 * the slot.
	 */
	static boolean fits(int weaponId, int ammoId)
	{
		int weapon = weaponRule(weaponId);
		int ammo = ammunitionRule(ammoId);
		boolean firesTheKind = (weapon & ammo & ~METAL_BITS) != 0;
		return firesTheKind && (weapon & METAL_BITS) >= (ammo & METAL_BITS);
	}

	/** The kinds a weapon fires and the strongest metal it takes, or zero when it is not known. */
	private static int weaponRule(int weaponId)
	{
		switch (weaponId)
		{
			// "Bow": the strongest arrow of each bow
			case 841: // Shortbow
			case 839: // Longbow
			case 11708: // Cursed goblin bow
			case 23357: // Rain bow
			case 34772: // Painted shortbow
				return ARROW | IRON;
			case 843: // Oak shortbow
			case 845: // Oak longbow
			case 4236: // Signed oak bow
				return ARROW | STEEL;
			case 849: // Willow shortbow
			case 847: // Willow longbow
			case 10280: // Willow comp bow
				return ARROW | MITHRIL;
			case 853: // Maple shortbow
			case 851: // Maple longbow
				return ARROW | ADAMANT;
			case 857: // Yew shortbow
			case 855: // Yew longbow
			case 10282: // Yew comp bow
				return ARROW | RUNE;
			case 861: // Magic shortbow
			case 12788: // Magic shortbow (i)
			case 859: // Magic longbow
			case 10284: // Magic comp bow
			case 6724: // Seercull
			case 28794: // Bone shortbow
				return ARROW | AMETHYST;
			case 11235: // Dark bow
			case 12765: case 12766: case 12767: case 12768: // Dark bow, painted
			case 27853: // Dark bow (bh)
			case 12424: // 3rd Age bow
			case 29591: // Scorching bow
			case 27610: case 27612: // Venator bow, charged and uncharged
			case 20997: // Twisted bow
			case 33245: // Nature's recurve
				return ARROW | DRAGON;

			// With ammunition of their own
			case 2883: // Ogre bow
				return OGRE_ARROW | BRUTAL_ARROW | MITHRIL;
			case 4827: // Comp ogre bow
				return OGRE_ARROW | BRUTAL_ARROW | RUNE;
			case 9705: // Training shortbow
				return TRAINING_ARROW;
			case 29000: // Eclipse atlatl
				return ATLATL_DART;

			// "Crossbow (weapon)": the strongest bolt of each crossbow
			case 837: // Crossbow
			case 767: // Phoenix crossbow
			case 9174: // Bronze crossbow
				return ANY_BOLT | BRONZE;
			case 9176: // Blurite crossbow
				return ANY_BOLT | BLURITE;
			case 9177: // Iron crossbow
				return ANY_BOLT | IRON;
			case 9179: // Steel crossbow
				return ANY_BOLT | STEEL;
			case 9181: // Mithril crossbow
				return ANY_BOLT | MITHRIL;
			case 9183: // Adamant crossbow
				return ANY_BOLT | ADAMANT;
			case 9185: // Rune crossbow
				return ANY_BOLT | RUNE;
			case 21902: // Dragon crossbow
			case 21012: // Dragon hunter crossbow
			case 11785: // Armadyl crossbow
			case 26374: // Zaryte crossbow
			case 33251: // King's barrage
				return ANY_BOLT | DRAGON;

			// With ammunition of their own
			case 8880: // Dorgeshuun crossbow: no silver bolts and no gem tips
				return BOLT | BONE_BOLT | IRON;
			case 10156: // Hunters' crossbow
				return KEBBIT_BOLT;
			case 28869: // Hunters' sunlight crossbow
				return ANTLER_BOLT;
			case 4734: // Karil's crossbow
			case 4934: case 4935: case 4936: case 4937: case 4938: // Karil's crossbow, worn down and broken
				return BOLT_RACK;
			case 34681: // Ascension crossbows
				return ASCENSION_BOLT;
			case 19478: // Light ballista
			case 19481: // Heavy ballista
				return JAVELIN;
			case 33800: // Silvthrill ballista
				return SILVTHRILL_JAVELIN;

			// "Salamander": each has a tar of its own
			case 10149: // Swamp lizard
				return GUAM_TAR;
			case 10146: // Orange salamander
				return MARRENTILL_TAR;
			case 10147: // Red salamander
				return TARROMIN_TAR;
			case 10148: // Black salamander
				return HARRALANDER_TAR;
			case 28834: // Tecu salamander
				return IRIT_TAR;

			// These make their arrows or have charges
			case 22333: // Starter bow
			case 22547: case 22550: // Craw's bow
			case 27652: case 27655: // Webweaver bow
			case 23983: case 23985: case 24123: // Crystal bow
			case 25862: case 25865: // Bow of Faerdhinen
			case 25867: // Bow of Faerdhinen (c)
			case 23901: case 23902: case 23903: // The bows of the Gauntlet, crystal and corrupted
			case 23855: case 23856: case 23857:
			// The darts go inside these
			case 12924: case 12926: // Toxic blowpipe
			case 31585: case 31583: // Rosewood blowpipe
			case 31577: case 31575: // Camphor blowpipe
			case 31581: case 31579: // Ironwood blowpipe
			case 30373: case 30374: // Drygore blowpipe
			// Thrown
			case 28919: case 28922: // Tonalztics of Ralos
				return NOTHING;

			default:
				return 0;
		}
	}

	/** The kind of a piece of ammunition and the metal it asks for, or zero when it is not known. */
	private static int ammunitionRule(int ammoId)
	{
		switch (ammoId)
		{
			// "Arrows". Four ids are the clean one, (p), (p+) and (p++); a fire arrow has one id not lit and one lit
			case 882: case 883: case 5616: case 5622: // Bronze arrow
			case 598: case 942: // Bronze fire arrow
			case 33553: // Seeking bronze arrow
				return ARROW | BRONZE;
			case 884: case 885: case 5617: case 5623: // Iron arrow
			case 2532: case 2533: // Iron fire arrow
			case 33559: // Seeking iron arrow
				return ARROW | IRON;
			case 886: case 887: case 5618: case 5624: // Steel arrow
			case 2534: case 2535: // Steel fire arrow
			case 33565: // Seeking steel arrow
				return ARROW | STEEL;
			case 888: case 889: case 5619: case 5625: // Mithril arrow
			case 2536: case 2537: // Mithril fire arrow
			case 33571: // Seeking mithril arrow
				return ARROW | MITHRIL;
			case 890: case 891: case 5620: case 5626: // Adamant arrow
			case 2538: case 2539: // Adamant fire arrow
			case 33577: // Seeking adamant arrow
				return ARROW | ADAMANT;
			case 892: case 893: case 5621: case 5627: // Rune arrow
			case 2540: case 2541: // Rune fire arrow
			case 33583: // Seeking rune arrow
			case 78: // Ice arrows: a yew bow or stronger
				return ARROW | RUNE;
			case 21326: case 21332: case 21334: case 21336: // Amethyst arrow
			case 21328: case 21330: // Amethyst fire arrow
			case 33589: // Seeking amethyst arrow
			case 4160: // Broad arrows: a magic bow or stronger
			case 33601: // Seeking broad arrows
				return ARROW | AMETHYST;
			case 11212: case 11227: case 11228: case 11229: // Dragon arrow
			case 11217: case 11222: // Dragon fire arrow
			case 33595: // Seeking dragon arrow
			case 30694: // Castle wars arrow: the bows that fire dragon arrows
				return ARROW | DRAGON;

			// "Ogre bow", "Comp ogre bow"
			case 2866: // Ogre arrow
				return OGRE_ARROW;
			case 4773: // Bronze brutal
				return BRUTAL_ARROW | BRONZE;
			case 4778: // Iron brutal
				return BRUTAL_ARROW | IRON;
			case 4783: // Steel brutal
			case 4788: // "Black brutal": below mithril, so the ogre bow fires it too
				return BRUTAL_ARROW | STEEL;
			case 4793: // Mithril brutal
				return BRUTAL_ARROW | MITHRIL;
			case 4798: // Adamant brutal
				return BRUTAL_ARROW | ADAMANT;
			case 4803: // Rune brutal
				return BRUTAL_ARROW | RUNE;

			case 9706: // Training arrows
				return TRAINING_ARROW;
			case 28991: // Atlatl dart
				return ATLATL_DART;

			// "Bolts"
			case 877: case 878: case 6061: case 6062: // Bronze bolts
			case 881: // Barbed bolts: any standard crossbow
				return BOLT | BRONZE;
			case 9139: case 9286: case 9293: case 9300: // Blurite bolts
				return BOLT | BLURITE;
			case 9140: case 9287: case 9294: case 9301: // Iron bolts
				return BOLT | IRON;
			case 9141: case 9288: case 9295: case 9302: // Steel bolts
				return BOLT | STEEL;
			case 9142: case 9289: case 9296: case 9303: // Mithril bolts
				return BOLT | MITHRIL;
			case 9143: case 9290: case 9297: case 9304: // Adamant bolts
				return BOLT | ADAMANT;
			case 9144: case 9291: case 9298: case 9305: // Runite bolts
			case 11875: // Broad bolts: a rune crossbow or better
			case 21316: // Amethyst broad bolts: a rune crossbow or better
				return BOLT | RUNE;
			case 21905: case 21924: case 21926: case 21928: // Dragon bolts
			case 30696: // Castle wars bolts: the crossbows that fire dragon bolts
				return BOLT | DRAGON;
			case 9145: case 9292: case 9299: case 9306: // Silver bolts: an iron crossbow or better
				return SILVER_BOLT | IRON;

			// "Bolts": a gem tip goes on the bolt of one metal, or on a dragon bolt.
			// Two ids are the plain one and the enchanted one
			case 879: case 9236: // Opal bolts
				return GEM_BOLT | BRONZE;
			case 9335: case 9237: // Jade bolts
				return GEM_BOLT | BLURITE;
			case 880: case 9238: // Pearl bolts
				return GEM_BOLT | IRON;
			case 9336: case 9239: // Topaz bolts
				return GEM_BOLT | STEEL;
			case 9337: case 9240: // Sapphire bolts
			case 9338: case 9241: // Emerald bolts
				return GEM_BOLT | MITHRIL;
			case 9339: case 9242: // Ruby bolts
			case 9340: case 9243: // Diamond bolts
				return GEM_BOLT | ADAMANT;
			case 9341: case 9244: // Dragonstone bolts
			case 9342: case 9245: // Onyx bolts
				return GEM_BOLT | RUNE;
			case 21955: case 21932: // Opal dragon bolts
			case 21957: case 21934: // Jade dragon bolts
			case 21959: case 21936: // Pearl dragon bolts
			case 21961: case 21938: // Topaz dragon bolts
			case 21963: case 21940: // Sapphire dragon bolts
			case 21965: case 21942: // Emerald dragon bolts
			case 21967: case 21944: // Ruby dragon bolts
			case 21969: case 21946: // Diamond dragon bolts
			case 21971: case 21948: // Dragonstone dragon bolts
			case 21973: case 21950: // Onyx dragon bolts
				return GEM_BOLT | DRAGON;

			// The ammunition of a single crossbow
			case 8882: // Bone bolts
				return BONE_BOLT;
			case 10158: // Kebbit bolts
			case 10159: // Long kebbit bolts
				return KEBBIT_BOLT;
			case 28872: // Sunlight antler bolts
			case 28878: // Moonlight antler bolts
				return ANTLER_BOLT;
			case 4740: // Bolt rack
				return BOLT_RACK;
			case 34684: // Ascension bolts
			case 34690: case 34696: // Diamond ascension bolts
			case 34702: case 34708: // Onyx ascension bolts
				return ASCENSION_BOLT;

			// "Ballista": every javelin but one
			case 825: case 831: case 5642: case 5648: // Bronze javelin
			case 826: case 832: case 5643: case 5649: // Iron javelin
			case 827: case 833: case 5644: case 5650: // Steel javelin
			case 828: case 834: case 5645: case 5651: // Mithril javelin
			case 829: case 835: case 5646: case 5652: // Adamant javelin
			case 830: case 836: case 5647: case 5653: // Rune javelin
			case 21318: case 21320: case 21322: case 21324: // Amethyst javelin
			case 19484: case 19486: case 19488: case 19490: // Dragon javelin
				return JAVELIN;
			case 33801: // Silvthrill javelin
				return SILVTHRILL_JAVELIN;

			// "Salamander"
			case 10142: // Guam tar
				return GUAM_TAR;
			case 10143: // Marrentill tar
				return MARRENTILL_TAR;
			case 10144: // Tarromin tar
				return TARROMIN_TAR;
			case 10145: // Harralander tar
				return HARRALANDER_TAR;
			case 28837: // Irit tar
				return IRIT_TAR;

			default:
				return 0;
		}
	}
}
