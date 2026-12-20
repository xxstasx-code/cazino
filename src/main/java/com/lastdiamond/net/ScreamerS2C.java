package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ScreamerS2C() implements CustomPayload {
	public static final Id<ScreamerS2C> ID = new Id<>(LastDiamond.id("screamer"));
	public static final PacketCodec<RegistryByteBuf, ScreamerS2C> CODEC = PacketCodec.unit(new ScreamerS2C());
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
