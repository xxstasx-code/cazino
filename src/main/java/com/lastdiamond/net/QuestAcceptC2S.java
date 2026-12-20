package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record QuestAcceptC2S(int id) implements CustomPayload {
	public static final Id<QuestAcceptC2S> ID = new Id<>(LastDiamond.id("quest_accept"));
	public static final PacketCodec<RegistryByteBuf, QuestAcceptC2S> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, QuestAcceptC2S::id, QuestAcceptC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
