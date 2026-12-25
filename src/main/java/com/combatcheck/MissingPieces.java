/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.DoubleStream;

/**
 * The pieces of a switch still to put on and to take off, chosen by the damage they add to the monster fought, and how much
 * they add together. With no monster, or nothing to say of the damage, they are the ones {@link SwitchSet} tells by their
 * bonuses.
 */
final class MissingPieces
{
	/** Two figures whose ratio is this close to 1 are the same one. */
	private static final double SAME = 1e-9;
	/** What adds less than this share is not asked for: it would read "+0.0%". */
	private static final double LEAST = 0.0005;
	/** How many slots are gone over at the most from each start: all of them two or three times is enough for nearly every one. */
	private static final int STEPS = 8 * SwitchSet.SLOTS;

	/**
	 * What adds more together than piece by piece: the Void, the set that goes with the weapon in hand, and Inquisitor's. And
	 * the Salve amulets, next to which a Slayer helmet adds nothing (OSRS Wiki, Salve amulet).
	 */
	private enum Family
	{
		VOID, OWN_SET, INQUISITOR, SALVE
	}

	/** What a set of worn pieces deals to the monster fought, per tick; below 0 when it cannot be worked out. */
	interface Damage
	{
		/** With the player's levels and the monster as they are at this moment. Below 0 too for an effect not counted. */
		double now(SwitchSet.Piece[] worn);

		/** With the monster as it usually is, at the levels of now. NaN when the pieces have an effect that is not weighed. */
		double usual(SwitchSet.Piece[] worn);

		/** With the monster as it usually is, at the player's own levels and at each one a potion takes them through. */
		double[] byLevel(SwitchSet.Piece[] worn);

		/** Whether a potion has the levels the weapon hits with above the player's own. */
		boolean potion();
	}

	/** The items carried to put on, in inventory order. */
	final List<Integer> missing = new ArrayList<>();
	/** The worn items to take off, in slot order. */
	final List<Integer> off = new ArrayList<>();
	/** What is worn once all that is done, by slot. */
	final SwitchSet.Piece[] finished;
	/** How much more the finished switch deals, in percent; NaN when that is not known. */
	final double gain;

	private MissingPieces(SwitchSet.Piece[] worn, List<SwitchSet.Piece> carried, SwitchSet.Piece[] finished, Damage damage)
	{
		this.finished = finished;
		for (SwitchSet.Piece p : carried)
		{
			if (finished[p.slot] == p)
			{
				missing.add(p.itemId);
			}
		}
		for (int slot = 0; slot < finished.length; slot++)
		{
			if (finished[slot] == null && worn[slot] != null)
			{
				off.add(worn[slot].itemId);
			}
		}
		gain = damage == null || missing.isEmpty() && off.isEmpty() ? Double.NaN
			: SetCalc.gain(damage.now(worn), damage.now(finished));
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
		SwitchSet.Piece[] finished = SwitchSet.after(combatClass, meleeType, worn, carried);
		for (int slot = 0; slot < worn.length; slot++)
		{
			if (finished[slot] == null && !takeOff)
			{
				finished[slot] = worn[slot];
			}
		}
		if (damage != null && combatClass != null)
		{
			finished = new Search(combatClass, meleeType, worn, carried, takeOff, damage).finished(finished);
		}
		return new MissingPieces(worn, carried, finished, damage);
	}

	/** The switch that deals the most to the monster, of all that the pieces worn and carried make. */
	private static final class Search
	{
		private final String combatClass;
		private final String meleeType;
		private final SwitchSet.Piece[] worn;
		private final List<SwitchSet.Piece> carried;
		private final boolean takeOff;
		private final Damage damage;
		/** Whether a Salve amulet works against the monster, worn or carried. */
		private final boolean salve;
		/** What each slot can hold in the end: first what it holds now, null for nothing. */
		private final List<List<SwitchSet.Piece>> choices = new ArrayList<>();
		/** What each switch gone through deals: the ways to finish one have many in common. */
		private final Map<List<SwitchSet.Piece>, Deals> known = new HashMap<>();

		Search(String combatClass, String meleeType, SwitchSet.Piece[] worn, List<SwitchSet.Piece> carried, boolean takeOff,
			Damage damage)
		{
			this.combatClass = combatClass;
			this.meleeType = meleeType;
			this.worn = worn;
			this.carried = carried;
			this.takeOff = takeOff;
			this.damage = damage;
			salve = SwitchSet.salveWorks(worn, carried);
			for (int slot = 0; slot < worn.length; slot++)
			{
				choices.add(choices(slot));
			}
		}

		/**
		 * From each switch to start with, every slot takes whichever of its pieces deals the most next to the others, over and
		 * over. The one that deals the most in the end stands, without what adds next to nothing.
		 */
		SwitchSet.Piece[] finished(SwitchSet.Piece[] byBonuses)
		{
			SwitchSet.Piece[] best = null;
			for (SwitchSet.Piece[] start : starts(byBonuses))
			{
				SwitchSet.Piece[] done = climbed(start);
				if (best == null || against(done, best, SAME) > 1 + SAME)
				{
					best = done;
				}
			}
			return worthIt(best);
		}

