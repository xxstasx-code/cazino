package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record OpenInventoryC2S(int entityId) implements CustomPayload {
	public static final Id<OpenInventoryC2S> ID = new Id<>(LastDiamond.id("open_inventory"));
	public static final PacketCodec<RegistryByteBuf, OpenInventoryC2S> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, OpenInventoryC2S::entityId, OpenInventoryC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
