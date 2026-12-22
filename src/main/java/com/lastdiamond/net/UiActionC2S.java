package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** kind: 1 магазин (a = номер товара), 2 гардероб (a = часть, b = вариант), 3 измельчитель (a = часть, b = 0 продать / 1 вернуть), 4 лифт (a = этаж, 0 = выйти), 5 финал (a = 0 сохранить / 1 удвоить). */
public record UiActionC2S(int kind, int a, int b) implements CustomPayload {
	public static final Id<UiActionC2S> ID = new Id<>(LastDiamond.id("ui_action"));
	public static final PacketCodec<RegistryByteBuf, UiActionC2S> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, UiActionC2S::kind, PacketCodecs.VAR_INT, UiActionC2S::a, PacketCodecs.VAR_INT, UiActionC2S::b, UiActionC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
