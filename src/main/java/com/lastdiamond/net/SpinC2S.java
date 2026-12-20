package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

public record SpinC2S(BlockPos pos, int bet) implements CustomPayload {
	public static final Id<SpinC2S> ID = new Id<>(LastDiamond.id("spin"));
	public static final PacketCodec<RegistryByteBuf, SpinC2S> CODEC = PacketCodec.tuple(
		BlockPos.PACKET_CODEC, SpinC2S::pos, PacketCodecs.VAR_INT, SpinC2S::bet, SpinC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
