package com.lastdiamond;

import com.lastdiamond.net.GameActionC2S;
import com.lastdiamond.net.GameResultS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.*;

/**
 * Casino Hold'em — настоящий казиношный покер против дилера (один игрок или несколько за столом).
 * Анте → 2 карты каждому + флоп (3 общие) → Колл (ставка 2×анте) или Фолд → тёрн и ривер → вскрытие.
 * Дилер квалифицируется с парой четвёрок и выше. Не квалифицирован: анте 1:1, колл возвращается.
 * Иначе побеждает лучшая из 7 карт: анте и колл 1:1; бонус на анте: стрит 1:1, флеш 2:1, фулл-хаус 3:1, каре 10:1, стрит-флеш 20:1, роял 100:1.
 */
public class PokerLogic {
	private static final Map<BlockPos, Table> TABLES = new HashMap<>();

	private static class Seat {
		int[] hole = new int[2]; int ante, call; Stake stake; int pocket;
		int decision; // 0 ждёт, 1 колл, 2 фолд
		int result, payout, rank = -1;
	}
	private static class Table {
		int phase, timer; List<Integer> deck = new ArrayList<>();
		int[] dealer = new int[2], board = new int[5];
		int dealerRank = -1, qualifies = -1;
		final Map<UUID, Seat> seats = new LinkedHashMap<>();
		int draw() { return deck.remove(deck.size() - 1); }
	}

	// ---------- оценка руки ----------
	private static int val(int c) { int r = c % 13; return r == 0 ? 14 : r + 1; }

	public static long score(int[] h) {
		int[] cnt = new int[15];
		boolean flush = true;
		for (int c : h) { cnt[val(c)]++; if (c / 13 != h[0] / 13) flush = false; }
		List<int[]> g = new ArrayList<>();
		for (int v = 14; v >= 2; v--) if (cnt[v] > 0) g.add(new int[]{cnt[v], v});
		g.sort((x, y) -> x[0] != y[0] ? y[0] - x[0] : y[1] - x[1]);
		boolean straight = g.size() == 5 && (g.get(0)[1] - g.get(4)[1] == 4 || (g.get(0)[1] == 14 && g.get(1)[1] == 5));
		int top = (straight && g.get(0)[1] == 14 && g.get(1)[1] == 5) ? 5 : g.get(0)[1];
		int cat;
		if (straight && flush) cat = 8;
		else if (g.get(0)[0] == 4) cat = 7;
		else if (g.get(0)[0] == 3 && g.get(1)[0] == 2) cat = 6;
		else if (flush) cat = 5;
		else if (straight) cat = 4;
		else if (g.get(0)[0] == 3) cat = 3;
		else if (g.get(0)[0] == 2 && g.get(1)[0] == 2) cat = 2;
		else if (g.get(0)[0] == 2) cat = 1;
		else cat = 0;
		long key = 0;
		if (straight) key = top; else for (int[] x : g) key = key * 15 + x[1];
		return cat * 759375L + key;
	}
	public static int category(long s) { return (int) (s / 759375L); }
	private static boolean royal(int[] h) { return category(score(h)) == 8 && score(h) % 759375L == 14; }

	/** Лучшая пятёрка из 7 карт. */
	private static int[] best5(int[] seven) {
		int[] best = null; long bs = -1;
		for (int i = 0; i < 7; i++) for (int j = i + 1; j < 7; j++) {
			int[] h = new int[5]; int k = 0;
			for (int m = 0; m < 7; m++) if (m != i && m != j) h[k++] = seven[m];
			long sc = score(h);
			if (sc > bs) { bs = sc; best = h; }
		}
		return best;
	}
	private static int[] seven(int[] two, int[] board) {
		int[] s = new int[7];
		s[0] = two[0]; s[1] = two[1];
		System.arraycopy(board, 0, s, 2, 5);
		return s;
	}
	private static boolean dealerQualifies(int[] five) {
		long sc = score(five); int cat = category(sc);
		if (cat >= 2) return true;
		if (cat < 1) return false;
		int[] cnt = new int[15];
		for (int c : five) cnt[val(c)]++;
		for (int v = 14; v >= 2; v--) if (cnt[v] == 2) return v >= 4;
		return false;
	}

	/** Все соседние блоки покерного стола образуют один стол. */
	private static BlockPos canon(World w, BlockPos pos) {
		Set<BlockPos> seen = new HashSet<>(); Deque<BlockPos> q = new ArrayDeque<>();
		q.add(pos); seen.add(pos);
		BlockPos best = pos;
		while (!q.isEmpty() && seen.size() < 24) {
			BlockPos c = q.poll();
			if (c.asLong() < best.asLong()) best = c;
			for (Direction d : Direction.Type.HORIZONTAL) {
				BlockPos n = c.offset(d);
				if (!seen.contains(n) && w.getBlockState(n).isOf(ModBlocks.POKER_TABLE)) { seen.add(n); q.add(n); }
			}
		}
		return best;
	}

