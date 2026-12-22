package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** dayFloor = день*16 + максимальный этаж; flags: 1 забег, 2 рот, 4 уши, 8 тело продано, 16 Taser, 32 финал открыт. */
public record HudS2C(int balance, int tickets, int quota, int secondsLeft, int dayFloor, int flags) implements CustomPayload {
	public static final Id<HudS2C> ID = new Id<>(LastDiamond.id("hud"));
	public static final PacketCodec<RegistryByteBuf, HudS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, HudS2C::balance, PacketCodecs.VAR_INT, HudS2C::tickets, PacketCodecs.VAR_INT, HudS2C::quota,
		PacketCodecs.VAR_INT, HudS2C::secondsLeft, PacketCodecs.VAR_INT, HudS2C::dayFloor, PacketCodecs.VAR_INT, HudS2C::flags, HudS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
