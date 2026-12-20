package com.lastdiamond;

import net.minecraft.entity.player.PlayerEntity;

/** Доступные ставки. На клиенте idx хранит выбранную ставку между окнами. */
public class Bets {
	public static final int[] OPTIONS = {1, 2, 5, 10, 25, 50, 100};
	public static final int MAX = 100;
	public static int idx = 0; // только клиент

	public static boolean valid(int bet) {
		for (int o : OPTIONS) if (o == bet) return true;
		return false;
	}
	/** Минимальная ставка: 1, а под эффектом «Раш» — 23 (+22). */
	public static int minBet(PlayerEntity p) { return p != null && p.hasStatusEffect(ModEffects.RUSH) ? 23 : 1; }
	public static boolean valid(int bet, PlayerEntity p) { return valid(bet) && bet >= minBet(p); }
	public static boolean free(PlayerEntity p) { return p != null && p.hasStatusEffect(ModEffects.LAST_CHANCE); }

	public static int cur() { return OPTIONS[Math.max(0, Math.min(idx, OPTIONS.length - 1))]; }
	public static void up() { if (idx < OPTIONS.length - 1) idx++; }
	public static void down() { if (idx > 0) idx--; }
	public static void clamp(PlayerEntity p) {
		int m = minBet(p);
		while (idx < OPTIONS.length - 1 && OPTIONS[idx] < m) idx++;
	}
	public static void max(int chips) {
		idx = 0;
		for (int i = 0; i < OPTIONS.length; i++) if (OPTIONS[i] <= chips) idx = i;
	}
}
