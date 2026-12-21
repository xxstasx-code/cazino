package com.lastdiamond;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Реальные барабаны: 24 стопа на барабан, у каждого своя раскладка (одинаковая на клиенте и сервере).
 * Символы: 0 алмаз, 1 вишня, 2 семёрка, 3 фишка, 4 картошка, 5 башмак. Выплата — по центральной линии.
 * Возврат игроку ≈ 90%.
 */
public class SlotStrips {
	public static final int N = 24;
	public static final int[][] STRIP = new int[3][N];
	/** Множитель ставки за три одинаковых символа. */
	public static final int[] TRIPLE = {200, 8, 50, 20, 5, 3};
	public static final int TWO_CHERRIES = 2, ONE_CHERRY = 1;

	static {
		int[] counts = {1, 5, 2, 3, 6, 7}; // алмаз, вишня, семёрка, фишка, картошка, башмак
		for (int r = 0; r < 3; r++) {
			List<Integer> l = new ArrayList<>();
			for (int s = 0; s < 6; s++) for (int i = 0; i < counts[s]; i++) l.add(s);
			Collections.shuffle(l, new Random(1337L + r * 101L));
			for (int i = 0; i < N; i++) STRIP[r][i] = l.get(i);
		}
	}

	public static int symbol(int reel, int stop) { return STRIP[reel][Math.floorMod(stop, N)]; }

	public static int stopOf(int reel, int symbol) {
		for (int i = 0; i < N; i++) if (STRIP[reel][i] == symbol) return i;
		return 0;
	}

	/** Множитель ставки для центральной линии. */
	public static int multiplier(int a, int b, int c) {
		if (a == b && b == c) return TRIPLE[a];
		int ch = (a == 1 ? 1 : 0) + (b == 1 ? 1 : 0) + (c == 1 ? 1 : 0);
		return ch == 2 ? TWO_CHERRIES : ch == 1 ? ONE_CHERRY : 0;
	}
}
