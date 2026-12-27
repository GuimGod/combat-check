/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;
import net.runelite.api.gameval.AnimationID;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;

/**
 * The special attacks that lowered one monster, in the order they landed, and the levels they leave it with. Written from
 * the OSRS Wiki: the pages "Temporary skill drain" and "Stat restoration", and the ones of the weapons and the monsters.
 * Each rule has the title of its page in quotes.
 */
final class DefenceDrains
{
	/** "Stat restoration": a level of each lowered stat comes back every minute. */
	static final int STANDARD_RESTORE_TICKS = 100;

	/** "The Fractured Archive/Strategies": the least Defence of its bosses that have one, in percent of the full level. */
	static final int ARCHIVE_CAP_PERCENT = 60;

	static final int CORPOREAL_BEAST = 319;
	/** "Corporeal Beast/Strategies": it "will fully heal after three minutes if no one has attacked it". */
	static final int KEPT_OUT_OF_SIGHT_TICKS = 300;

	static final int BLOAT_SLEEP_ANIMATION = AnimationID.TOB_BLOAT_SLEEP;
	/** "Theatre of Blood/Strategies": it stomps "on the 30th tick of inactivity"; the one it shuts down on is the first. */
	static final int BLOAT_STOMP_TICKS = 29;

	private static final int[] TEKTON = {7540, 7541, 7542, 7543, 7544, 7545};
	/** In flight and on the ground. */
	private static final int[] ARCHIVE_GUARDIAN = {16659, 16660};
	private static final int[] NIGHTMARE = {378, 9425, 9426, 9427, 9428, 9429, 9430, 9431, 9432, 9433, 9460};
	private static final int[] PHOSANIS_NIGHTMARE =
		{377, 9416, 9417, 9418, 9419, 9420, 9421, 9422, 9423, 9424, 11153, 11154, 11155};

	/** By NPC id, the least Defence it can be left with, from its full level. The others have no cap. */
	private static final Map<Integer, IntUnaryOperator> LEAST_DEFENCE = leastDefence();

	/** By NPC id, how many ticks a level takes to come back. The others take {@link #STANDARD_RESTORE_TICKS}. */
	private static final Map<Integer, Integer> RESTORE_TICKS = restoreTicks();

	/**
	 * By weapon, what its special attack takes when it deals damage. "Dinh's bulwark" only lowers the highest offensive
	 * level, and that is not counted: it is not here.
	 */
	private static final Map<SpecialWeapon, Drain> DRAINS = drains();

	/** On Tekton, the ones that take something even when they fail: these rules are for a damage of 0 too. */
	private static final Map<SpecialWeapon, Drain> DRAINS_ON_TEKTON = drainsOnTekton();

	/** The forms a monster comes back to its full levels in, each after the forms it does so from. */
	private static final int[][][] RESETS =
	{
		// "Phantom Muspah/Strategies": the drains last "until the shielded phase"
		{{12077, 12078, 12080, 12082}, {12079}},
		// "Kephri": the final phase
		{{11719, 11720}, {11721}},
		// "Vet'ion", "Calvar'ion": the second form, by way of one that cannot be attacked; the pages say nothing of the way
		// back to the first
		{{6611}, {6612, 12002}},
		{{11993}, {11994, 11995}},
		// "Sotetseg": each time the maze starts, in Entry, normal and Hard Mode
		{{10865}, {10864}},
		{{8388}, {8387}},
		{{10868}, {10867}},
		// "Vanguard": "they will restore all drained stats upon retreating into their shell"
		{{7527, 7528, 7529}, {7525, 7526}},
	};

	/**
	 * The forms a boss lies dead in and gets up from as the same NPC: the Mad Angel's and Duke Sucellus's, in the quest too,
	 * the Nightmare's, Phosani's and Araxxor's. (The Kalphite Queen's second form is no death: she keeps what was drained.)
	 */
	private static final int[] DEAD = {16308, 16312, 12192, 12196, 378, 377, 13669};

	/** He is out of sight while the players are at his judge, some 50 tiles away: "drained stats still remain". */
	static final int YAMA = 14176;

