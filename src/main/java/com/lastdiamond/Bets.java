package com.lastdiamond;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Ставки в долларах. Максимальная ставка растёт с квотой (¼ квоты), Taser удваивает её. */
public class Bets {
	public static final int[] OPTIONS = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000, 250000, 500000, 1000000};
	public static int idx = 0; // только клиент

	public static int minBet(PlayerEntity p) { return p != null && p.hasStatusEffect(ModEffects.RUSH) ? 32 : 10; } // «Раш»: +22
	public static boolean free(PlayerEntity p) { return p != null && p.hasStatusEffect(ModEffects.LAST_CHANCE); }

	public static int maxBet(PlayerEntity p) {
		if (p instanceof ServerPlayerEntity sp) return Economy.maxBet(Economy.pd(sp));
		return com.lastdiamond.client.ClientState.maxBet();
	}

	public static boolean valid(int bet) {
		for (int o : OPTIONS) if (o == bet) return true;
		return false;
	}
	public static boolean valid(int bet, PlayerEntity p) { return valid(bet) && bet >= minBet(p) && bet <= maxBet(p); }

	public static int highestOption(int limit) {
		int best = OPTIONS[0];
		for (int o : OPTIONS) if (o <= limit) best = o;
		return best;
	}

	public static int cur() { return OPTIONS[Math.max(0, Math.min(idx, OPTIONS.length - 1))]; }
	public static void up() { if (idx < OPTIONS.length - 1) idx++; }
	public static void down() { if (idx > 0) idx--; }
	public static void clamp(PlayerEntity p) {
		int lo = minBet(p), hi = maxBet(p);
		while (idx < OPTIONS.length - 1 && OPTIONS[idx] < lo) idx++;
		while (idx > 0 && OPTIONS[idx] > hi) idx--;
	}
	public static void max(int balance, int maxBet) {
		idx = 0;
		for (int i = 0; i < OPTIONS.length; i++) if (OPTIONS[i] <= Math.min(balance, maxBet)) idx = i;
	}
}