		private List<SwitchSet.Piece> choices(int slot)
		{
			SwitchSet.Piece on = worn[slot];
			List<SwitchSet.Piece> of = new ArrayList<>();
			of.add(on);
			SwitchSet.Piece weapon = worn[SwitchSet.WEAPON];
			if (slot == SwitchSet.WEAPON || slot == SwitchSet.AMMO || slot == SwitchSet.SHIELD && weapon != null && weapon.twoHanded)
			{
				return of;
			}
			double least = on == null ? 0 : least(on);
			if (on != null && takeOff && least == 0 && !on.carriedForUse && holdsBack(on))
			{
				of.add(null);
			}
			for (SwitchSet.Piece p : carried)
			{
				if (p.slot == slot && !p.carriedForUse && offers(p) && p.setBonus >= least
					&& !(on != null && SetEffects.keptOver(on.name, p.name))
					&& of.stream().noneMatch(other -> other != null && other.itemId == p.itemId))
				{
					of.add(p);
				}
			}
			return of;
		}

		/**
		 * The least effect a carried piece needs to take the place of a worn one, 0 for none. A set worn whole stays on whatever
		 * it deals, but for the pieces of the Elite Void; and one worn for something no figure tells, but for a set's piece.
		 */
		private double least(SwitchSet.Piece on)
		{
			Family set = family(on);
			boolean whole = (set == Family.VOID || set == Family.OWN_SET) && (SetEffects.wornForMore(on) || carried.stream()
				.noneMatch(p -> family(p) == set && (worn[p.slot] == null || family(worn[p.slot]) != set)));
			return whole ? Math.nextUp(on.setBonus)
				: SwitchSet.keeps(on, salve) && on.setBonus < SetEffects.NECKLACE ? SetEffects.VOID_PIECE : 0;
		}

		/** Whether a carried piece has a bonus or an effect for the weapon in hand. */
		private boolean offers(SwitchSet.Piece p)
		{
			return p.setBonus > 0 || SetEffects.EFARITAYS_AID.equals(p.name) || bonuses(p).anyMatch(bonus -> bonus > 0);
		}

		/** Whether a worn piece has a bonus below 0 for the weapon in hand: an empty slot may do more. */
		private boolean holdsBack(SwitchSet.Piece on)
		{
			return bonuses(on).anyMatch(bonus -> bonus < 0);
		}

		private DoubleStream bonuses(SwitchSet.Piece p)
		{
			return StyleCalc.MAGIC.equals(combatClass) ? DoubleStream.of(p.magic, p.magicDamage)
				: StyleCalc.RANGED.equals(combatClass) ? DoubleStream.of(p.ranged, p.rangedStrength)
				: DoubleStream.of(p.stab, p.slash, p.crush, p.strength);
		}

		/**
		 * The switches to start from: the one the bonuses give and what is worn; then, as a set may only be worth it whole and
		 * a Salve amulet with another helmet, the first of them with no set and no such amulet, and with each one alone.
		 */
		private List<SwitchSet.Piece[]> starts(SwitchSet.Piece[] byBonuses)
		{
			SwitchSet.Piece[] first = worn.clone();
			SwitchSet.Piece[] asWorn = worn.clone();
			SwitchSet.Piece[] none = worn.clone();
			Set<Family> families = EnumSet.noneOf(Family.class);
			for (int slot = 0; slot < worn.length; slot++)
			{
				List<SwitchSet.Piece> of = choices.get(slot);
				SwitchSet.Piece p = byBonuses[slot];
				if (p != null && always(p))
				{
					// put on whatever it deals
					first[slot] = asWorn[slot] = none[slot] = p;
				}
				else if (of.size() > 1)
				{
					first[slot] = of.contains(p) ? p : worn[slot];
					SwitchSet.Piece plain = highest(slot, null);
					none[slot] = first[slot] == null || family(first[slot]) == null ? first[slot]
						: plain != null || of.contains(null) ? plain : worn[slot];
					of.stream().filter(o -> o != null && family(o) != null).forEach(o -> families.add(family(o)));
				}
			}
			List<SwitchSet.Piece[]> starts = new ArrayList<>(Arrays.asList(first, asWorn));
			if (!families.isEmpty())
			{
				starts.add(none);
			}
			for (Family family : families)
			{
				SwitchSet.Piece[] with = none.clone();
				for (int slot = 0; slot < with.length; slot++)
				{
					SwitchSet.Piece of = with[slot] != null && always(with[slot]) ? null : highest(slot, family);
					with[slot] = of == null ? with[slot] : of;
				}
				starts.add(with);
			}
			return starts;
		}

		/** The choice for a slot with the highest bonuses of a family, or of none for null; null when there is no such piece. */
		private SwitchSet.Piece highest(int slot, Family family)
		{
			SwitchSet.Piece highest = null;
			for (SwitchSet.Piece p : choices.get(slot))
			{
				if (p != null && family(p) == family && (highest == null
					|| p.score(combatClass, meleeType) > highest.score(combatClass, meleeType)))
				{
					highest = p;
				}
			}
			return highest;
		}

