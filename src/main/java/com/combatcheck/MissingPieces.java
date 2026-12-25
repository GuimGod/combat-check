/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What is left of a switch ({@link SwitchSet}), without the pieces to put on or to take off that would not add any damage to
 * the monster fought, and how much the rest add together.
 */
final class MissingPieces
{
	/** Two figures whose ratio is this close to 1 are the same one. */
	private static final double SAME = 1e-9;
	/** What the pieces ranked by an effect are told apart by, besides their slot: the Salve amulets. */
	private static final int SALVE = -1;
	/** And the sets: the Void, and the one that goes with the weapon in hand. */
	private static final int VOID = SwitchSet.SLOTS;
	private static final int OWN_SET = VOID + 1;

	/** What a set of worn pieces deals to the monster fought, per tick; below 0 when it cannot be worked out. */
	interface Damage
	{
		/** With the player's levels and the monster as they are at this moment. */
		double now(SwitchSet.Piece[] worn);

		/**
		 * With the monster as it usually is: first at the levels of now, then at the player's own and at each one a potion
		 * takes them through. NaN when the pieces have an effect that is not counted.
		 */
		double[] byLevel(SwitchSet.Piece[] worn);

		/** Whether a potion has the levels the weapon hits with above the player's own. */
		boolean potion();
	}

	/** The items carried to put on, in inventory order. */
	final List<Integer> missing;
	/** The worn items to take off, in slot order. */
	final List<Integer> off;
	/** How much more the finished switch deals, in percent; NaN when that is not known. */
	final double gain;

	private MissingPieces(List<Integer> missing, List<Integer> off, double gain)
	{
		this.missing = missing;
		this.off = off;
		this.gain = gain;
	}

	/**
	 * @param worn    the worn piece of each slot, null for an empty one
	 * @param carried the equippable items in the inventory, in its order
	 * @param takeOff whether a worn piece that holds the weapon back may be taken off
	 * @param damage  null when no monster is fought, or nothing can be said of the damage
	 */
	static MissingPieces find(String combatClass, String meleeType, SwitchSet.Piece[] worn, List<SwitchSet.Piece> carried,
		boolean takeOff, Damage damage)
	{
		return new Search(combatClass, meleeType, worn, takeOff, damage).find(carried);
	}

	private static final class Search
	{
		private final String combatClass;
		private final String meleeType;
		private final SwitchSet.Piece[] worn;
		private final boolean takeOff;
		private final Damage damage;
		/** What each switch gone through deals, by level: the ways to finish one have many in common. */
		private final Map<List<SwitchSet.Piece>, double[]> known = new HashMap<>();

		Search(String combatClass, String meleeType, SwitchSet.Piece[] worn, boolean takeOff, Damage damage)
		{
			this.combatClass = combatClass;
			this.meleeType = meleeType;
			this.worn = worn;
			this.takeOff = takeOff;
			this.damage = damage;
		}

		/**
		 * A Slayer helmet on the task, a Salve amulet against the undead, the Elemental amulet and the Chaos gauntlets are
		 * ranked above any other piece of their slots ({@link SetEffects#TASK_PIECE}), and the pieces of a whole set above
		 * those ({@link SetEffects#VOID_PIECE}). But the helmet adds nothing to the Salve amulet, the two amulets take the same
		 * slot, a set may be worth less than a helmet it leaves no room for, and accuracy can be worth more than the 2 or 3 the
		 * last two add to a spell. So the switch is finished with each way to rank some of them by their effect and the others
		 * like any piece, and the one that deals the most stands. Each way is gone through twice: once with all the pieces worn
		 * for an effect left out together, and once with only one piece at a time, as a single one of them may be worth putting
		 * on.
		 */
		private MissingPieces find(List<SwitchSet.Piece> carried)
		{
			TreeMap<Integer, List<SwitchSet.Piece>> effects = effects(carried);
			int best = 0;
			Left asked = new Left(carried);
			double[] most = null;
			for (int way = 0; damage != null && way < 2 << effects.size(); way++)
			{
				rank(effects, way / 2);
				Left left = new Left(carried);
				double[] deals = deals(withoutSpare(left, way % 2 == 0));
				if (most == null || against(most, deals) < 1 - SAME)
				{
					most = deals;
					best = way / 2;
					asked = left;
				}
			}
			rank(effects, best);
			SwitchSet.Piece[] done = finished(asked);
			List<Integer> missing = SwitchSet.missing(combatClass, meleeType, worn, asked.carried);
			List<Integer> off = new ArrayList<>();
			for (int slot = 0; slot < done.length; slot++)
			{
				if (done[slot] == null && worn[slot] != null)
				{
					off.add(worn[slot].itemId);
				}
			}
			// the pieces are given back ranked as they came
			rank(effects, 0);
			return new MissingPieces(missing, off, damage == null || missing.isEmpty() && off.isEmpty() ? Double.NaN
				: SetCalc.gain(damage.now(worn), damage.now(done)));
		}

