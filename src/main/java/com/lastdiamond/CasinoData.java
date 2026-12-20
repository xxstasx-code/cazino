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
	public final Map<UUID, PlayerData> players = new HashMap<>();
	private static final Map<UUID, Long> LAST_TRIGGER = new HashMap<>();

	public static class PlayerData {
		public final int[] state = new int[Quests.COUNT];   // 0 доступен, 1 принят, 2 выполнен
		public final int[] prog = new int[Quests.COUNT];
		public double principal;       // тело кредита
		public long loanDay;           // игровой день выдачи
		public long lastCollect = -1;  // день последнего визита коллекторов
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
		NbtCompound ps = new NbtCompound();
		for (var e : players.entrySet()) {
			PlayerData d = e.getValue();
			NbtCompound c = new NbtCompound();
			c.putIntArray("S", d.state); c.putIntArray("P", d.prog);
			c.putDouble("Loan", d.principal); c.putLong("Day", d.loanDay); c.putLong("Col", d.lastCollect);
			ps.put(e.getKey().toString(), c);
		}
		nbt.put("Players", ps);
		return nbt;
	}

	static CasinoData fromNbt(NbtCompound nbt) {
		CasinoData d = new CasinoData();
		d.triggers = nbt.getInt("Triggers");
		NbtCompound ps = nbt.getCompound("Players");
		for (String k : ps.getKeys()) {
			NbtCompound c = ps.getCompound(k);
			PlayerData p = new PlayerData();
			int[] s = c.getIntArray("S"), pr = c.getIntArray("P");
			System.arraycopy(s, 0, p.state, 0, Math.min(s.length, p.state.length));
			System.arraycopy(pr, 0, p.prog, 0, Math.min(pr.length, p.prog.length));
			p.principal = c.getDouble("Loan"); p.loanDay = c.getLong("Day"); p.lastCollect = c.getLong("Col");
			d.players.put(UUID.fromString(k), p);
		}
		return d;
	}
}
