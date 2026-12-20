package com.lastdiamond.block;

import com.lastdiamond.entity.PrisonerEntity;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Долговая книга: если её сломать — пленники поблизости освобождаются от долга (и их можно расковать ключом). */
public class DebtBookBlock extends Block {
	private static final VoxelShape SHAPE = VoxelShapes.cuboid(0.125, 0, 0.125, 0.875, 0.1875, 0.875);

	public DebtBookBlock(Settings s) { super(s); }

	@Override protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) { return SHAPE; }

	@Override
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (!world.isClient) {
			for (PrisonerEntity p : world.getEntitiesByClass(PrisonerEntity.class, new Box(pos).expand(40), e -> true)) {
				p.setDebtCleared(true);
			}
			player.sendMessage(Text.translatable("msg.lastdiamond.debt_broken"), true);
		}
		return super.onBreak(world, pos, state, player);
	}
}