		/** Leaves out what is not worth a change of gear; the switch finished with the rest. */
		private SwitchSet.Piece[] withoutSpare(Left left, boolean together)
		{
			SwitchSet.Piece[] done = finished(left);
			for (List<SwitchSet.Piece> spare = spare(done, together); !spare.isEmpty(); spare = spare(done, together))
			{
				for (SwitchSet.Piece p : spare)
				{
					if (worn[p.slot] == p)
					{
						left.staysOn.add(p);
					}
					else
					{
						// not asked for; without it another carried piece may be
						left.carried.remove(p);
					}
				}
				done = finished(left);
			}
			return done;
		}

		/** The pieces ranked by an effect, worn and carried, by what they are told apart by ({@link #effect}). */
		private TreeMap<Integer, List<SwitchSet.Piece>> effects(List<SwitchSet.Piece> carried)
		{
			TreeMap<Integer, List<SwitchSet.Piece>> effects = Stream.concat(Arrays.stream(worn), carried.stream())
				.filter(p -> p != null && p.setBonus >= SetEffects.TASK_PIECE && !SetEffects.wornForMore(p))
				.collect(Collectors.groupingBy(MissingPieces::effect, TreeMap::new, Collectors.toList()));
			// a whole set that is worn stays on: only one with a piece still to be put on is weighed
			effects.keySet().removeIf(set -> set >= VOID && carried.stream().noneMatch(p -> effect(p) == set
				&& (worn[p.slot] == null || effect(worn[p.slot]) != set)));
			return effects;
		}

		/** The worn pieces once every missing one is put on, and off the ones to take off. */
		private SwitchSet.Piece[] finished(Left left)
		{
			SwitchSet.Piece[] done = SwitchSet.after(combatClass, meleeType, worn, left.carried);
			for (int slot = 0; slot < done.length; slot++)
			{
				if (done[slot] == null && (!takeOff || left.staysOn.contains(worn[slot])))
				{
					done[slot] = worn[slot];
				}
			}
			return done;
		}

		/**
		 * What to leave out of the finished switch: of all that can be ({@link #groups}), what it does best without, if it deals
		 * as much or more then, or if it deals less than what is worn ({@link #least}). Empty when all of it is worth the
		 * change, or when nothing can be said of now, with it, without that or as things are.
		 */
		private List<SwitchSet.Piece> spare(SwitchSet.Piece[] done, boolean together)
		{
			List<SwitchSet.Piece> spare = Collections.emptyList();
			double[] most = null;
			for (List<SwitchSet.Piece> group : groups(done, together))
			{
				SwitchSet.Piece[] rest = done.clone();
				group.forEach(p -> rest[p.slot] = worn[p.slot]);
				double[] without = deals(rest);
				if (most == null || against(most, without) < 1 - SAME)
				{
					most = without;
					spare = group;
				}
			}
			double[] all = deals(done);
			double[] least = least(done);
			return most != null && (most[0] >= 0 || least[0] >= 0)
				&& (against(most, all) > 1 - SAME || against(all, least) < 1 - SAME) ? spare : Collections.emptyList();
		}

		/** What the worn pieces deal with the ones put on that are never left out: what the others have to add to. */
		private double[] least(SwitchSet.Piece[] done)
		{
			SwitchSet.Piece[] least = worn.clone();
			for (int slot = 0; slot < done.length; slot++)
			{
				least[slot] = done[slot] != null && always(done[slot]) ? done[slot] : worn[slot];
			}
			return deals(least);
		}

