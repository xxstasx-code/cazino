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

/** Серверная логика плинко, блэкджека, рулетки и кассы. */
public class GameLogic {
	private static final Map<UUID, Integer> LAST = new HashMap<>();
	private static final Map<UUID, BJ> BJS = new HashMap<>();
	/** Множители плинко в десятых (100 = ×10). */
	public static final int[] PLINKO = {100, 30, 15, 5, 2, 5, 15, 30, 100};
	private static final Set<Integer> RED = Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);

	public static void handle(ServerPlayerEntity p, GameActionC2S a) {
		World w = p.getWorld();
		BlockPos pos = a.pos();
		if (p.squaredDistanceTo(Vec3d.ofCenter(pos)) > 64) return;
		if (!(w.getBlockState(pos).getBlock() instanceof GameBlock gb) || gb.game != a.game()) return;
		switch (a.game()) {
			case 0 -> plinko(p, a.bet());
			case 1 -> blackjack(p, a);
			case 2 -> roulette(p, a);
			case 3 -> cashier(p, a);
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

	// ---------- плинко ----------
	private static void plinko(ServerPlayerEntity p, int bet) {
		if (!Bets.valid(bet) || cooldown(p, 60)) return;
		if (!SlotLogic.take(p, bet)) { send(p, 0, -1, 0, List.of()); return; }
		List<Integer> path = new ArrayList<>();
		int k = 0;
		for (int i = 0; i < 8; i++) { int b = p.getRandom().nextInt(2); path.add(b); k += b; }
		path.add(k);
		int payout = bet * PLINKO[k] / 10;
		if (payout > 0) SlotLogic.giveChips(p, payout);
		send(p, 0, 0, payout, path);
	}

	// ---------- рулетка ----------
	private static void roulette(ServerPlayerEntity p, GameActionC2S a) {
		int bet = a.bet(), t = a.param();
		if (!Bets.valid(bet) || cooldown(p, 60)) return;
		if (t < 0 || (t > 6 && (t < 100 || t > 136))) return;
		if (!SlotLogic.take(p, bet)) { send(p, 2, -1, 0, List.of()); return; }
		int n = p.getRandom().nextInt(37);
		boolean red = RED.contains(n);
		int mult = 0;
		if (t >= 100) { if (n == t - 100) mult = 36; }
		else if (n != 0) {
			boolean win = switch (t) {
				case 0 -> red; case 1 -> !red; case 2 -> n % 2 == 0; case 3 -> n % 2 == 1;
				case 5 -> n <= 18; case 6 -> n >= 19; default -> false;
			};
			if (win) mult = 2;
		} else if (t == 4) mult = 36;
		int payout = bet * mult;
		if (payout > 0) SlotLogic.giveChips(p, payout);
		send(p, 2, 0, payout, List.of(n));
	}

	// ---------- блэкджек ----------
	private static class BJ {
		List<Integer> deck = new ArrayList<>(), pl = new ArrayList<>(), de = new ArrayList<>();
		int bet; boolean over = true;
		BJ() { for (int i = 0; i < 52; i++) deck.add(i); Collections.shuffle(deck); }
		int draw() { return deck.remove(deck.size() - 1); }
	}

	public static int total(List<Integer> hand) {
		int sum = 0, aces = 0;
		for (int c : hand) {
			int r = c % 13;
			if (r == 0) { aces++; sum += 11; } else sum += r >= 9 ? 10 : r + 1;
		}
		while (sum > 21 && aces-- > 0) sum -= 10;
		return sum;
	}

	private static void sendBJ(ServerPlayerEntity p, BJ s, int status, int payout) {
		List<Integer> d = new ArrayList<>();
		d.add(s.pl.size()); d.addAll(s.pl);
		List<Integer> dealer = status == 0 ? s.de.subList(0, 1) : s.de;
		d.add(dealer.size()); d.addAll(dealer);
		send(p, 1, status, payout, d);
	}

	private static void finish(ServerPlayerEntity p, BJ s) {
		s.over = true;
		int pt = total(s.pl), dt = total(s.de);
		int status, payout;
		if (pt == 21 && s.pl.size() == 2 && !(dt == 21 && s.de.size() == 2)) { status = 4; payout = s.bet * 5 / 2; }
		else if (pt > 21) { status = 2; payout = 0; }
		else if (dt > 21 || pt > dt) { status = 1; payout = s.bet * 2; }
		else if (pt == dt) { status = 3; payout = s.bet; }
		else { status = 2; payout = 0; }
		if (payout > 0) SlotLogic.giveChips(p, payout);
		sendBJ(p, s, status, payout);
	}

	private static void blackjack(ServerPlayerEntity p, GameActionC2S a) {
		BJ s = BJS.get(p.getUuid());
		switch (a.action()) {
			case 3 -> { // синхронизация при открытии окна
				if (s != null && !s.over) sendBJ(p, s, 0, 0); else send(p, 1, -2, 0, List.of());
			}
			case 0 -> {
				if (s != null && !s.over) { sendBJ(p, s, 0, 0); return; }
				if (!Bets.valid(a.bet())) return;
				if (!SlotLogic.take(p, a.bet())) { send(p, 1, -1, 0, List.of()); return; }
				s = new BJ(); s.bet = a.bet(); s.over = false;
				BJS.put(p.getUuid(), s);
				s.pl.add(s.draw()); s.de.add(s.draw()); s.pl.add(s.draw()); s.de.add(s.draw());
				if (total(s.pl) == 21) { while (total(s.de) < 17) s.de.add(s.draw()); finish(p, s); }
				else sendBJ(p, s, 0, 0);
			}
			case 1 -> {
				if (s == null || s.over) return;
				s.pl.add(s.draw());
				int t = total(s.pl);
				if (t > 21) finish(p, s);
				else if (t == 21) { while (total(s.de) < 17) s.de.add(s.draw()); finish(p, s); }
				else sendBJ(p, s, 0, 0);
			}
			case 2 -> {
				if (s == null || s.over) return;
				while (total(s.de) < 17) s.de.add(s.draw());
				finish(p, s);
			}
		}
	}

	// ---------- касса ----------
	private static void cashier(ServerPlayerEntity p, GameActionC2S a) {
		int n = a.param();
		if (n != 1 && n != 8 && n != 64) return;
		boolean ok = switch (a.action()) {
			case 0 -> SlotLogic.takeItem(p, Items.EMERALD, n) && give(p, n * 10);
			case 1 -> SlotLogic.takeItem(p, Items.GOLD_INGOT, n) && give(p, n * 5);
			case 2 -> SlotLogic.takeItem(p, Items.DIAMOND, n) && give(p, n * 40);
			case 3 -> SlotLogic.take(p, n * 20) && giveEm(p, n);
			default -> false;
		};
		p.getWorld().playSound(null, a.pos(), ok ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.BLOCKS, 0.8f, 1f);
		send(p, 3, ok ? 0 : 1, 0, List.of());
	}
	private static boolean give(ServerPlayerEntity p, int chips) { SlotLogic.giveChips(p, chips); return true; }
	private static boolean giveEm(ServerPlayerEntity p, int n) { SlotLogic.giveItem(p, Items.EMERALD, n); return true; }
}