	/** They go out of sight alive and come back as the same NPC: Moia at a third of her health, the Giant Mole burrowing. */
	private static final int[] AWAY_FOR_A_MOMENT = {16667, 5779};

	/** The bosses that have their full Defence in each new phase, by phase. */
	private static final int[][][] PHASES =
	{
		// "Galvek": fire, air, water and earth
		{{8094, 8095, 8177}, {8097}, {8096}, {8098, 8178, 8179}},
		// "Ocellus": every phase has a Defence of its own
		{{16673, 16674}, {16675, 16676}, {16677}},
	};

	private final List<Special> specials = new ArrayList<>();
	/** How many of them came before the levels were full again: only what they took of the magic defence is left. */
	private int beforeFull;

	/** A special attack that landed: its rule, its damage and its tick. */
	private static final class Special
	{
		private final Drain drain;
		private final int hit;
		private final int tick;

		private Special(Drain drain, int hit, int tick)
		{
			this.drain = drain;
			this.hit = hit;
			this.tick = tick;
		}
	}

	/** What the special attack of a weapon takes from a monster. */
	private interface Drain
	{
		void land(Target target, int hit);
	}

	/** The levels that can be lowered. The magic defence bonus is not one of them: it has rules of its own. */
	private enum Stat
	{
		ATTACK(l -> l.attack, (l, level) -> l.attack = level),
		STRENGTH(l -> l.strength, (l, level) -> l.strength = level),
		DEFENCE(l -> l.defence, (l, level) -> l.defence = level),
		MAGIC(l -> l.magic, (l, level) -> l.magic = level),
		RANGED(l -> l.ranged, (l, level) -> l.ranged = level);

		private final ToIntFunction<Levels> getter;
		private final ObjIntConsumer<Levels> setter;

		Stat(ToIntFunction<Levels> getter, ObjIntConsumer<Levels> setter)
		{
			this.getter = getter;
			this.setter = setter;
		}
	}

	/** The monster while the special attacks land on it one after the other. */
	private static final class Target
	{
		private final Levels full;
		private final Levels now;
		private final boolean demon;
		private final int leastDefence;
		private final boolean archiveGuardian;

		private Target(Levels full, boolean demon, int leastDefence, boolean archiveGuardian)
		{
			this.full = full;
			this.now = full.copy();
			this.demon = demon;
			this.leastDefence = Math.max(0, leastDefence);
			this.archiveGuardian = archiveGuardian;
		}

		private int full(Stat stat)
		{
			return stat.getter.applyAsInt(full);
		}

		private int now(Stat stat)
		{
			return stat.getter.applyAsInt(now);
		}

		/**
		 * Takes that many levels, or as many as there are down to 0 or to the least Defence. A level that the table does
		 * not give stays as not given, whatever is taken from it.
		 */
		private void lower(Stat stat, int levels)
		{
			int level = now(stat);
			if (levels <= 0 || level >= StyleData.UNKNOWN_LEVEL)
			{
				return;
			}
			int least = stat == Stat.DEFENCE ? leastDefence : 0;
			// never up to the least one
			stat.setter.accept(now, Math.max(level - levels, Math.min(level, least)));
		}

		/** That many levels come back to each lowered stat, up to the full one. */
		private void restore(int levels)
		{
			for (Stat stat : Stat.values())
			{
				stat.setter.accept(now, Math.min(full(stat), now(stat) + levels));
			}
		}

		/** "Dragon warhammer", "Elder maul": a share of the Defence it has at that moment, rounded down. */
		private void hammer(int percent)
		{
			lower(Stat.DEFENCE, now(Stat.DEFENCE) * percent / 100);
		}

		/**
		 * "Darklight", "Arclight", "Emberlight": 5% of the full level, more on a demon, and one level. The pages do not give
		 * how the share is rounded: down.
		 */
		private void demonbane(int percentOnDemon)
		{
			int percent = demon ? percentOnDemon : 5;
			for (Stat stat : new Stat[]{Stat.STRENGTH, Stat.ATTACK, Stat.DEFENCE})
			{
				lower(stat, full(stat) * percent / 100 + 1);
			}
		}

