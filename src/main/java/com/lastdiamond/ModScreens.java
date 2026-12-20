package com.lastdiamond;

import com.lastdiamond.entity.UpgraderScreenHandler;
import com.lastdiamond.entity.WorkerScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;

public class ModScreens {
	public static final ScreenHandlerType<WorkerScreenHandler> WORKER = Registry.register(Registries.SCREEN_HANDLER,
		LastDiamond.id("worker"), new ExtendedScreenHandlerType<>(WorkerScreenHandler::new, PacketCodecs.VAR_INT));

	public static final ScreenHandlerType<UpgraderScreenHandler> UPGRADER = Registry.register(Registries.SCREEN_HANDLER,
		LastDiamond.id("upgrader"), new ExtendedScreenHandlerType<>(UpgraderScreenHandler::new, net.minecraft.util.math.BlockPos.PACKET_CODEC));

	public static void init() {}
}
