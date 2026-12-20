package com.lastdiamond;

import net.minecraft.server.network.ServerPlayerEntity;

/** Ставка игрока. Под эффектом «Последний шанс» — бесплатная игра на максимальной ставке (эффект тратится). */
public class Stake {
	public final int bet;
	public final boolean free;

	public Stake(int bet, boolean free) { this.bet = bet; this.free = free; }

	public static Stake of(ServerPlayerEntity p, int requested) {
		if (Bets.free(p)) return new Stake(Bets.MAX, true);
		if (Bets.valid(requested, p)) return new Stake(requested, false);
		return null;
	}

	public boolean charge(ServerPlayerEntity p) {
		if (free) { p.removeStatusEffect(ModEffects.LAST_CHANCE); return true; }
		return SlotLogic.take(p, bet);
	}

	/** С чего считается налог: бесплатная ставка — весь выигрыш это прибыль. */
	public int base() { return free ? 0 : bet; }
}
