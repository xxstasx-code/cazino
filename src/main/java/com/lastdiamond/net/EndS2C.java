package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** outcome: 0 сохранил деньги (титры), 1 удвоил (титры), 2 Game Over. */
public record EndS2C(int outcome) implements CustomPayload {
	public static final Id<EndS2C> ID = new Id<>(LastDiamond.id("end"));
	public static final PacketCodec<RegistryByteBuf, EndS2C> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, EndS2C::outcome, EndS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
