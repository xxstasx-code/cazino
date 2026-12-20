package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

public record GameResultS2C(int game, int status, int payout, int chips, List<Integer> data) implements CustomPayload {
	public static final Id<GameResultS2C> ID = new Id<>(LastDiamond.id("game_result"));
	public static final PacketCodec<RegistryByteBuf, GameResultS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, GameResultS2C::game, PacketCodecs.VAR_INT, GameResultS2C::status,
		PacketCodecs.VAR_INT, GameResultS2C::payout, PacketCodecs.VAR_INT, GameResultS2C::chips,
		PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), GameResultS2C::data, GameResultS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
