package com.lastdiamond;

import com.lastdiamond.block.GameBlock;
import com.lastdiamond.net.GameActionC2S;
import com.lastdiamond.net.GameResultS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.*;

/**
 * Серверная логика игр по реальным правилам: плинко, блэкджек (6 колод, дубль, сплит, 3:2),
 * европейская рулетка, касса и кредиты.
 */
public class GameLogic {
	private static final Map<UUID, Integer> LAST = new HashMap<>();
	private static final Map<UUID, BJ> BJS = new HashMap<>();
	/** Множители плинко в десятых (30 = ×3). Подобраны так, что возврат ≈ 91–96% при любой точке сброса. */
	public static final int[] PLINKO = {30, 2, 0, 15, 10, 15, 0, 2, 30};
	public static final int PLINKO_ROWS = 12;
	/** Порядок карманов европейской рулетки по кругу. */
	public static final int[] WHEEL = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
	public static final Set<Integer> RED = Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);

	public static void handle(ServerPlayerEntity p, GameActionC2S a) {
		World w = p.getWorld();
		BlockPos pos = a.pos();
		if (p.squaredDistanceTo(Vec3d.ofCenter(pos)) > 100) return;
		if (!(w.getBlockState(pos).getBlock() instanceof GameBlock gb) || gb.game != a.game()) return;
		switch (a.game()) {
			case 0 -> plinko(p, a.bet(), a.param());
			case 1 -> blackjack(p, a);
			case 3 -> cashier(p, a);
			case 4 -> PokerLogic.handle(p, a);
			default -> {}
		}
	}

	private static void send(ServerPlayerEntity p, int game, int status, int payout, List<Integer> data) {
		ServerPlayNetworking.send(p, new GameResultS2C(game, status, payout, SlotLogic.count(p), data));
	}

	private static boolean cooldown(ServerPlayerEntity p, int ticks) {
		int now = p.server.getTicks();
		Integer last = LAST.get(p.getUuid());
		if (last != null && now - last < ticks) return true;
		LAST.put(p.getUuid(), now);
		return false;
	}

	// ---------- плинко: игрок выбирает слот сброса, шарик падает через 12 рядов колышков ----------
	private static void plinko(ServerPlayerEntity p, int bet, int col) {
		if (col < 0 || col > 8) return;
		Stake st = Stake.of(p, bet);
		if (st == null || cooldown(p, 80)) return;
		if (!st.charge(p)) { send(p, 0, -1, 0, List.of()); return; }
		List<Integer> path = new ArrayList<>();
		int x = 2 * col + 1; // положение в половинках слота: центры слотов — нечётные числа 1..17
		path.add(x);
		for (int i = 0; i < PLINKO_ROWS; i++) {
			int y = x + (p.getRandom().nextBoolean() ? 1 : -1);
			if (y < 1) y = 2;
			if (y > 17) y = 16;
			x = y;
			path.add(x);
		}
		int slot = (x - 1) / 2;
		path.add(slot);
		int gross = st.bet * PLINKO[slot] / 10;
		int net = Payout.give(p, st, gross);
		if (gross < st.bet) Payout.lose(p);
		send(p, 0, 0, net, path);
		Quests.add(p, 1, 1);
	}

	// ---------- европейская рулетка: ставки на число, цвет, чёт/нечёт, дюжины, колонки ----------
	public static void roulette(ServerPlayerEntity p, BlockPos pos, List<Integer> flat) {
		World w = p.getWorld();
		if (p.squaredDistanceTo(Vec3d.ofCenter(pos)) > 100) return;
		if (!(w.getBlockState(pos).getBlock() instanceof GameBlock gb) || gb.game != 2) return;
		if (flat.isEmpty() || flat.size() % 3 != 0 || flat.size() > 36 || cooldown(p, 100)) return;
		boolean free = Bets.free(p);
		int total = 0;
		for (int i = 0; i < flat.size(); i += 3) {
			int t = flat.get(i), prm = flat.get(i + 1), amt = flat.get(i + 2);
			boolean okType = (t == 0 && prm >= 0 && prm <= 36) || (t >= 1 && t <= 6) || ((t == 7 || t == 8) && prm >= 0 && prm <= 2);
			if (!okType || !Bets.valid(amt, p)) return;
			total += amt;
		}
		if (free && total > Bets.MAX) return;
		if (free) p.removeStatusEffect(ModEffects.LAST_CHANCE);
		else if (!SlotLogic.take(p, total)) { send(p, 2, -1, 0, List.of()); return; }
		int n = p.getRandom().nextInt(37);
		boolean red = RED.contains(n);
		int gross = 0;
		for (int i = 0; i < flat.size(); i += 3) {
			int t = flat.get(i), prm = flat.get(i + 1), amt = flat.get(i + 2), mult = 0;
			if (t == 0) { if (n == prm) mult = 36; }
			else if (n != 0) {
				mult = switch (t) {
					case 1 -> red ? 2 : 0;
					case 2 -> !red ? 2 : 0;
					case 3 -> n % 2 == 0 ? 2 : 0;
					case 4 -> n % 2 == 1 ? 2 : 0;
					case 5 -> n <= 18 ? 2 : 0;
					case 6 -> n >= 19 ? 2 : 0;
					case 7 -> (n - 1) / 12 == prm ? 3 : 0;
					case 8 -> (n % 3 == 0 ? 2 : n % 3 - 1) == prm ? 3 : 0;
					default -> 0;
				};
			}
			gross += amt * mult;
		}
		int net = Payout.give(p, new Stake(total, free), gross);
		if (gross == 0) Payout.lose(p);
		send(p, 2, 0, net, List.of(n, total));
		Quests.add(p, 3, 1);
	}

	// ---------- блэкджек ----------
	public static int value(int card) { int r = card % 13; return r == 0 ? 11 : r >= 9 ? 10 : r + 1; }

	public static int total(List<Integer> hand) {
		int sum = 0, aces = 0;
		for (int c : hand) { if (c % 13 == 0) aces++; sum += value(c); }
		while (sum > 21 && aces-- > 0) sum -= 10;
		return sum;
	}

	private static class Hand {
		List<Integer> cards = new ArrayList<>();
		int bet, result;
		boolean doubled, done, fromSplit;
		boolean natural() { return cards.size() == 2 && total(cards) == 21 && !fromSplit; }
	}

	private static class BJ {
		List<Integer> shoe = new ArrayList<>(), dealer = new ArrayList<>();
		List<Hand> hands = new ArrayList<>();
		int active, pocket;
		boolean over = true;
		int draw() {
			if (shoe.size() < 60) { shoe.clear(); for (int d = 0; d < 6; d++) for (int i = 0; i < 52; i++) shoe.add(i); Collections.shuffle(shoe); }
			return shoe.remove(shoe.size() - 1);
		}
	}

	private static void sendBJ(ServerPlayerEntity p, BJ s, boolean finished, int payout) {
		List<Integer> d = new ArrayList<>();
		d.add(s.active); d.add(s.hands.size());
		for (Hand h : s.hands) { d.add(h.result); d.add(h.doubled ? 1 : 0); d.add(h.cards.size()); d.addAll(h.cards); }
		List<Integer> dl = finished ? s.dealer : s.dealer.subList(0, 1);
		d.add(dl.size()); d.addAll(dl);
		send(p, 1, finished ? 1 : 0, payout, d);
	}

	/** Переходит к следующей руке; если рук не осталось — играет дилер и считает выплаты. */
	private static void advance(ServerPlayerEntity p, BJ s) {
		while (true) {
			s.active++;
			if (s.active >= s.hands.size()) { settle(p, s); return; }
			Hand h = s.hands.get(s.active);
			if (h.cards.size() == 1) h.cards.add(s.draw());
			if (total(h.cards) == 21) { h.done = true; continue; }
			return;
		}
	}

	private static void settle(ServerPlayerEntity p, BJ s) {
		boolean anyLive = false;
		for (Hand h : s.hands) if (total(h.cards) <= 21) anyLive = true;
		if (anyLive) while (total(s.dealer) < 17) s.dealer.add(s.draw()); // дилер стоит на любых 17
		finish(p, s);
	}

	private static void finish(ServerPlayerEntity p, BJ s) {
		s.over = true;
		int dt = total(s.dealer), gross = 0;
		boolean dealerBJ = s.dealer.size() == 2 && dt == 21;
		boolean win = false;
		for (Hand h : s.hands) {
			int pt = total(h.cards);
			if (pt > 21) h.result = 2;
			else if (h.natural() && !dealerBJ) { h.result = 4; gross += h.bet * 5 / 2; win = true; } // 3:2
			else if (dealerBJ && !h.natural()) h.result = 2;
			else if (dt > 21 || pt > dt) { h.result = 1; gross += h.bet * 2; win = true; }
			else if (pt == dt) { h.result = 3; gross += h.bet; }
			else h.result = 2;
		}
		int net = gross > 0 ? Payout.give(p, new Stake(s.pocket, false), gross) : 0;
		if (win) Quests.add(p, 2, 1);
		sendBJ(p, s, true, net);
	}

	private static void blackjack(ServerPlayerEntity p, GameActionC2S a) {
		BJ s = BJS.get(p.getUuid());
		int act = a.action();
		if (act == 3) { // синхронизация при открытии окна
			if (s != null && !s.over) sendBJ(p, s, false, 0); else send(p, 1, -2, 0, List.of());
			return;
		}
		if (act == 0) {
			if (s != null && !s.over) { sendBJ(p, s, false, 0); return; }
			Stake st = Stake.of(p, a.bet());
			if (st == null) return;
			if (!st.charge(p)) { send(p, 1, -1, 0, List.of()); return; }
			if (s == null) { s = new BJ(); BJS.put(p.getUuid(), s); }
			s.over = false; s.active = 0; s.pocket = st.free ? 0 : st.bet;
			s.hands.clear(); s.dealer.clear();
			Hand h = new Hand(); h.bet = st.bet; s.hands.add(h);
			h.cards.add(s.draw()); s.dealer.add(s.draw()); h.cards.add(s.draw()); s.dealer.add(s.draw());
			int up = s.dealer.get(0);
			boolean peek = value(up) >= 10; // дилер заглядывает под карту при тузе или десятке
			if ((peek && total(s.dealer) == 21) || h.natural()) finish(p, s);
			else sendBJ(p, s, false, 0);
			return;
		}
		if (s == null || s.over) return;
		Hand h = s.hands.get(s.active);
		switch (act) {
			case 1 -> { // взять карту
				h.cards.add(s.draw());
				int t = total(h.cards);
				if (t >= 21) { h.done = true; advance(p, s); } else { sendBJ(p, s, false, 0); return; }
			}
			case 2 -> { h.done = true; advance(p, s); }
			case 4 -> { // удвоение: ровно одна карта
				if (h.cards.size() != 2 || !SlotLogic.take(p, h.bet)) { sendBJ(p, s, false, 0); return; }
				s.pocket += h.bet; h.bet *= 2; h.doubled = true;
				h.cards.add(s.draw()); h.done = true; advance(p, s);
			}
			case 5 -> { // сплит пары (один раз)
				if (s.hands.size() != 1 || h.cards.size() != 2 || value(h.cards.get(0)) != value(h.cards.get(1)) || !SlotLogic.take(p, h.bet)) { sendBJ(p, s, false, 0); return; }
				s.pocket += h.bet;
				Hand n = new Hand(); n.bet = h.bet; n.fromSplit = true; h.fromSplit = true;
				n.cards.add(h.cards.remove(1));
				s.hands.add(n);
				boolean aces = h.cards.get(0) % 13 == 0;
				h.cards.add(s.draw());
				if (aces) { n.cards.add(s.draw()); h.done = true; n.done = true; s.active = s.hands.size(); settle(p, s); return; }
				if (total(h.cards) == 21) { h.done = true; advance(p, s); } else sendBJ(p, s, false, 0);
			}
			default -> {}
		}
	}

	// ---------- касса и кредиты ----------
	private static void cashier(ServerPlayerEntity p, GameActionC2S a) {
		int n = a.param(), act = a.action();
		boolean ok;
		if (act == 4) ok = Loans.take(p, n);
		else if (act == 5) ok = Loans.repay(p);
		else {
			if (n != 1 && n != 8 && n != 64) return;
			ok = switch (act) {
				case 0 -> SlotLogic.takeItem(p, Items.EMERALD, n) && give(p, n * 10);
				case 1 -> SlotLogic.takeItem(p, Items.GOLD_INGOT, n) && give(p, n * 5);
				case 2 -> SlotLogic.takeItem(p, Items.DIAMOND, n) && give(p, n * 40);
				case 3 -> SlotLogic.take(p, n * 20) && giveEm(p, n);
				case 6 -> SlotLogic.take(p, n * 64) && pack(p, n);
				case 7 -> SlotLogic.takeItem(p, ModItems.CHIP_STACK, n) && give(p, n * 64);
				default -> false;
			};
		}
		p.getWorld().playSound(null, a.pos(), ok ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.BLOCKS, 0.8f, 1f);
		send(p, 3, ok ? 0 : 1, 0, List.of(Loans.debt(p), Loans.daysLeft(p)));
		Quests.sync(p);
	}
	private static boolean give(ServerPlayerEntity p, int chips) { SlotLogic.giveChips(p, chips); return true; }
	private static boolean giveEm(ServerPlayerEntity p, int n) { SlotLogic.giveItem(p, Items.EMERALD, n); return true; }
	private static boolean pack(ServerPlayerEntity p, int n) { SlotLogic.giveItem(p, ModItems.CHIP_STACK, n); return true; }
}