		/**
		 * "Bandos godsword": as many levels as the damage. What is over goes on to the next stat, but only once "the
		 * current stat that is being drained" is at 0. (Prayer comes after Strength: the monsters of the table have none.)
		 */
		private void godsword(int damage)
		{
			int left = damage;
			for (Stat stat : new Stat[]{Stat.DEFENCE, Stat.STRENGTH, Stat.ATTACK, Stat.MAGIC, Stat.RANGED})
			{
				int before = now(stat);
				lower(stat, left);
				left -= before - now(stat);
				if (now(stat) > 0)
				{
					// nothing is over, or a cap holds this one, or the table does not give it
					return;
				}
			}
		}

		/**
		 * "Tonalztics of Ralos": an eighth of the Magic level off the Defence, for each hit that deals damage; it hits twice
		 * at the most. The page does not say if of the full Magic level, nor how it is rounded: of the one it has at that
		 * moment, down.
		 */
		private void tonalztics(int hits)
		{
			// with no Magic level in the table there is no telling how much: nothing
			if (now(Stat.MAGIC) < StyleData.UNKNOWN_LEVEL)
			{
				lower(Stat.DEFENCE, Math.min(2, hits) * (now(Stat.MAGIC) / 8));
			}
		}

		/**
		 * "Accursed sceptre": Defence and Magic, "to a total de-buff of 15%". The numbers of "Yama/Strategies" are 85% of
		 * the full level, rounded down. A level already under that stays.
		 */
		private void accursedSceptre()
		{
			for (Stat stat : new Stat[]{Stat.DEFENCE, Stat.MAGIC})
			{
				lower(stat, now(stat) - full(stat) * 85 / 100);
			}
		}

		/** "Seercull", "Bone dagger", "Dorgeshuun crossbow": the damage, off a level that is not lowered yet. */
		private void onlyFromFull(Stat stat, int damage)
		{
			if (now(stat) >= full(stat))
			{
				lower(stat, damage);
			}
		}

		/**
		 * "Barrelchest anchor": a tenth of the damage off one stat, the first of these that is not at 1 already. The page
		 * does not say if it can take one to 0, nor how the tenth is rounded: here it leaves 1, and rounds down.
		 */
		private void anchor(int damage)
		{
			for (Stat stat : new Stat[]{Stat.DEFENCE, Stat.ATTACK, Stat.RANGED, Stat.MAGIC})
			{
				if (now(stat) > 1)
				{
					lower(stat, Math.min(damage / 10, now(stat) - 1));
					return;
				}
			}
		}

		/**
		 * "Eye of Ayak": the damage off the magic defence bonus, down to 0; a negative one stays. "Archive Guardian": immune
		 * "if the damage dealt is less than half of its magic defence", here of the bonus it has at that moment.
		 */
		private void eyeOfAyak(int damage)
		{
			boolean tooLittle = archiveGuardian && 2 * damage < now.magicDefence;
			if (now.magicDefence > 0 && !tooLittle)
			{
				now.magicDefence = Math.max(0, now.magicDefence - damage);
			}
		}
	}

