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

public class SlotMachineBlock extends HorizontalFacingBlock {
	public static final MapCodec<SlotMachineBlock> CODEC = createCodec(SlotMachineBlock::new);

	public SlotMachineBlock(Settings s) {
		super(s);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override protected MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }

	@Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(FACING); }

	@Override public BlockState getPlacementState(ItemPlacementContext c) {
		return getDefaultState().with(FACING, c.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (world.isClient && LastDiamond.slotOpener != null) LastDiamond.slotOpener.accept(pos);
		return ActionResult.SUCCESS;
	}
}
