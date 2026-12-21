package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Ставки рулетки: тройки [тип, параметр, сумма]. Типы: 0 число, 1 красное, 2 чёрное, 3 чёт, 4 нечёт, 5 1–18, 6 19–36, 7 дюжина(0–2), 8 колонка(0–2). */
public record RouletteBetC2S(BlockPos pos, List<Integer> bets) implements CustomPayload {
	public static final Id<RouletteBetC2S> ID = new Id<>(LastDiamond.id("roulette_bet"));
	public static final PacketCodec<RegistryByteBuf, RouletteBetC2S> CODEC = PacketCodec.tuple(
		BlockPos.PACKET_CODEC, RouletteBetC2S::pos, PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), RouletteBetC2S::bets, RouletteBetC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
