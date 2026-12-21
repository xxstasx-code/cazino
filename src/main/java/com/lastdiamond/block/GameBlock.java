package com.lastdiamond.block;

import com.lastdiamond.LastDiamond;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.World;

/**
 * Игровой автомат или стол в реальных габаритах (1 блок = 1 м).
 * game: 0 плинко, 1 блэкджек, 2 рулетка, 3 касса, 4 покер, 5 апгрейдер, 6 игровой автомат.
 * Автоматы (0, 5, 6) — по 2 блока в высоту (1.8 м), столы (1, 2, 4) — высотой 0.75 м.
 */
public class GameBlock extends HorizontalFacingBlock {
	public static final MapCodec<GameBlock> CODEC = createCodec(s -> new GameBlock(s, 0));
	public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;
	private static final VoxelShape TABLE = VoxelShapes.cuboid(0, 0, 0, 1, 0.75, 1);
	public final int game;

	public GameBlock(Settings s, int game) {
		super(s);
		this.game = game;
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(HALF, DoubleBlockHalf.LOWER));
	}

	public boolean tall() { return game == 0 || game == 5 || game == 6; }
	public boolean table() { return game == 1 || game == 2 || game == 4; }

	@Override protected MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }
	@Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(FACING, HALF); }

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) { return table() ? TABLE : VoxelShapes.fullCube(); }

	@Override
	public BlockState getPlacementState(ItemPlacementContext c) {
		BlockPos pos = c.getBlockPos();
		World world = c.getWorld();
		if (tall() && (pos.getY() >= world.getTopY() - 1 || !world.getBlockState(pos.up()).canReplace(c))) return null;
		return getDefaultState().with(FACING, c.getHorizontalPlayerFacing().getOpposite()).with(HALF, DoubleBlockHalf.LOWER);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		if (tall()) world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_ALL);
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (tall() && dir.getAxis() == Direction.Axis.Y && (state.get(HALF) == DoubleBlockHalf.LOWER) == (dir == Direction.UP)) {
			return neighbor.isOf(this) && neighbor.get(HALF) != state.get(HALF) ? state : Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(state, dir, neighbor, world, pos, neighborPos);
	}

	@Override
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (tall() && !world.isClient && state.get(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos low = pos.down();
			BlockState ls = world.getBlockState(low);
			if (ls.isOf(this) && ls.get(HALF) == DoubleBlockHalf.LOWER) world.breakBlock(low, !player.isCreative(), player);
		}
		return super.onBreak(world, pos, state, player);
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (game == 5) {
			if (!world.isClient) player.openHandledScreen(com.lastdiamond.entity.UpgraderScreenHandler.factory(pos));
			return ActionResult.SUCCESS;
		}
		if (world.isClient) {
			if (game == 6) { if (LastDiamond.slotOpener != null) LastDiamond.slotOpener.accept(pos); }
			else if (LastDiamond.gameOpener != null) LastDiamond.gameOpener.accept(game, pos);
		}
		return ActionResult.SUCCESS;
	}
}
