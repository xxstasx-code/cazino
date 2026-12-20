package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Долг, дни до коллекторов и состояния квестов: пары [состояние, прогресс]. */
public record SyncS2C(int debt, int daysLeft, List<Integer> quests) implements CustomPayload {
	public static final Id<SyncS2C> ID = new Id<>(LastDiamond.id("sync"));
	public static final PacketCodec<RegistryByteBuf, SyncS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, SyncS2C::debt, PacketCodecs.VAR_INT, SyncS2C::daysLeft,
		PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), SyncS2C::quests, SyncS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