		private SwitchSet.Piece[] climbed(SwitchSet.Piece[] start)
		{
			SwitchSet.Piece[] done = start;
			// until every slot was gone over with nothing changed
			int same = 0;
			for (int step = 0; same < done.length && step < STEPS; step++)
			{
				int slot = step % done.length;
				SwitchSet.Piece before = done[slot];
				for (SwitchSet.Piece p : before != null && always(before) ? Arrays.asList(before) : choices.get(slot))
				{
					SwitchSet.Piece[] with = with(done, slot, p);
					if (p != done[slot] && against(with, done, SAME) > 1 + SAME)
					{
						done = with;
					}
				}
				same = done[slot] == before ? same + 1 : 1;
			}
			return done;
		}

		/** A switch without the changes that add next to nothing, the one that adds the least undone first. */
		private SwitchSet.Piece[] worthIt(SwitchSet.Piece[] done)
		{
			SwitchSet.Piece[] most = null;
			for (int slot = 0; slot < done.length; slot++)
			{
				if (done[slot] != worn[slot] && (done[slot] == null || !always(done[slot])))
				{
					SwitchSet.Piece[] without = with(done, slot, worn[slot]);
					if (most == null || against(without, most, SAME) > 1 + SAME)
					{
						most = without;
					}
				}
			}
			// where nothing can be said of the two, the bonuses stand
			return most != null && against(done, most, LEAST) < 1 + LEAST ? worthIt(most) : done;
		}

		private static SwitchSet.Piece[] with(SwitchSet.Piece[] pieces, int slot, SwitchSet.Piece p)
		{
			SwitchSet.Piece[] with = pieces.clone();
			with[slot] = p;
			return with;
		}

		/**
		 * What one switch deals for each point of another; NaN when they cannot be compared. With no potion on, at the levels of
		 * now, unless they deal the same at them. With one, over all the levels it goes through: a point of strength raises the
		 * max hit at one level and not at the next, and judged by the levels of now a piece would come and go as the potion
		 * wears off.
		 */
		private double against(SwitchSet.Piece[] one, SwitchSet.Piece[] other, double same)
		{
			Deals first = deals(one);
			Deals second = deals(other);
			if (Double.isNaN(first.now) || Double.isNaN(second.now))
			{
				return Double.NaN;
			}
			if (first.now < 0 != second.now < 0)
			{
				// one of them alone has a figure now
				return first.now < 0 ? 0 : Double.POSITIVE_INFINITY;
			}
			if (!damage.potion() && first.now >= 0 && differ(first.now, second.now, same))
			{
				return first.now / second.now;
			}
			double a = 0;
			double b = 0;
			int both = 0;
			int more = 0;
			for (int level = 0; level < first.byLevel().length; level++)
			{
				boolean has = first.byLevel()[level] >= 0;
				boolean otherHas = second.byLevel()[level] >= 0;
				if (has && otherHas)
				{
					a += first.byLevel()[level];
					b += second.byLevel()[level];
					both++;
				}
				more += (has ? 1 : 0) - (otherHas ? 1 : 0);
			}
			if (more != 0 && !differ(a, b, same))
			{
				// where they deal the same, the one with a figure at more of the levels
				return more > 0 ? Double.POSITIVE_INFINITY : 0;
			}
			// two that deal nothing are the same
			return both == 0 ? Double.NaN : a == b ? 1 : a / b;
		}

		private static boolean differ(double a, double b, double same)
		{
			return Math.abs(a - b) > same * Math.max(a, b);
		}

		private Deals deals(SwitchSet.Piece[] pieces)
		{
			return known.computeIfAbsent(Arrays.asList(pieces), of -> new Deals(damage, pieces));
		}
	}

	/** What one switch deals: at the levels of now, and by level the first time that is asked for. */
	private static final class Deals
	{
		private final Damage damage;
		private final SwitchSet.Piece[] pieces;
		final double now;
		private double[] byLevel;

		Deals(Damage damage, SwitchSet.Piece[] pieces)
		{
			this.damage = damage;
			this.pieces = pieces;
			now = damage.usual(pieces);
		}

		double[] byLevel()
		{
			if (byLevel == null)
			{
				byLevel = damage.byLevel(pieces);
			}
			return byLevel;
		}
	}

	/** The family a piece belongs to with the weapon in hand and this monster, or null. */
	private static Family family(SwitchSet.Piece p)
	{
		if (p.setBonus >= SetEffects.VOID_PIECE)
		{
			return p.name.toLowerCase(Locale.ROOT).contains("void ") ? Family.VOID : Family.OWN_SET;
		}
		return p.salve > 0 && p.setBonus >= SetEffects.TASK_PIECE ? Family.SALVE
			: p.inquisitor > 0 && p.setBonus > 0 ? Family.INQUISITOR : null;
	}

	/** A set worn for more than its damage; and a blessing, put on for its prayer bonus, into a slot nothing else uses. */
	private static boolean always(SwitchSet.Piece p)
	{
		return p.blessing || SetEffects.wornForMore(p);
	}
}