	// ---------- действия ----------
	public static void handle(ServerPlayerEntity p, GameActionC2S a) {
		BlockPos key = canon(p.getWorld(), a.pos());
		Table t = TABLES.computeIfAbsent(key, k -> new Table());
		Seat s = t.seats.get(p.getUuid());
		switch (a.action()) {
			case 0 -> { // анте
				if (t.phase != 0 || s != null || t.seats.size() >= 6) break;
				Stake st = Stake.of(p, a.bet());
				if (st == null) break;
				if (!st.charge(p)) { ServerPlayNetworking.send(p, new GameResultS2C(4, -1, 0, SlotLogic.count(p), List.of())); return; }
				Seat n = new Seat(); n.ante = st.bet; n.stake = st; n.pocket = st.free ? 0 : st.bet;
				t.seats.put(p.getUuid(), n);
				if (t.seats.size() == 1) t.timer = 300;
			}
			case 1 -> { if (t.phase == 0 && s != null) deal(t); }
			case 3 -> { // колл: 2× анте
				if (t.phase == 1 && s != null && s.decision == 0) {
					if (SlotLogic.take(p, s.ante * 2)) { s.call = s.ante * 2; s.pocket += s.call; s.decision = 1; }
					else { ServerPlayNetworking.send(p, new GameResultS2C(4, -1, 0, SlotLogic.count(p), List.of())); return; }
					checkAll(p.server, t);
				}
			}
			case 4 -> { if (t.phase == 1 && s != null && s.decision == 0) { s.decision = 2; checkAll(p.server, t); } }
			default -> {}
		}
		sendAll(p.server, key, t, p);
	}

	private static void checkAll(MinecraftServer server, Table t) {
		for (Seat x : t.seats.values()) if (x.decision == 0) return;
		showdown(server, t);
	}

	private static void deal(Table t) {
		t.deck.clear();
		for (int i = 0; i < 52; i++) t.deck.add(i);
		Collections.shuffle(t.deck);
		for (Seat s : t.seats.values()) { s.hole[0] = t.draw(); s.hole[1] = t.draw(); }
		t.dealer[0] = t.draw(); t.dealer[1] = t.draw();
		for (int i = 0; i < 5; i++) t.board[i] = t.draw();
		t.phase = 1; t.timer = 400;
	}

	private static void showdown(MinecraftServer server, Table t) {
		int[] dBest = best5(seven(t.dealer, t.board));
		long ds = score(dBest);
		t.dealerRank = category(ds);
		boolean q = dealerQualifies(dBest);
		t.qualifies = q ? 1 : 0;
		for (var e : t.seats.entrySet()) {
			Seat s = e.getValue();
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
			if (s.decision != 1) { s.result = 4; s.payout = 0; continue; } // фолд или не успел
			int[] pBest = best5(seven(s.hole, t.board));
			long ps = score(pBest);
			s.rank = category(ps);
			int gross;
			if (!q) { gross = s.ante * 2 + s.call; s.result = 1; }
			else if (ps > ds) {
				gross = s.ante * 2 + s.call * 2 + s.ante * bonus(pBest);
				s.result = 1;
			} else if (ps == ds) { gross = s.ante + s.call; s.result = 3; }
			else { gross = 0; s.result = 2; }
			if (p != null) {
				s.payout = gross > 0 ? Payout.give(p, new Stake(s.pocket, false), gross) : 0;
				if (s.result == 1) Quests.add(p, 7, 1);
			}
		}
		t.phase = 2; t.timer = 200;
	}

	private static int bonus(int[] five) {
		if (royal(five)) return 100;
		return switch (category(score(five))) { case 8 -> 20; case 7 -> 10; case 6 -> 3; case 5 -> 2; case 4 -> 1; default -> 0; };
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
				else if (t.phase == 1) showdown(server, t); // не решил — фолд
				else { it.remove(); sendAll(server, e.getKey(), t, null); continue; }
				sendAll(server, e.getKey(), t, null);
			} else if (t.timer % 20 == 0) sendAll(server, e.getKey(), t, null);
		}
	}

	/** Данные клиенту: [таймер_сек, игроков, место(0 нет,1 решает,2 решил), результат(0,1 победа,2 проигрыш,3 ничья,4 фолд),
	 * ранг_мой, ранг_дилера, квалификация(-1,0,1), 2 моих, 5 общих, 2 дилера] (-1 — скрыто). */
	private static void sendAll(MinecraftServer server, BlockPos key, Table t, ServerPlayerEntity extra) {
		Set<UUID> targets = new LinkedHashSet<>(t.seats.keySet());
		if (extra != null) targets.add(extra.getUuid());
		for (UUID u : targets) {
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(u);
			if (p == null) continue;
			Seat s = t.seats.get(u);
			List<Integer> d = new ArrayList<>();
			d.add(Math.max(0, t.timer / 20)); d.add(t.seats.size());
			d.add(s == null ? 0 : s.decision == 0 ? 1 : 2);
			d.add(s == null ? 0 : s.result);
			d.add(s == null || t.phase < 2 ? -1 : s.rank);
			d.add(t.phase < 2 ? -1 : t.dealerRank);
			d.add(t.phase < 2 ? -1 : t.qualifies);
			for (int i = 0; i < 2; i++) d.add(s == null || t.phase == 0 ? -1 : s.hole[i]);
			for (int i = 0; i < 5; i++) d.add(t.phase == 0 ? -1 : (t.phase == 1 && i >= 3) ? -1 : t.board[i]);
			for (int i = 0; i < 2; i++) d.add(t.phase < 2 ? -1 : t.dealer[i]);
			ServerPlayNetworking.send(p, new GameResultS2C(4, t.phase, s == null ? 0 : s.payout, SlotLogic.count(p), d));
		}
	}
}