	private static Map<SpecialWeapon, Drain> drains()
	{
		Map<SpecialWeapon, Drain> drains = new EnumMap<>(SpecialWeapon.class);
		drains.put(SpecialWeapon.DRAGON_WARHAMMER, (target, hit) -> target.hammer(30));
		drains.put(SpecialWeapon.ELDER_MAUL, (target, hit) -> target.hammer(35));
		drains.put(SpecialWeapon.DARKLIGHT, (target, hit) -> target.demonbane(10));
		drains.put(SpecialWeapon.ARCLIGHT, (target, hit) -> target.demonbane(10));
		drains.put(SpecialWeapon.EMBERLIGHT, (target, hit) -> target.demonbane(15));
		drains.put(SpecialWeapon.BANDOS_GODSWORD, Target::godsword);
		drains.put(SpecialWeapon.TONALZTICS_OF_RALOS, Target::tonalztics);
		drains.put(SpecialWeapon.ACCURSED_SCEPTRE, (target, hit) -> target.accursedSceptre());
		drains.put(SpecialWeapon.SEERCULL, (target, hit) -> target.onlyFromFull(Stat.MAGIC, hit));
		drains.put(SpecialWeapon.BONE_DAGGER, (target, hit) -> target.onlyFromFull(Stat.DEFENCE, hit));
		drains.put(SpecialWeapon.DORGESHUUN_CROSSBOW, (target, hit) -> target.onlyFromFull(Stat.DEFENCE, hit));
		drains.put(SpecialWeapon.BARRELCHEST_ANCHOR, Target::anchor);
		drains.put(SpecialWeapon.EYE_OF_AYAK, Target::eyeOfAyak);
		return Collections.unmodifiableMap(drains);
	}

	private static Map<SpecialWeapon, Drain> drainsOnTekton()
	{
		Map<SpecialWeapon, Drain> drains = new EnumMap<>(SpecialWeapon.class);
		// "Tekton", "Dragon warhammer", "Elder maul": one that fails takes 5% of his Defence. The pages do not say of which
		// level nor how it is rounded: of the one he has at that moment, down, as when they land.
		drains.put(SpecialWeapon.DRAGON_WARHAMMER, (target, hit) -> target.hammer(hit > 0 ? 30 : 5));
		drains.put(SpecialWeapon.ELDER_MAUL, (target, hit) -> target.hammer(hit > 0 ? 35 : 5));
		// "Tekton": "a minimum of 10 defence levels, regardless of whether it hits"
		drains.put(SpecialWeapon.BANDOS_GODSWORD, (target, hit) -> target.godsword(Math.max(10, hit)));
		return Collections.unmodifiableMap(drains);
	}

	private static Map<Integer, IntUnaryOperator> leastDefence()
	{
		IntUnaryOperator notLowered = full -> full;
		// The pages only have whole numbers, and do not give how another base is rounded: down, as the rest.
		IntUnaryOperator archive = full -> full * ARCHIVE_CAP_PERCENT / 100;
		Map<Integer, IntUnaryOperator> least = new HashMap<>();
		// "Verzik Vitur": "Her defence cannot be lowered"
		put(least, notLowered, 8369, 8370, 8371, 8372, 8373, 8374, 8375);
		put(least, notLowered, 10830, 10831, 10832, 10833, 10834, 10835, 10836);
		put(least, notLowered, 10847, 10848, 10849, 10850, 10851, 10852, 10853);
		// "Vardorvis/Strategies"
		put(least, notLowered, 12223, 12224, 12228, 12425, 12426, 13656);
		// "Sotetseg"
		put(least, atLeast(100), 8387, 8388, 10864, 10865, 10867, 10868);
		// "The Nightmare", "Phosani's Nightmare/Strategies"
		put(least, atLeast(120), NIGHTMARE);
		put(least, atLeast(120), PHOSANIS_NIGHTMARE);
		// "Tombs of Amascut/Strategies": Akkha
		put(least, atLeast(70), 11789, 11790, 11791, 11792, 11793, 11794, 11795, 11796);
		// "Ba-Ba"
		put(least, atLeast(60), 11778, 11779, 11780);
		// "Kephri"
		put(least, atLeast(60), 11719, 11720, 11721);
		// "Zebak"
		put(least, atLeast(50), 11730, 11732, 11733);
		// "Obelisk"
		put(least, atLeast(60), 11750, 11751, 11752);
		// "Elidinis' Warden", "Tumeken's Warden": the third phase, enraged or not
		put(least, atLeast(120), 11761, 11762, 11763, 11764);
		// "Nex/Strategies"
		put(least, atMostOff(10), 11278, 11279, 11280, 11281, 11282);
		// "Araxxor/Strategies": enraged, from his higher level
		put(least, atMostOff(45), 13668);
		// "The Hueycoatl/Strategies": head, tail and body
		put(least, atMostOff(5), 14009, 14010, 14011, 14012, 14013, 14014, 14015, 14017);
		// "Yama"
		put(least, atMostOff(80), 14176);
		// "Phantom Muspah/Strategies"
		put(least, atLeast(125), 12077, 12078, 12079, 12080, 12082);
		// "Doom of Mokhaiotl/Strategies"
		put(least, atMostOff(30), 14707, 14708, 14709);
		// "Fragment of Seren Speed-Trialist"
		put(least, atLeast(60), 8917, 8918, 8919, 8920);
		// "Menaphite Akh"
		put(least, atLeast(100), 11492);
		// "The Fractured Archive/Strategies": the Archive Guardian, Bork, Ezekiel, Moia, Xarth and Ocellus's first phase
		put(least, archive, ARCHIVE_GUARDIAN);
		put(least, archive, 16640, 16652, 16667, 16684, 16673, 16674);
		// His third phase; its last quadrant sets his Defence to 166, "which can be lowered to 150"
		put(least, full -> full == 166 ? 150 : archive.applyAsInt(full), 16677);
		return Collections.unmodifiableMap(least);
	}

