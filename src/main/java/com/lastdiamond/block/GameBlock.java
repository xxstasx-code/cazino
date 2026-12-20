package com.lastdiamond.block;

import com.lastdiamond.LastDiamond;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Игровой стол/автомат. game: 0 плинко, 1 блэкджек, 2 рулетка, 3 касса. */
public class GameBlock extends HorizontalFacingBlock {
	public static final MapCodec<GameBlock> CODEC = createCodec(s -> new GameBlock(s, 0));
	public final int game;

	public GameBlock(Settings s, int game) {
		super(s);
		this.game = game;
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override protected MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }
	@Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(FACING); }

	@Override public BlockState getPlacementState(ItemPlacementContext c) {
		return getDefaultState().with(FACING, c.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (game == 5) {
			if (!world.isClient) player.openHandledScreen(com.lastdiamond.entity.UpgraderScreenHandler.factory(pos));
			return ActionResult.SUCCESS;
		}
		if (world.isClient && LastDiamond.gameOpener != null) LastDiamond.gameOpener.accept(game, pos);
		return ActionResult.SUCCESS;
	}
}
