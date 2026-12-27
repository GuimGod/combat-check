/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * The bosses that change in the middle of the fight and stay changed, with the same NPC id: Yama, Black Eye Bethel, the
 * Maggot King and the Leviathan; those that get back in it what the special attacks took, but by a change of form ({@link
 * DefenceDrains#resets}); and those that go out of sight in the middle of it ({@link DefenceDrains#keptOutOfSight}). Written
 * from the OSRS Wiki, each rule with the title of its page in quotes, on 2026-12-26.
 */
final class BossPhases
{
	/** What a monster gets back of what was drained. */
	enum Back
	{
		DEFENCE, ALL
	}

	/** "Yama/Strategies": against magic, 60 while the player he fights uses it and 81 in his last phase. */
	private static final int YAMA_LAST = 81;

	/** "Black Eye Bethel": the Defence and the Magic level with the steel, the rune and the dragon scimitar. */
	private static final int[][] BETHEL = {{100, 80}, {85, 68}, {56, 45}};

	/** "Maggot King/Strategies": "when the boss reaches ~305 (~20%) health, it will stop retreating". */
	private static final int KING_STAYS = 305;
	private static final int KING_REGION = 11645;
	/** The middle of the King when he is at the bone wall; two tiles further north when he is away from it. */
	private static final int KING_AT_THE_WALL = 8039;
	/** "Maggot King": at the wall, 400 against magic and a weakness to fire of 5% instead of 80%. */
	private static final int KING_MAGIC_DEFENCE = 400;
	private static final int KING_FIRE = 5;

	/** "The Whisperer/Strategies": at 0 health she heals and "restore any drained stats", the Eye of Ayak's too. */
	private static final Set<Integer> WHISPERER = Set.of(NpcID.WHISPERER, NpcID.WHISPERER_MELEE, NpcID.WHISPERER_QUEST,
		NpcID.WHISPERER_MELEE_QUEST);

	private static final int VASA = 7566;
	private static final int VASA_AT_THE_CRYSTAL = 7567;
	private static final int CRYSTAL = 7568;

	/**
	 * How much more of its health, of 1, one that went out of sight can come back with. With more, it is another life of it: it
	 * died meanwhile, or the fight began again. (Moia comes back with a few hundredths more.)
	 */
	private static final double COMES_BACK_WITH = 0.25;

	private final Supplier<Client> game;

	/** The share of its health, of 1, each was last seen with. */
	private final Map<NPC, Double> seen = new HashMap<>();
	/** The ones out of sight whose fight goes on, by the game's index of each. */
	private final Map<Integer, Away> away = new HashMap<>();
	/** The share of its health each of those back in sight went out of it with. */
	private final Map<NPC, Double> cameBack = new HashMap<>();
	/** The ones in their last phase: a Void Flare that heals him takes none of them back. */
	private final Set<NPC> last = new HashSet<>();
	/** The abyssal pathfinder of the Leviathan's last phase. */
	private NPC light;
	/** The Maggot Kings that screech, and the Whisperers at 0 health. */
	private final Set<NPC> screeching = new HashSet<>();
	private final Set<NPC> down = new HashSet<>();
	/** The crystal Vasa went to died. */
	private boolean crystalDied;
	/** What came back on this tick. */
	private final Map<NPC, Back> back = new IdentityHashMap<>();

	/** One out of sight: what it is, since when, the share of its health it was last seen with, and Yama's last phase. */
	private static final class Away
	{
		private final int npcId;
		private final int tick;
		private final double share;
		private final boolean last;

		private Away(int npcId, int tick, double share, boolean last)
		{
			this.npcId = npcId;
			this.tick = tick;
			this.share = share;
			this.last = last;
		}
	}

	/** @param game the client, which the plugin has only once it is started */
	BossPhases(Supplier<Client> game)
	{
		this.game = game;
	}

	/** Reads the monsters around, once a tick, after the special attacks of the tick are counted; and what each got back. */
	Map<NPC, Back> look(Iterable<? extends NPC> around)
	{
		light = null;
		back.clear();
		for (NPC npc : around)
		{
			if (npc == null)
			{
				continue;
			}
			if (readsHealth(npc.getId()))
			{
				double share = share(npc);
				if (!Double.isNaN(share))
				{
					seen.put(npc, share);
				}
			}
			switch (npc.getId())
			{
				case NpcID.LEVIATHAN_BUFF_NPC:
					light = npc;
					break;
				case NpcID.MAGGOT_KING:
					// "any drained Defence levels will be restored after a screech": what lands during it is gone after it too
					boolean did = screeching.remove(npc);
					if (npc.getAnimation() == AnimationID.MAGGOT_KING_SCREECH)
					{
						did = screeching.add(npc);
					}
					if (did)
					{
						back.put(npc, Back.DEFENCE);
					}
					break;
				case CRYSTAL:
					crystalDied |= dying(npc);
					break;
				default:
					if (WHISPERER.contains(npc.getId()))
					{
						int health = displayed(npc) > 0 ? game.get().getVarbitValue(VarbitID.HPBAR_HUD_HP) : npc.getHealthRatio();
						if (health == 0)
						{
							down.add(npc);
						}
						else if (health > 0 && down.remove(npc))
						{
							back.put(npc, Back.ALL);
						}
					}
			}
		}
		return back;
	}

	private static boolean readsHealth(int npcId)
	{
		return DefenceDrains.keptOutOfSight(npcId) || npcId == NpcID.TRR_PIRATE_CAPTAIN || npcId == NpcID.MAGGOT_KING;
	}

	private static boolean dying(NPC npc)
	{
		return npc.isDead() || npc.getHealthRatio() == 0;
	}

	/** The most hitpoints the game's boss health display shows for this kind of monster; 0 when it shows another or none. */
	private int displayed(NPC npc)
	{
		return game.get().getVarpValue(VarPlayerID.HPBAR_HUD_NPC) == npc.getId() ? game.get().getVarbitValue(VarbitID.HPBAR_HUD_BASEHP) : 0;
	}

	/** The share of its health, of 1: by the boss health display or by the bar over it. NaN while neither shows. */
	private double share(NPC npc)
	{
		int most = displayed(npc);
		if (most > 0)
		{
			return (double) game.get().getVarbitValue(VarbitID.HPBAR_HUD_HP) / most;
		}
		int ratio = npc.getHealthRatio();
		int scale = npc.getHealthScale();
		return ratio >= 0 && scale > 0 ? (double) ratio / scale : Double.NaN;
	}

	/** As it was when the last tick ended: while one goes out of sight, the display may tell of another already. */
	private double lastSeen(NPC npc)
	{
		Double share = seen.get(npc);
		return share == null ? share(npc) : share;
	}

	/** How much of {@code hitpoints} it has, 0 for not known. */
	private int health(NPC npc, int hitpoints)
	{
		double share = lastSeen(npc);
		return Double.isNaN(share) ? 0 : (int) Math.round(share * hitpoints);
	}

	/** Whether the fight with it goes on while it is out of sight, with what was drained of it: it did not die. */
	boolean goesOn(NPC npc)
	{
		// Yama's end shows on the game's display too; that of another may be of the last kill still
		return DefenceDrains.keptOutOfSight(npc.getId()) && !dying(npc) && (npc.getId() != NpcID.YAMA || lastSeen(npc) != 0);
	}

	/**
	 * The indexes of the Yama that went out of sight, when the player is in no instance: he is fought in one, and who dies or
	 * leaves is out of it ("Yama"), so the next one is another fight.
	 */
	Set<Integer> outOfInstances()
	{
		Set<Integer> over = new HashSet<>();
		away.forEach((index, of) ->
		{
			if (of.npcId == NpcID.YAMA)
			{
				over.add(index);
			}
		});
		away.keySet().removeAll(over);
		return over;
	}

	/** In sight, for the first time or again. */
	void spawned(NPC npc, int tick)
	{
		Away before = away.remove(npc.getIndex());
		if (before == null || before.npcId != npc.getId() || tick - before.tick > DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS)
		{
			return;
		}
		if (before.last)
		{
			last.add(npc);
		}
		// a Void Flare heals Yama; and one alive with nothing left was the last kill, still on the game's display
		if (npc.getId() != NpcID.YAMA && npc.getId() != DefenceDrains.CORPOREAL_BEAST && before.share > 0)
		{
			cameBack.put(npc, before.share);
		}
	}

	/** Whether one that came back into sight is another life of it: what was counted on it is not of this one. */
	boolean anotherLife(NPC npc)
	{
		Double went = cameBack.get(npc);
		if (went == null || !(share(npc) > went + COMES_BACK_WITH))
		{
			return false;
		}
		cameBack.remove(npc);
		return true;
	}

	/** Another form, after the one of {@code oldId}. True when it has its levels back by what happened in the fight. */
	boolean changed(NPC npc, int oldId)
	{
		if (npc.getId() == VASA_AT_THE_CRYSTAL)
		{
			crystalDied = false;
		}
		if (npc.getId() != VASA || oldId != VASA_AT_THE_CRYSTAL)
		{
			return false;
		}
		// "Vasa does not restore his Defence and the healing is negated if the crystal dies before Vasa finishes siphoning"
		for (NPC other : game.get().getTopLevelWorldView().npcs())
		{
			crystalDied |= other != null && other.getId() == CRYSTAL && dying(other);
		}
		return !crystalDied;
	}

	/** The levels of the phase its health puts it in: the special attacks lower these. */
	Levels levels(NPC npc, StyleData.Monster row, Levels full)
	{
		Levels l = full.copy();
		switch (row.id)
		{
			case NpcID.YAMA:
				l.magicDefence = lastPhase(npc) ? YAMA_LAST : full.magicDefence;
				return l;
			case NpcID.TRR_PIRATE_CAPTAIN:
				// "upon reaching below 70% health" and "below 40% health"
				int health = health(npc, full.hitpoints);
				int[] now = BETHEL[health <= 0 || health * 10 >= full.hitpoints * 7 ? 0 : health * 10 >= full.hitpoints * 4 ? 1 : 2];
				l.defence = now[0];
				l.magic = now[1];
				return l;
			case NpcID.MAGGOT_KING:
				l.magicDefence = atTheWall(npc, full.hitpoints) ? KING_MAGIC_DEFENCE : full.magicDefence;
				return l;
			default:
				return full;
		}
	}

	/**
	 * The bonuses of the phase it is in, and what the fight does to the hits on it.
	 *
	 * @param passing whether the light of the Leviathan's last phase counts: the pieces are not chosen by it
	 */
	void apply(NPC npc, StyleData.Monster row, SetCalc.Target t, boolean passing)
	{
		switch (Math.abs(row.id))
		{
			case NpcID.YAMA:
				if (lastPhase(npc))
				{
					t.stab = 135;
					t.slash = 108;
					t.crush = 449;
					t.light = 449;
					t.standard = 297;
					t.heavy = 449;
				}
				break;
			case NpcID.MAGGOT_KING:
				t.weaknessSeverity = atTheWall(npc, t.hitpoints) ? KING_FIRE : t.weaknessSeverity;
				break;
			case NpcID.LEVIATHAN:
			case NpcID.LEVIATHAN_QUEST:
				// the light is there from a fifth of his health on, and the last phase is fought in it
				if (passing && light != null)
				{
					// "ranged provides guaranteed hits that deal a minimum of 20% of their maximum, while magic hits roll
					// normally but deal double damage"
					t.pathfinder = true;
					t.magicMultiplier = 2;
				}
				break;
			default:
		}
	}

	/** "Upon reaching 33.3% of his health": 833 of 2,500. It lasts to the end of the fight. */
	private boolean lastPhase(NPC npc)
	{
		double share = lastSeen(npc);
		if (share > 0 && share * 3 <= 1)
		{
			last.add(npc);
		}
		else if (share >= 1)
		{
			last.remove(npc);
		}
		return last.contains(npc);
	}

	/** The Maggot King at the bone wall for good, below a fifth of his health: before that he goes back at the next screech. */
	private boolean atTheWall(NPC npc, int hitpoints)
	{
		int health = health(npc, hitpoints);
		boolean stays = health > 0 && health <= KING_STAYS;
		LocalPoint middle = stays ? npc.getLocalLocation() : null;
		WorldPoint at = middle == null ? null : WorldPoint.fromLocalInstance(game.get(), middle);
		return at != null && at.getRegionID() == KING_REGION && at.getY() <= KING_AT_THE_WALL;
	}

	/** Out of the scene. */
	void gone(NPC npc, int tick)
	{
		crystalDied |= npc.getId() == CRYSTAL && dying(npc);
		if (goesOn(npc))
		{
			away.put(npc.getIndex(), new Away(npc.getId(), tick, lastSeen(npc), last.contains(npc)));
		}
		last.remove(npc);
		seen.remove(npc);
		cameBack.remove(npc);
		screeching.remove(npc);
		down.remove(npc);
		back.remove(npc);
	}

	void clear()
	{
		seen.clear();
		away.clear();
		cameBack.clear();
		last.clear();
		screeching.clear();
		down.clear();
		back.clear();
		light = null;
		crystalDied = false;
	}
}