	private static IntUnaryOperator atLeast(int level)
	{
		return full -> Math.min(full, level);
	}

	private static IntUnaryOperator atMostOff(int levels)
	{
		return full -> Math.max(0, full - levels);
	}

	private static Map<Integer, Integer> restoreTicks()
	{
		Map<Integer, Integer> ticks = new HashMap<>();
		// "Corporeal Beast/Strategies"
		put(ticks, 20, CORPOREAL_BEAST);
		// "Phosani's Nightmare/Strategies"
		put(ticks, 5, PHOSANIS_NIGHTMARE);
		// The Chambers of Xeric, by the list that the pages of these monsters quote
		put(ticks, 8, 7569, 7570, 7571, 7572); // Guardians
		put(ticks, 15, 7561, 7562, 7563); // Muttadiles
		put(ticks, 10, 7566, 7567); // Vasa Nistirio
		put(ticks, 9, 7568); // Glowing crystal
		put(ticks, 15, TEKTON);
		put(ticks, 20, 7573, 7574); // Lizardman shamans
		put(ticks, 25, 7604, 7605, 7606); // Skeletal Mystics
		put(ticks, 1, 7576, 7577, 7578, 7579); // Jewelled Crabs
		put(ticks, 10, 7530, 7531, 7532); // Vespula
		put(ticks, 45, 7533); // Abyssal portal
		put(ticks, 10000, 7534, 7535, 7536, 7537); // Lux grubs, "i.e. never"
		put(ticks, 16, 7538); // Vespine soldier, in flight
		put(ticks, 10000, 7539); // Vespine soldier on foot, "i.e. never"
		return Collections.unmodifiableMap(ticks);
	}

	private static <T> void put(Map<Integer, T> table, T value, int... npcIds)
	{
		for (int npcId : npcIds)
		{
			table.put(npcId, value);
		}
	}

