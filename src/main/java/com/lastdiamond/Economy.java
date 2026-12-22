package com.lastdiamond;

import com.lastdiamond.net.HudS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Баланс в $, билеты, квота и состояние забега игрока. */
public class Economy {
	public static final int DAY_TICKS = 24000;            // «день» забега
	public static final long GOAL = 10_000_000L;           // цель — 10 млн $
	public static final int[] COLORS = {0, 0xC81E28, 0x2E64D0, 0x2EA84A, 0xE8C020, 0x8A3CC8, 0x202020, 0xF0F0F0, 0xE87820};
	private static final Map<UUID, Integer> PENDING = new HashMap<>();

	public static CasinoData.PlayerData pd(ServerPlayerEntity p) { return CasinoData.get(p.server).data(p.getUuid()); }
	public static long balance(ServerPlayerEntity p) { return pd(p).balance; }
	private static void dirty(ServerPlayerEntity p) { CasinoData.get(p.server).markDirty(); }

	public static void add(ServerPlayerEntity p, long n) { CasinoData.PlayerData d = pd(p); d.balance = Math.max(0, d.balance + n); dirty(p); hud(p); }
	public static boolean take(ServerPlayerEntity p, long n) {
		CasinoData.PlayerData d = pd(p);
		if (n < 0 || d.balance < n) return false;
		d.balance -= n; dirty(p); hud(p);
		return true;
	}
	public static void addTickets(ServerPlayerEntity p, int n) { CasinoData.PlayerData d = pd(p); d.tickets = Math.max(0, d.tickets + n); dirty(p); hud(p); }

	/** Квота дня: 1000 $, +35% каждый день. */
	public static long quota(int day) { return Math.round(1000.0 * Math.pow(1.35, Math.max(0, day - 1))); }
	public static int maxFloor(CasinoData.PlayerData d) { return Math.min(9, d.day); }
	public static int maxBet(CasinoData.PlayerData d) {
		long m = Math.max(100, quota(d.day) / 4);
		if (d.taser) m *= 2;
		return (int) Math.min(m, 1_000_000L);
	}

	public static void hud(ServerPlayerEntity p) {
		CasinoData.PlayerData d = pd(p);
		int flags = (d.inRun ? 1 : 0) | ((d.partsSold & 7) << 1) | (d.taser ? 16 : 0) | (d.balance >= GOAL ? 32 : 0);
		ServerPlayNetworking.send(p, new HudS2C((int) Math.min(Integer.MAX_VALUE, d.balance), d.tickets,
			(int) Math.min(Integer.MAX_VALUE, quota(d.day)), d.runLeft / 20, d.day * 16 + maxFloor(d), flags));
	}

	public static ServerWorld dim(MinecraftServer s) { return s.getWorld(RegistryKey.of(RegistryKeys.WORLD, LastDiamond.id("casino"))); }

	public static void schedule(ServerPlayerEntity p) { PENDING.put(p.getUuid(), 40); }

	public static void tick(MinecraftServer s) {
		if (PENDING.isEmpty()) return;
		Iterator<Map.Entry<UUID, Integer>> it = PENDING.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			if (e.setValue(e.getValue() - 1) > 1) continue;
			ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey());
			it.remove();
			if (p != null) onJoin(p);
		}
	}

	/** Первый вход: квартал, картонная коробка в магазине одежды, $100. */
	public static void onJoin(ServerPlayerEntity p) {
		ServerWorld d = dim(p.server);
		if (d == null) { p.sendMessage(Text.translatable("msg.lastdiamond.no_dimension"), false); return; }
		CasinoData cd = CasinoData.get(p.server);
		if (!cd.neighborhoodBuilt) { NeighborhoodBuilder.build(d); cd.neighborhoodBuilt = true; cd.markDirty(); }
		CasinoData.PlayerData pd = pd(p);
		if (!pd.started) {
			pd.started = true; pd.balance = 100; pd.tickets = 0; pd.day = 1; pd.inRun = false;
			cd.markDirty();
			p.getInventory().offerOrDrop(new ItemStack(ModItems.BOUNCER_BAT));   // бесплатная бита, как в оригинале
			goHome(p, true);
			p.sendMessage(Text.translatable("msg.lastdiamond.intro"), false);
		}
		applyParts(p);
		hud(p);
		Quests.sync(p);
	}

	public static void goHome(ServerPlayerEntity p, boolean box) {
		ServerWorld d = dim(p.server);
		if (d == null) return;
		if (box) p.teleport(d, NeighborhoodBuilder.SPAWN_X, 64, NeighborhoodBuilder.SPAWN_Z, 0f, 0f);
		else p.teleport(d, NeighborhoodBuilder.LIMO_X, 64, NeighborhoodBuilder.LIMO_Z, 180f, 0f);
	}

	/** Последствия проданных частей тела: рот — не писать в чат, тело — здоровье вдвое меньше. */
	public static void applyParts(ServerPlayerEntity p) {
		CasinoData.PlayerData d = pd(p);
		var attr = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		if (attr != null) {
			double want = (d.partsSold & 4) != 0 ? 10.0 : 20.0;
			if (attr.getBaseValue() != want) { attr.setBaseValue(want); if (p.getHealth() > want) p.setHealth((float) want); }
		}
	}
	/** Измельчитель частей тела: рот 5, уши 5, тело 20 билетов; вернуть часть можно за ту же цену. */
	public static void shredder(ServerPlayerEntity p, int part, int mode) {
		if (part < 0 || part > 2) return;
		int[] value = {5, 5, 20};
		int bit = 1 << part;
		CasinoData.PlayerData d = pd(p);
		boolean sold = (d.partsSold & bit) != 0;
		if (mode == 0 && !sold) { d.tickets += value[part]; d.partsSold |= bit; }
		else if (mode == 1 && sold && d.tickets >= value[part]) { d.tickets -= value[part]; d.partsSold &= ~bit; }
		else return;
		dirty(p); applyParts(p); hud(p);
	}

	public static boolean mouthSold(ServerPlayerEntity p) { return (pd(p).partsSold & 1) != 0; }

	/** Гардероб: «скин по частям» — крашеная кожаная одежда нужного цвета на выбранной части тела. */
	public static void setCosmetic(ServerPlayerEntity p, int part, int idx) {
		if (part < 0 || part > 3 || idx < 0 || idx >= COLORS.length) return;
		pd(p).cosmetics[part] = idx; dirty(p);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		var items = new net.minecraft.item.Item[]{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
		ItemStack cur = p.getEquippedStack(slots[part]);
		boolean ours = cur.isOf(items[part]) && cur.contains(DataComponentTypes.DYED_COLOR);
		if (idx == 0) { if (ours) p.equipStack(slots[part], ItemStack.EMPTY); return; }
		if (!cur.isEmpty() && !ours) return; // не трогаем настоящую броню
		ItemStack st = new ItemStack(items[part]);
		st.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(COLORS[idx], false));
		p.equipStack(slots[part], st);
	}
}
