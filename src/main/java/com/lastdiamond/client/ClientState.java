package com.lastdiamond.client;

import com.lastdiamond.Quests;

/** Состояние, пришедшее с сервера: долг, квесты, скример. */
public class ClientState {
	public static int debt, daysLeft, screamer;
	public static final int[] qState = new int[Quests.COUNT], qProg = new int[Quests.COUNT];
}