	private static boolean isOneOf(int npcId, int... npcIds)
	{
		for (int id : npcIds)
		{
			if (id == npcId)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * A special attack that landed on this tick, not before the last one added. One that lowers nothing is not kept.
	 *
	 * @param hit its damage; for the Elder maul 1 or 0, whether it dealt any; for the Tonalztics of Ralos how many of its
	 * hits landed. "Damage per second/Melee": an attack that lands deals 1 or more, so one of 0 failed.
	 * @param tekton whether the monster is Tekton
	 */
	void add(SpecialWeapon weapon, int hit, boolean tekton, int tick)
	{
		if (weapon == null)
		{
			return;
		}
		Drain drain = tekton ? DRAINS_ON_TEKTON.get(weapon) : null;
		// a tenth of less than 10 is nothing
		int least = weapon == SpecialWeapon.BARRELCHEST_ANCHOR ? 10 : 1;
		if (drain == null && hit >= least)
		{
			drain = DRAINS.get(weapon);
		}
		if (drain != null)
		{
			specials.add(new Special(drain, hit, tick));
		}
	}

	/** The same on the tick of the last one kept. */
	void add(SpecialWeapon weapon, int hit, boolean tekton)
	{
		add(weapon, hit, tekton, lastTick());
	}

	/**
	 * Its Defence level is full again on this tick, and nothing else is: "any drained Defence levels will be restored after a
	 * screech, though defence bonuses will remain", nor "its magic level" ("Maggot King/Strategies").
	 */
	void defenceBack(int tick)
	{
		specials.add(new Special((target, hit) -> target.now.defence = target.full.defence, 0, tick));
	}

	/** The levels are full again after the ones added so far: their minute starts with the next one. */
	void levelsBack()
	{
		beforeFull = specials.size();
	}

	boolean none()
	{
		return specials.isEmpty();
	}

	/** The tick of the last one kept, 0 for none. */
	int lastTick()
	{
		return none() ? 0 : specials.get(specials.size() - 1).tick;
	}

	/**
	 * The levels the monster is left with, in a new object. Each special attack lands on what the ones before left and what
	 * came back until its tick, that tick included.
	 *
	 * @param floor the least its Defence can be left with
	 * @param npcId the NPC, for the pace its levels come back at; -1 when none of them does
	 * @param ticksSinceLast the ticks since the last special attack
	 */
	Levels apply(Levels full, boolean demon, int floor, int npcId, int ticksSinceLast)
	{
		return apply(new Target(full, demon, floor, isOneOf(npcId, ARCHIVE_GUARDIAN)), npcId, ticksSinceLast);
	}

	/** The same with nothing coming back. */
	Levels apply(Levels full, boolean demon, int floor)
	{
		return apply(full, demon, floor, -1, 0);
	}

	/** The same for a monster of which only these are known. */
	Levels apply(int defence, int magic, int magicDefence, boolean demon, int floor)
	{
		Levels full = new Levels();
		full.attack = StyleData.UNKNOWN_LEVEL;
		full.strength = StyleData.UNKNOWN_LEVEL;
		full.ranged = StyleData.UNKNOWN_LEVEL;
		full.defence = defence;
		full.magic = magic;
		full.magicDefence = magicDefence;
		return apply(full, demon, floor);
	}

	private Levels apply(Target target, int npcId, int ticksSinceLast)
	{
		// No page says if a monster's minute starts with the drain or runs on its own: it is counted from the first
		// special attack, and once for all the levels.
		int first = specials.size() > beforeFull ? specials.get(beforeFull).tick : lastTick();
		int back = 0;
		for (Special special : specials)
		{
			int due = recovered(npcId, Math.max(0, special.tick - first));
			target.restore(due - back);
			back = due;
			special.drain.land(target, special.hit);
		}
		int due = recovered(npcId, lastTick() - first + Math.max(0, ticksSinceLast));
		target.restore(due - back);
		return target.now;
	}

	/**
	 * The levels a monster of the table is left with: {@code full} itself when nothing lowered it, or in a fight that takes
	 * no drain. An NPC can use the row of another id: the higher least Defence of the two holds.
	 */
	static Levels left(StyleData.Monster monster, int npcId, Levels full, DefenceDrains drains, int ticksSinceLast)
	{
		if (drains == null || drains.none() || immune(monster) || immune(npcId))
		{
			return full;
		}
		// "Araxxor/Strategies": his levels go up when he is enraged, and what he had lost carries over. The special attacks
		// land on the levels he has before that, as they are used from the start of the fight.
		Levels base = monster.araxxorEnrage ? CoxScaling.levels(monster, null) : full;
		int floor = Math.max(floor(monster.id, base.defence), floor(npcId, base.defence));
		boolean archiveGuardian = isOneOf(monster.id, ARCHIVE_GUARDIAN) || isOneOf(npcId, ARCHIVE_GUARDIAN);
		Levels left = drains.apply(new Target(base, monster.demon, floor, archiveGuardian), npcId, ticksSinceLast);
		if (base != full)
		{
			for (Stat stat : Stat.values())
			{
				int gained = stat.getter.applyAsInt(full) - stat.getter.applyAsInt(base);
				stat.setter.accept(left, stat.getter.applyAsInt(left) + gained);
			}
		}
		return left;
	}

	/**
	 * The least Defence the monster of this id can be left with, from its full level: that level when nothing lowers it, 0
	 * when it has no cap. "Temporary skill drain": most have none.
	 */
	static int floor(int npcId, int defence)
	{
		IntUnaryOperator least = LEAST_DEFENCE.get(npcId);
		return least == null ? 0 : least.applyAsInt(defence);
	}

	/** Whether the fight takes no drain at all. */
	static boolean immune(StyleData.Monster monster)
	{
		// "Awakener's orb": the awakened bosses of Desert Treasure II "are now immune to stat drains"
		return monster != null && (monster.awakened || immune(monster.id));
	}

	/** The same by the id alone, which does not tell an awakened boss. */
	static boolean immune(int npcId)
	{
		// "Moons of Peril/Strategies": the three Moons. "Demonic Brutus". ("Temporary skill drain" also names the contracts
		// of Yama, but "Yama" has the drains act in them.)
		return isOneOf(npcId, 13011, 13012, 13013, 15628, 15629);
	}

	/** Whether the monster lies dead in this form: the next time it is up is another kill. */
	static boolean dead(int npcId)
	{
		return isOneOf(npcId, DEAD);
	}

	/** Whether the monster has its full levels again as it goes from one form to the other. */
	static boolean resets(int oldId, int newId)
	{
		for (int[][] change : RESETS)
		{
			if (isOneOf(oldId, change[0]) && isOneOf(newId, change[1]))
			{
				return true;
			}
		}
		for (int[][] phases : PHASES)
		{
			int from = phase(phases, oldId);
			int to = phase(phases, newId);
			if (from >= 0 && to >= 0)
			{
				return from != to;
			}
		}
		return false;
	}

	/** Which of the phases the id is in, -1 for none. */
	private static int phase(int[][] phases, int npcId)
	{
		for (int i = 0; i < phases.length; i++)
		{
			if (isOneOf(npcId, phases[i]))
			{
				return i;
			}
		}
		return -1;
	}

	/** How many levels of each lowered stat come back in so many ticks; none for an id of -1. */
	static int recovered(int npcId, int ticks)
	{
		if (npcId < 0 || ticks <= 0)
		{
			return 0;
		}
		if (isOneOf(npcId, NIGHTMARE))
		{
			// "The Nightmare": "20 per minute". All at once: by "Phosani's Nightmare/Strategies", hers come one by one
			// "instead of every minute"
			return ticks / STANDARD_RESTORE_TICKS * 20;
		}
		// "Tombs of Amascut/Strategies": Akkha's come back "significantly faster", but no page gives a number: he has the
		// standard pace, as every monster that is not in the table.
		return ticks / RESTORE_TICKS.getOrDefault(npcId, STANDARD_RESTORE_TICKS);
	}

	/**
	 * Whether its drains still count when the player sees it again within {@link #KEPT_OUT_OF_SIGHT_TICKS}: the Corporeal
	 * Beast's, whose levels come back at the same pace with the room empty, and those of the ones that go out of sight in the
	 * middle of the fight.
	 */
	static boolean keptOutOfSight(int npcId)
	{
		return npcId == CORPOREAL_BEAST || npcId == YAMA || isOneOf(npcId, AWAY_FOR_A_MOMENT);
	}

	static boolean tekton(int npcId)
	{
		return isOneOf(npcId, TEKTON);
	}

	/** The Pestilent Bloat, in normal, Entry and Hard Mode. */
	static boolean bloat(int npcId)
	{
		return isOneOf(npcId, 8359, 10812, 10813);
	}

	/** Whether the Bloat that shut down on that tick has stomped by now, "restoring any drained Defence levels". */
	static boolean bloatStomps(int shutDownTick, int tick)
	{
		return tick - shutDownTick >= BLOAT_STOMP_TICKS;
	}
}
