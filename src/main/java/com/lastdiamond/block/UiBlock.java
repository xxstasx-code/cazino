package com.lastdiamond.block;

import com.lastdiamond.RunManager;
import com.lastdiamond.net.OpenUiS2C;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Интерактивные блоки: 2 гардероб, 3 измельчитель частей тела, 4 лифт, 5 финальная монетка, 6 сиденье лимузина. */
public class UiBlock extends Block {
	public static final MapCodec<UiBlock> CODEC = createCodec(s -> new UiBlock(s, 0));
	public final int kind;

	public UiBlock(Settings s, int kind) { super(s); this.kind = kind; }

	@Override protected MapCodec<? extends Block> getCodec() { return CODEC; }

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (!world.isClient && player instanceof ServerPlayerEntity sp) {
			if (kind == 6) RunManager.start(sp);
			else if (kind == 5) RunManager.openFinale(sp);
			else ServerPlayNetworking.send(sp, new OpenUiS2C(kind));
		}
		return ActionResult.SUCCESS;
	}
}
