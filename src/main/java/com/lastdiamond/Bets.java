package com.lastdiamond;

/** Доступные ставки. На клиенте idx хранит выбранную ставку между окнами. */
public class Bets {
	public static final int[] OPTIONS = {1, 2, 5, 10, 25, 50, 100};
	public static int idx = 0; // только клиент

	public static boolean valid(int bet) {
		for (int o : OPTIONS) if (o == bet) return true;
		return false;
	}
	public static int cur() { return OPTIONS[Math.max(0, Math.min(idx, OPTIONS.length - 1))]; }
	public static void up() { if (idx < OPTIONS.length - 1) idx++; }
	public static void down() { if (idx > 0) idx--; }
	public static void max(int chips) {
		idx = 0;
		for (int i = 0; i < OPTIONS.length; i++) if (OPTIONS[i] <= chips) idx = i;
	}
}
