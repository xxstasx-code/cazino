package com.lastdiamond.net;

import com.lastdiamond.LastDiamond;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** task: 0 следовать, 1 стоять, 2 охранять, 3 собирать, 4 позвать к себе. */
public record SetTaskC2S(int entityId, int task) implements CustomPayload {
	public static final Id<SetTaskC2S> ID = new Id<>(LastDiamond.id("set_task"));
	public static final PacketCodec<RegistryByteBuf, SetTaskC2S> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, SetTaskC2S::entityId, PacketCodecs.VAR_INT, SetTaskC2S::task, SetTaskC2S::new);
	@Override public Id<? extends CustomPayload> getId() { return ID; }
}
