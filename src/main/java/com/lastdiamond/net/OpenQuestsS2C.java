package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record OpenQuestsS2C() implements CustomPayload {
	public static final Id<OpenQuestsS2C> ID = new Id<>(LastDiamond.id("open_quests"));
	public static final PacketCodec<RegistryByteBuf, OpenQuestsS2C> CODEC = PacketCodec.unit(new OpenQuestsS2C());
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
