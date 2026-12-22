package com.lastdiamond;

import net.minecraft.server.network.ServerPlayerEntity;

/** Ставка игрока. «Последний шанс» — одна бесплатная игра на максимальной ставке. «Святая статуя» — ставки не списываются, пока действует. */
public class Stake {
	public final int bet;
	public final boolean free, holy;

	public Stake(int bet, boolean free) { this(bet, free, false); }
	public Stake(int bet, boolean free, boolean holy) { this.bet = bet; this.free = free; this.holy = holy; }

	public static Stake of(ServerPlayerEntity p, int requested) {
		if (Bets.free(p)) return new Stake(Bets.highestOption(Bets.maxBet(p)), true);
		if (Bets.valid(requested, p)) return new Stake(requested, false, p.hasStatusEffect(ModEffects.HOLY));
		return null;
	}

	public boolean charge(ServerPlayerEntity p) {
		if (free) { p.removeStatusEffect(ModEffects.LAST_CHANCE); return true; }
		if (holy) return true;
		return SlotLogic.take(p, bet);
	}

	/** С чего считается налог и бонусы: бесплатная игра — вся выплата это прибыль. */
	public int base() { return free || holy ? 0 : bet; }
}
