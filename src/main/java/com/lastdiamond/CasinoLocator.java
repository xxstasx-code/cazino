package com.lastdiamond;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.Structure;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Сообщает в чат, где ближайшее казино: при входе в игру и по команде /casino. */
public class CasinoLocator {
	private static final TagKey<Structure> TAG = TagKey.of(RegistryKeys.STRUCTURE, LastDiamond.id("casino"));
	private static final Map<UUID, Integer> PENDING = new HashMap<>();

	public static void schedule(ServerPlayerEntity p) { PENDING.put(p.getUuid(), 100); } // после загрузки игрока (5 с)

	public static void tick(MinecraftServer s) {
		if (PENDING.isEmpty()) return;
		Iterator<Map.Entry<UUID, Integer>> it = PENDING.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			if (e.setValue(e.getValue() - 1) > 1) continue;
			ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey());
			it.remove();
			if (p != null) report(p);
		}
	}

	public static void report(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		BlockPos found = w.locateStructure(TAG, p.getBlockPos(), 100, false);
		if (found == null) { p.sendMessage(Text.translatable("msg.lastdiamond.casino_none"), false); return; }
		double dx = found.getX() - p.getX(), dz = found.getZ() - p.getZ();
		int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
		double ang = Math.toDegrees(Math.atan2(dx, -dz)); // 0° — север (−Z), 90° — восток (+X)
		int dir = Math.floorMod((int) Math.round(ang / 45.0), 8);
		p.sendMessage(Text.translatable("msg.lastdiamond.casino_near", found.getX(), found.getZ(), dist, Text.translatable("msg.lastdiamond.dir." + dir)), false);
	}
}