		/** What a switch deals, by level. */
		private double[] deals(SwitchSet.Piece[] pieces)
		{
			return known.computeIfAbsent(Arrays.asList(pieces), of -> damage.byLevel(pieces));
		}

		/**
		 * What may be left out of the finished switch: each piece put on, each one taken off (told by the piece itself, that
		 * stays on), and all the ones worn for an effect together.
		 */
		private List<List<SwitchSet.Piece>> groups(SwitchSet.Piece[] done, boolean together)
		{
			List<List<SwitchSet.Piece>> groups = new ArrayList<>();
			List<SwitchSet.Piece> effects = new ArrayList<>();
			for (int slot = 0; slot < done.length; slot++)
			{
				SwitchSet.Piece p = done[slot];
				if (p == worn[slot] || p != null && always(p))
				{
					continue;
				}
				groups.add(Collections.singletonList(p == null ? worn[slot] : p));
				if (p != null && p.setBonus > 0)
				{
					effects.add(p);
				}
			}
			if (together && effects.size() > 1)
			{
				groups.add(effects);
			}
			return groups;
		}

		/**
		 * What one switch deals for each point of another; NaN when they cannot be compared. With no potion on, at the level of
		 * now, unless they deal the same at it. With one, over all the levels it goes through: a point of strength raises the
		 * max hit at one level and not at the next, and judged by the level of now a piece would come and go as the potion
		 * wears off.
		 */
		private double against(double[] one, double[] other)
		{
			if (Double.isNaN(one[0]) || Double.isNaN(other[0]))
			{
				return Double.NaN;
			}
			if (one[0] < 0 != other[0] < 0)
			{
				// one of them alone has a figure now
				return one[0] < 0 ? 0 : Double.POSITIVE_INFINITY;
			}
			if (!damage.potion() && Math.abs(one[0] / other[0] - 1) > SAME)
			{
				return one[0] / other[0];
			}
			double a = 0;
			double b = 0;
			int more = 0;
			for (int level = 1; level < one.length; level++)
			{
				if (one[level] >= 0 && other[level] >= 0)
				{
					a += one[level];
					b += other[level];
				}
				else
				{
					more += (one[level] >= 0 ? 1 : 0) - (other[level] >= 0 ? 1 : 0);
				}
			}
			// where they deal the same, the one with a figure at more of the levels
			return more == 0 || Math.abs(a / b - 1) > SAME ? a / b : more > 0 ? Double.POSITIVE_INFINITY : 0;
		}
	}

	/** What is still in question of a switch: the pieces that may be put on, and the worn ones that are not taken off. */
	private static final class Left
	{
		final List<SwitchSet.Piece> carried;
		final Collection<SwitchSet.Piece> staysOn = new HashSet<>();

		Left(List<SwitchSet.Piece> carried)
		{
			this.carried = new ArrayList<>(carried);
		}
	}

	/** The slot of a piece; or, for one ranked by its effect, that of the Salve amulets or of the set it is a part of. */
	private static int effect(SwitchSet.Piece p)
	{
		if (p.setBonus >= SetEffects.VOID_PIECE)
		{
			return p.name.toLowerCase(Locale.ROOT).contains("void ") ? VOID : OWN_SET;
		}
		return p.salve > 0 ? SALVE : p.slot;
	}

	/** Ranks the pieces of each effect by it, but those whose bit is in {@code out}: they are like any other of their slot. */
	private static void rank(TreeMap<Integer, List<SwitchSet.Piece>> effects, int out)
	{
		int bit = 1;
		for (Map.Entry<Integer, List<SwitchSet.Piece>> effect : effects.entrySet())
		{
			boolean by = (out & bit) == 0;
			double bonus = effect.getKey() >= VOID ? SetEffects.VOID_PIECE : SetEffects.TASK_PIECE;
			for (SwitchSet.Piece p : effect.getValue())
			{
				if (p.keep != by)
				{
					p.keep = by;
					p.setBonus += by ? bonus : -bonus;
				}
			}
			bit <<= 1;
		}
	}

	/** A set worn for more than its damage; and a blessing, put on for its prayer bonus, into a slot nothing else uses. */
	private static boolean always(SwitchSet.Piece p)
	{
		return p.blessing || SetEffects.wornForMore(p);
	}
}
