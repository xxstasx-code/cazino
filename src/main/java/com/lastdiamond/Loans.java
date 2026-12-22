package com.lastdiamond;

import com.lastdiamond.entity.GuardEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Кредит: 79.8% в день (сложный процент). Не выплатил к 3-му дню — каждый день приходят коллекторы. */
public class Loans {
	public static final double RATE = 1.798;
	public static final int[] AMOUNTS = {500, 1000, 2500, 5000};

	public static long day(MinecraftServer s) { return s.getOverworld().getTimeOfDay() / 24000L; }

	private static CasinoData.PlayerData data(ServerPlayerEntity p) { return CasinoData.get(p.server).data(p.getUuid()); }

	public static int debt(ServerPlayerEntity p) {
		CasinoData.PlayerData d = data(p);
		if (d.principal <= 0) return 0;
		long n = Math.max(0, day(p.server) - d.loanDay);
		return (int) Math.ceil(d.principal * Math.pow(RATE, n));
	}

	public static int daysLeft(ServerPlayerEntity p) {
		CasinoData.PlayerData d = data(p);
		if (d.principal <= 0) return 0;
		return (int) Math.max(0, 3 - (day(p.server) - d.loanDay));
	}

	public static boolean take(ServerPlayerEntity p, int amount) {
		boolean ok = false;
		for (int a : AMOUNTS) if (a == amount) ok = true;
		CasinoData.PlayerData d = data(p);
		if (!ok || d.principal > 0) return false;
		d.principal = amount; d.loanDay = day(p.server); d.lastCollect = -1;
		CasinoData.get(p.server).markDirty();
		SlotLogic.giveChips(p, amount);
		return true;
	}

	public static boolean repay(ServerPlayerEntity p) {
		CasinoData.PlayerData d = data(p);
		int debt = debt(p), pay = Math.min(SlotLogic.count(p), debt);
		if (debt <= 0 || pay <= 0) return false;
		SlotLogic.take(p, pay);
		if (pay >= debt) d.principal = 0;
		else d.principal = (debt - pay) / Math.pow(RATE, Math.max(0, day(p.server) - d.loanDay));
		CasinoData.get(p.server).markDirty();
		return true;
	}

	public static void tick(MinecraftServer s) {
		long today = day(s);
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			CasinoData.PlayerData d = data(p);
			if (d.principal <= 0) continue;
			long n = today - d.loanDay;
			if (n >= 3 && d.lastCollect < today) {
				d.lastCollect = today;
				CasinoData.get(s).markDirty();
				int cnt = (int) Math.min(6, 2 + (n - 3));
				ServerWorld w = p.getServerWorld();
				for (int i = 0; i < cnt; i++) GuardEntity.spawnNear(w, p, true);
				p.sendMessage(Text.translatable("msg.lastdiamond.collectors", debt(p)), false);
			}
			Quests.sync(p);
		}
	}
}
