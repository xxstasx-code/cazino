package com.lastdiamond;

import com.lastdiamond.net.GameActionC2S;
import com.lastdiamond.net.GameResultS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Покер против дилера (5 карт с одним обменом). За столом можно играть одному или вместе: каждый сам против дилера.
 * Данные клиенту: [таймер_сек, игроков, состояние(0 не за столом,1 сел,2 подтвердил), результат(0 нет,1 победа,2 проигрыш,3 ничья),
 * ранг_мой, ранг_дилера, 5 моих карт, 5 карт дилера] (-1 — скрыто).
 */
public class PokerLogic {
	private static final Map<BlockPos, Table> TABLES = new HashMap<>();

	private static class Seat {
		int[] hand = new int[5]; int bet; Stake stake; boolean confirmed; int result; int payout; int rank = -1;
	}
	private static class Table {
		int phase; int timer; List<Integer> deck = new ArrayList<>(); int[] dealer = new int[5]; int dealerRank = -1;
		final Map<UUID, Seat> seats = new LinkedHashMap<>();
		int draw() { return deck.remove(deck.size() - 1); }
	}

	// ---------- оценка руки ----------
	private static int val(int c) { int r = c % 13; return r == 0 ? 14 : r + 1; }

	/** Возвращает категорию*15^5 + ключ старшинства; категория 0..8. */
	public static long score(int[] h) {
		int[] cnt = new int[15];
		boolean flush = true;
		for (int c : h) { cnt[val(c)]++; if (c / 13 != h[0] / 13) flush = false; }
		List<int[]> groups = new ArrayList<>();
		for (int v = 14; v >= 2; v--) if (cnt[v] > 0) groups.add(new int[]{cnt[v], v});
		groups.sort((x, y) -> x[0] != y[0] ? y[0] - x[0] : y[1] - x[1]);
		boolean straight = groups.size() == 5 && (groups.get(0)[1] - groups.get(4)[1] == 4
			|| (groups.get(0)[1] == 14 && groups.get(1)[1] == 5));
		int top = groups.get(0)[1];
		if (straight && groups.get(0)[1] == 14 && groups.get(1)[1] == 5) top = 5;
		int cat;
		if (straight && flush) cat = 8;
		else if (groups.get(0)[0] == 4) cat = 7;
		else if (groups.get(0)[0] == 3 && groups.get(1)[0] == 2) cat = 6;
		else if (flush) cat = 5;
		else if (straight) cat = 4;
		else if (groups.get(0)[0] == 3) cat = 3;
		else if (groups.get(0)[0] == 2 && groups.get(1)[0] == 2) cat = 2;
		else if (groups.get(0)[0] == 2) cat = 1;
		else cat = 0;
		long key = 0;
		if (straight) key = top;
		else for (int[] g : groups) key = key * 15 + g[1];
		return cat * 759375L + key; // 15^5
	}
	public static int category(long score) { return (int) (score / 759375L); }

	// ---------- действия ----------
	public static void handle(ServerPlayerEntity p, GameActionC2S a) {
		Table t = TABLES.computeIfAbsent(a.pos(), k -> new Table());
		Seat s = t.seats.get(p.getUuid());
		switch (a.action()) {
			case 0 -> { // сесть за стол со ставкой (до раздачи)
				if (t.phase != 0 || s != null || t.seats.size() >= 6) break;
				Stake st = Stake.of(p, a.bet());
				if (st == null) break;
				if (!st.charge(p)) { ServerPlayNetworking.send(p, new GameResultS2C(4, -1, 0, SlotLogic.count(p), List.of())); return; }
				Seat n = new Seat(); n.bet = st.bet; n.stake = st;
				t.seats.put(p.getUuid(), n);
				if (t.seats.size() == 1) t.timer = 300; // 15 с на присоединение других игроков
			}
			case 1 -> { if (t.phase == 0 && s != null) deal(t); }
			case 3 -> { // подтвердить обмен: param — битовая маска заменяемых карт
				if (t.phase == 1 && s != null && !s.confirmed) {
					for (int i = 0; i < 5; i++) if ((a.param() >> i & 1) == 1) s.hand[i] = t.draw();
					s.confirmed = true;
					boolean all = true;
					for (Seat x : t.seats.values()) if (!x.confirmed) all = false;
					if (all) showdown(p.server, t);
				}
			}
			default -> {}
		}
		sendAll(p.server, a.pos(), t, p);
	}

