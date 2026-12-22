package com.lastdiamond.client;

import com.lastdiamond.Quests;

/** Состояние, пришедшее с сервера: баланс, билеты, квота, квесты, долг, скример. */
public class ClientState {
	public static int debt, daysLeft, screamer;
	public static int balance = 100, tickets, quota = 1000, secondsLeft, dayFloor = 16 + 1, flags;
	public static final int[] qState = new int[Quests.COUNT], qProg = new int[Quests.COUNT];
	public static final int[] cos = new int[4];

	public static int day() { return dayFloor / 16; }
	public static int maxFloor() { return dayFloor % 16; }
	public static boolean inRun() { return (flags & 1) != 0; }
	public static boolean deaf() { return (flags & 4) != 0; }
	public static int maxBet() {
		long m = Math.max(100, quota / 4L);
		if ((flags & 16) != 0) m *= 2;
		return (int) Math.min(m, 1_000_000L);
	}
}
