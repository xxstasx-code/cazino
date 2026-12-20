package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

/** game: 0 плинко, 1 блэкджек, 2 рулетка, 3 касса. */
public record GameActionC2S(BlockPos pos, int game, int bet, int action, int param) implements CustomPayload {
	public static final Id<GameActionC2S> ID = new Id<>(LastDiamond.id("game_action"));
	public static final PacketCodec<RegistryByteBuf, GameActionC2S> CODEC = PacketCodec.tuple(
		BlockPos.PACKET_CODEC, GameActionC2S::pos, PacketCodecs.VAR_INT, GameActionC2S::game,
		PacketCodecs.VAR_INT, GameActionC2S::bet, PacketCodecs.VAR_INT, GameActionC2S::action,
		PacketCodecs.VAR_INT, GameActionC2S::param, GameActionC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
