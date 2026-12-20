package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** msg: -1 нет фишек; 0 картошка, 1 башмак, 2 записка, 3 малый, 4 средний выигрыш, 5 джекпот. */
public record SpinResultS2C(int a, int b, int c, int msg, int chips) implements CustomPayload {
	public static final Id<SpinResultS2C> ID = new Id<>(LastDiamond.id("spin_result"));
	public static final PacketCodec<RegistryByteBuf, SpinResultS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, SpinResultS2C::a, PacketCodecs.VAR_INT, SpinResultS2C::b, PacketCodecs.VAR_INT, SpinResultS2C::c,
		PacketCodecs.VAR_INT, SpinResultS2C::msg, PacketCodecs.VAR_INT, SpinResultS2C::chips, SpinResultS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
