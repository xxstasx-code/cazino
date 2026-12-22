package com.lastdiamond;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Сохраняемые данные: триггеры охраны, квесты и кредиты игроков. */
public class CasinoData extends PersistentState {
	public int triggers;
	public boolean neighborhoodBuilt;
	public final Map<UUID, PlayerData> players = new HashMap<>();
	private static final Map<UUID, Long> LAST_TRIGGER = new HashMap<>();

	public static class PlayerData {
		public final int[] state = new int[Quests.COUNT];   // 0 доступен, 1 принят, 2 выполнен
		public final int[] prog = new int[Quests.COUNT];
		public double principal;       // тело кредита
		public long loanDay;           // игровой день выдачи
		public long lastCollect = -1;  // день последнего визита коллекторов
		// --- забег как в Gamble With Your Friends ---
		public long balance = 100;     // баланс в $ (старт — 100)
		public int tickets;            // билеты
		public int day = 1;            // номер дня (квота растёт на 35% в день)
		public int runLeft;            // тиков до конца дня
		public int floor = 1;
		public int partsSold;          // биты: 1 рот, 2 уши, 4 тело
		public final int[] cosmetics = new int[4];
		public boolean inRun, started, finished;
		public boolean devilNext, screwdriver, taser, confidence, bonusDraw;
	}

	public static final PersistentState.Type<CasinoData> TYPE = new PersistentState.Type<>(CasinoData::new, (n, l) -> fromNbt(n), null);

	public static CasinoData get(MinecraftServer s) {
		return s.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "lastdiamond_casino");
	}

	public PlayerData data(UUID id) { return players.computeIfAbsent(id, k -> new PlayerData()); }
	public boolean guardsHostile() { return triggers >= 3; }

	/** Триггер охраны: ломание казино, удар по дилеру, босс-файт. На 3-м охрана становится враждебной. */
	public static void trigger(ServerWorld w, PlayerEntity cause, String reason) {
		long now = w.getTime();
		Long last = LAST_TRIGGER.get(cause.getUuid());
		if (last != null && now - last < 100) return;
		LAST_TRIGGER.put(cause.getUuid(), now);
		CasinoData d = get(w.getServer());
		if (d.triggers >= 3) return;
		d.triggers++;
		d.markDirty();
		Text msg = d.triggers >= 3 ? Text.translatable("msg.lastdiamond.guards_angry") : Text.translatable("msg.lastdiamond.guards_warn." + reason, d.triggers);
		for (PlayerEntity p : w.getPlayers(x -> x.squaredDistanceTo(cause) < 3600)) p.sendMessage(msg, false);
	}

	public static void reset(MinecraftServer s) { CasinoData d = get(s); d.triggers = 0; d.markDirty(); }

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		nbt.putInt("Triggers", triggers);
		nbt.putBoolean("Hood", neighborhoodBuilt);
		NbtCompound ps = new NbtCompound();
		for (var e : players.entrySet()) {
			PlayerData d = e.getValue();
			NbtCompound c = new NbtCompound();
			c.putIntArray("S", d.state); c.putIntArray("P", d.prog);
			c.putDouble("Loan", d.principal); c.putLong("Day", d.loanDay); c.putLong("Col", d.lastCollect);
			c.putLong("Bal", d.balance); c.putInt("Tix", d.tickets); c.putInt("GDay", d.day); c.putInt("Left", d.runLeft);
			c.putInt("Floor", d.floor); c.putInt("Parts", d.partsSold); c.putIntArray("Cos", d.cosmetics);
			c.putInt("Fl", (d.inRun ? 1 : 0) | (d.started ? 2 : 0) | (d.finished ? 4 : 0) | (d.devilNext ? 8 : 0) | (d.screwdriver ? 16 : 0)
				| (d.taser ? 32 : 0) | (d.confidence ? 64 : 0) | (d.bonusDraw ? 128 : 0));
			ps.put(e.getKey().toString(), c);
		}
		nbt.put("Players", ps);
		return nbt;
	}

	static CasinoData fromNbt(NbtCompound nbt) {
		CasinoData d = new CasinoData();
		d.triggers = nbt.getInt("Triggers");
		d.neighborhoodBuilt = nbt.getBoolean("Hood");
		NbtCompound ps = nbt.getCompound("Players");
		for (String k : ps.getKeys()) {
			NbtCompound c = ps.getCompound(k);
			PlayerData p = new PlayerData();
			int[] s = c.getIntArray("S"), pr = c.getIntArray("P");
			System.arraycopy(s, 0, p.state, 0, Math.min(s.length, p.state.length));
			System.arraycopy(pr, 0, p.prog, 0, Math.min(pr.length, p.prog.length));
			p.principal = c.getDouble("Loan"); p.loanDay = c.getLong("Day"); p.lastCollect = c.getLong("Col");
			if (c.contains("Bal")) {
				p.balance = c.getLong("Bal"); p.tickets = c.getInt("Tix"); p.day = Math.max(1, c.getInt("GDay")); p.runLeft = c.getInt("Left");
				p.floor = Math.max(1, c.getInt("Floor")); p.partsSold = c.getInt("Parts");
				int[] cos = c.getIntArray("Cos"); System.arraycopy(cos, 0, p.cosmetics, 0, Math.min(cos.length, 4));
				int f = c.getInt("Fl");
				p.inRun = (f & 1) != 0; p.started = (f & 2) != 0; p.finished = (f & 4) != 0; p.devilNext = (f & 8) != 0;
				p.screwdriver = (f & 16) != 0; p.taser = (f & 32) != 0; p.confidence = (f & 64) != 0; p.bonusDraw = (f & 128) != 0;
			}
			d.players.put(UUID.fromString(k), p);
		}
		return d;
	}
}