	private static void deal(Table t) {
		t.deck.clear();
		for (int i = 0; i < 52; i++) t.deck.add(i);
		Collections.shuffle(t.deck);
		for (Seat s : t.seats.values()) for (int i = 0; i < 5; i++) s.hand[i] = t.draw();
		for (int i = 0; i < 5; i++) t.dealer[i] = t.draw();
		t.phase = 1; t.timer = 400; // 20 с на обмен
	}

	private static void dealerDraw(Table t) {
		long sc = score(t.dealer);
		if (category(sc) >= 4) return;
		int[] cnt = new int[15];
		for (int c : t.dealer) cnt[val(c)]++;
		int best = 0;
		for (int i = 1; i < 5; i++) if (val(t.dealer[i]) > val(t.dealer[best])) best = i;
		for (int i = 0; i < 5; i++) {
			boolean keep = cnt[val(t.dealer[i])] >= 2 || (category(sc) == 0 && (i == best));
			if (!keep) t.dealer[i] = t.draw();
		}
	}

	private static void showdown(MinecraftServer server, Table t) {
		dealerDraw(t);
		long ds = score(t.dealer);
		t.dealerRank = category(ds);
		for (var e : t.seats.entrySet()) {
			Seat s = e.getValue();
			long ps = score(s.hand);
			s.rank = category(ps);
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
			if (ps > ds) {
				s.result = 1;
				int gross = s.bet * (s.rank >= 6 ? 4 : 2);
				s.payout = p != null ? Payout.give(p, s.stake, gross) : 0;
				if (p != null) Quests.add(p, 7, 1);
			} else if (ps == ds) {
				s.result = 3; s.payout = s.bet;
				if (p != null) SlotLogic.giveChips(p, s.bet);
			} else s.result = 2;
		}
		t.phase = 2; t.timer = 160;
	}

	public static void tick(MinecraftServer server) {
		if (TABLES.isEmpty()) return;
		Iterator<Map.Entry<BlockPos, Table>> it = TABLES.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next(); Table t = e.getValue();
			t.seats.keySet().removeIf(u -> server.getPlayerManager().getPlayer(u) == null && t.phase != 2);
			if (t.seats.isEmpty()) { it.remove(); continue; }
			if (--t.timer <= 0) {
				if (t.phase == 0) deal(t);
				else if (t.phase == 1) {
					for (Seat s : t.seats.values()) s.confirmed = true;
					showdown(server, t);
				} else { it.remove(); sendAll(server, e.getKey(), t, null); continue; }
				sendAll(server, e.getKey(), t, null);
			} else if (t.timer % 20 == 0) sendAll(server, e.getKey(), t, null);
		}
	}

	private static void sendAll(MinecraftServer server, BlockPos pos, Table t, ServerPlayerEntity extra) {
		Set<UUID> targets = new LinkedHashSet<>(t.seats.keySet());
		if (extra != null) targets.add(extra.getUuid());
		for (UUID u : targets) {
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(u);
			if (p == null) continue;
			Seat s = t.seats.get(u);
			List<Integer> d = new ArrayList<>();
			d.add(Math.max(0, t.timer / 20)); d.add(t.seats.size());
			d.add(s == null ? 0 : s.confirmed ? 2 : 1);
			d.add(s == null ? 0 : s.result);
			d.add(s == null || t.phase < 2 ? -1 : s.rank);
			d.add(t.phase < 2 ? -1 : t.dealerRank);
			for (int i = 0; i < 5; i++) d.add(s == null || t.phase == 0 ? -1 : s.hand[i]);
			for (int i = 0; i < 5; i++) d.add(t.phase < 2 ? -1 : t.dealer[i]);
			ServerPlayNetworking.send(p, new GameResultS2C(4, t.phase, s == null ? 0 : s.payout, SlotLogic.count(p), d));
		}
	}
}
