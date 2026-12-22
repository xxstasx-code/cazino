package com.lastdiamond;

import com.lastdiamond.net.SpinResultS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Символы: 0 алмаз, 1 вишня, 2 семёрка, 3 фишка, 4 картошка, 5 башмак. */
public class SlotLogic {
	private static final Map<UUID, Integer> LAST = new HashMap<>();

	/** Баланс в долларах (раньше — фишки). */
	public static int count(PlayerEntity p) {
		return p instanceof ServerPlayerEntity sp ? (int) Math.min(Integer.MAX_VALUE, Economy.balance(sp)) : 0;
	}

	public static int countItem(PlayerEntity p, Item item) {
		int n = 0;
		for (ItemStack s : p.getInventory().main) if (s.isOf(item)) n += s.getCount();
		return n;
	}

	public static boolean take(PlayerEntity p, int n) { return p instanceof ServerPlayerEntity sp && Economy.take(sp, n); }

	public static boolean takeItem(PlayerEntity p, Item item, int n) {
		if (countItem(p, item) < n) return false;
		for (ItemStack s : p.getInventory().main) {
			if (n <= 0) break;
			if (s.isOf(item)) { int d = Math.min(n, s.getCount()); s.decrement(d); n -= d; }
		}
		return true;
	}

	public static void giveChips(PlayerEntity p, int n) { if (p instanceof ServerPlayerEntity sp) Economy.add(sp, n); }

	public static void giveItem(PlayerEntity p, Item item, int n) {
		while (n > 0) { int c = Math.min(64, n); p.getInventory().offerOrDrop(new ItemStack(item, c)); n -= c; }
	}

	public static void spin(ServerPlayerEntity player, BlockPos pos, int bet) {
		World w = player.getWorld();
		if (player.squaredDistanceTo(Vec3d.ofCenter(pos)) > 64 || !w.getBlockState(pos).isOf(ModBlocks.SLOT_MACHINE)) return;
		Stake stake = Stake.of(player, bet);
		if (stake == null) return;
		int now = player.server.getTicks();
		Integer last = LAST.get(player.getUuid());
		if (last != null && now - last < 50) return;
		LAST.put(player.getUuid(), now);

		if (!stake.charge(player)) {
			ServerPlayNetworking.send(player, new SpinResultS2C(0, 0, 0, -1, count(player)));
			return;
		}
		var r = w.random;
		int[] stop = {r.nextInt(SlotStrips.N), r.nextInt(SlotStrips.N), r.nextInt(SlotStrips.N)};
		// «Удача»: +50% к шансу джекпота (три алмаза)
		double jp = Math.pow(1.0 / SlotStrips.N, 3);
		if (player.hasStatusEffect(ModEffects.FORTUNE) && r.nextDouble() < jp * 0.5)
			for (int i = 0; i < 3; i++) stop[i] = SlotStrips.stopOf(i, 0);
		int sa = SlotStrips.symbol(0, stop[0]), sb = SlotStrips.symbol(1, stop[1]), sc = SlotStrips.symbol(2, stop[2]);
		int mult = SlotStrips.multiplier(sa, sb, sc);
		CasinoData.PlayerData pd = Economy.pd(player);
		if (pd.devilNext) { // Devil's Reel: тройная выплата, но выигрыш выпадает вдвое реже
			pd.devilNext = false;
			if (mult > 0 && r.nextBoolean()) {
				for (int tries = 0; tries < 40 && mult > 0; tries++) {
					for (int i = 0; i < 3; i++) stop[i] = r.nextInt(SlotStrips.N);
					sa = SlotStrips.symbol(0, stop[0]); sb = SlotStrips.symbol(1, stop[1]); sc = SlotStrips.symbol(2, stop[2]);
					mult = SlotStrips.multiplier(sa, sb, sc);
				}
			} else mult *= 3;
		}
		int gross = stake.bet * mult, msg;
		if (sa == 0 && sb == 0 && sc == 0) { msg = 5; giveItem(player, Items.DIAMOND, 1 + stake.bet / 25); }
		else if (mult >= 20) msg = 4;
		else if (mult > 0) msg = 3;
		else {
			int j = r.nextInt(4);
			if (j < 2) { msg = 0; giveItem(player, Items.POTATO, 1); }
			else if (j == 2) { msg = 1; giveItem(player, ModItems.OLD_BOOT, 1); }
			else { msg = 2; giveItem(player, ModItems.RETRY_NOTE, 1); }
		}
		if (gross > 0) Payout.give(player, stake, gross); else Payout.lose(player);
		w.playSound(null, pos, msg >= 3 ? SoundEvents.ENTITY_PLAYER_LEVELUP : SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.8f, 1f);
		ServerPlayNetworking.send(player, new SpinResultS2C(stop[0], stop[1], stop[2], msg, count(player)));
		Quests.add(player, 0, 1);
	}
}
