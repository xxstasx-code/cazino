package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** kind: 1 магазин билетов, 2 гардероб, 3 измельчитель, 4 лифт, 5 финальная игра. */
public record OpenUiS2C(int kind) implements CustomPayload {
	public static final Id<OpenUiS2C> ID = new Id<>(LastDiamond.id("open_ui"));
	public static final PacketCodec<RegistryByteBuf, OpenUiS2C> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, OpenUiS2C::kind, OpenUiS2C::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
