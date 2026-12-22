package com.lastdiamond;

import com.lastdiamond.net.SyncS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Квесты. Тип квеста = его номер: 0 слоты, 1 плинко, 2 победы в 21, 3 рулетка, 4 освободить пленников, 5 убить монстров, 6 апгрейды, 7 победы в покер. */
public class Quests {
	public static final int COUNT = 8;
	public static final int[] TARGET = {10, 5, 3, 5, 2, 10, 2, 2};
	public static final int[] REWARD = {250, 200, 400, 250, 300, 300, 200, 500};

	public static void add(ServerPlayerEntity p, int type, int n) {
		CasinoData cd = CasinoData.get(p.server);
		CasinoData.PlayerData d = cd.data(p.getUuid());
		if (d.state[type] != 1) return;
		d.prog[type] += n;
		if (d.prog[type] >= TARGET[type]) {
			d.state[type] = 2;
			SlotLogic.giveChips(p, REWARD[type]);
			if (type == 4) SlotLogic.giveItem(p, ModItems.GOLDEN_CONTRACT, 1);
			p.sendMessage(Text.translatable("msg.lastdiamond.quest_done", Text.translatable("quest.lastdiamond." + type), REWARD[type]), false);
		}
		cd.markDirty();
		sync(p);
	}

	public static void accept(ServerPlayerEntity p, int id) {
		if (id < 0 || id >= COUNT) return;
		CasinoData cd = CasinoData.get(p.server);
		CasinoData.PlayerData d = cd.data(p.getUuid());
		if (d.state[id] != 0) return;
		d.state[id] = 1; d.prog[id] = 0;
		cd.markDirty();
		sync(p);
	}

	public static void sync(ServerPlayerEntity p) {
		CasinoData.PlayerData d = CasinoData.get(p.server).data(p.getUuid());
		List<Integer> q = new ArrayList<>();
		for (int i = 0; i < COUNT; i++) { q.add(d.state[i]); q.add(d.prog[i]); }
		ServerPlayNetworking.send(p, new SyncS2C(Loans.debt(p), Loans.daysLeft(p), q));
	}
}
