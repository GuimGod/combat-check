/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.combatcheck;

/** A monster's levels, magic defence bonus and hitpoints at a moment of a fight. */
final class Levels
{
	int attack;
	int strength;
	int defence;
	int magic;
	int ranged;
	/** The magic defence bonus. */
	int magicDefence;
	int hitpoints;

	/** The same numbers in another object, to change without touching this one. */
	Levels copy()
	{
		Levels copy = new Levels();
		copy.attack = attack;
		copy.strength = strength;
		copy.defence = defence;
		copy.magic = magic;
		copy.ranged = ranged;
		copy.magicDefence = magicDefence;
		copy.hitpoints = hitpoints;
		return copy;
	}
}
