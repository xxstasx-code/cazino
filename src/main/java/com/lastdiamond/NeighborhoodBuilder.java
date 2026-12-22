package com.lastdiamond;

import com.lastdiamond.entity.ShadyDealerEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Квартал: магазин одежды (картонная коробка, гардероб) → будка с измельчителем частей тела → тёмный переулок с мутным типом → чёрный лимузин.
 * Строится один раз в измерении lastdiamond:casino.
 */
public class NeighborhoodBuilder {
	public static final double SPAWN_X = 7.5, SPAWN_Z = 2.5, LIMO_X = 49.5, LIMO_Z = 1.5;
	private static final int Y = 64;

	static void set(ServerWorld w, int x, int y, int z, Block b) { w.setBlockState(new BlockPos(x, y, z), b.getDefaultState(), Block.NOTIFY_LISTENERS); }
	static void set(ServerWorld w, int x, int y, int z, BlockState s) { w.setBlockState(new BlockPos(x, y, z), s, Block.NOTIFY_LISTENERS); }
	static void fill(ServerWorld w, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(w, x, y, z, b);
	}
	/** Стены прямоугольника без пола и крыши. */
	static void walls(ServerWorld w, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
		for (int y = y1; y <= y2; y++) {
			for (int x = x1; x <= x2; x++) { set(w, x, y, z1, b); set(w, x, y, z2, b); }
			for (int z = z1; z <= z2; z++) { set(w, x1, y, z, b); set(w, x2, y, z, b); }
		}
	}

	public static void build(ServerWorld w) {
		// улица и тротуар
		fill(w, -8, Y - 1, -8, 64, Y - 1, 16, Blocks.GRAY_CONCRETE);
		fill(w, -8, Y - 1, -8, 64, Y - 1, -6, Blocks.SMOOTH_STONE);
		fill(w, -8, Y, -8, 64, Y + 14, 16, Blocks.AIR);

		// ---- магазин одежды (x0..14, z0..10), дверь на восток ----
		fill(w, 0, Y - 1, 0, 14, Y - 1, 10, Blocks.POLISHED_ANDESITE);
		walls(w, 0, Y, 0, 14, Y + 4, 10, Blocks.BRICKS);
		fill(w, 0, Y + 5, 0, 14, Y + 5, 10, Blocks.STONE_BRICKS);
		fill(w, 14, Y, 4, 14, Y + 1, 6, Blocks.AIR);                         // дверной проём
		for (int x : new int[]{3, 11}) for (int z : new int[]{3, 8}) set(w, x, Y + 4, z, Blocks.GLOWSTONE);
		set(w, 7, Y + 4, 5, Blocks.GLOWSTONE);
		fill(w, 3, Y + 1, 0, 11, Y + 2, 0, Blocks.GLASS_PANE);                // витрина
		// картонная коробка: кольцо блоков вокруг точки появления, выход на юг
		for (int x = 6; x <= 8; x++) for (int z = 1; z <= 3; z++) if (!(x == 7 && z == 2) && !(x == 7 && z == 3)) set(w, x, Y, z, ModBlocks.CARDBOARD_BOX);
		// гардероб (шкаф для смены имиджа)
		set(w, 12, Y, 2, ModBlocks.WARDROBE); set(w, 12, Y + 1, 2, ModBlocks.WARDROBE);
		fill(w, 10, Y, 9, 13, Y, 9, Blocks.BOOKSHELF);

		// ---- будка «Измельчитель частей тела» (x17..21, z3..7) ----
		fill(w, 17, Y - 1, 3, 21, Y - 1, 7, Blocks.IRON_BLOCK);
		walls(w, 17, Y, 3, 21, Y + 2, 7, Blocks.GRAY_STAINED_GLASS);
		fill(w, 17, Y + 3, 3, 21, Y + 3, 7, Blocks.IRON_BLOCK);
		fill(w, 17, Y, 5, 17, Y + 1, 5, Blocks.AIR);                         // вход с запада
		set(w, 19, Y, 5, ModBlocks.BODY_SHREDDER);
		set(w, 19, Y + 3, 5, Blocks.SEA_LANTERN);
		set(w, 19, Y + 2, 5, Blocks.RED_STAINED_GLASS);

		// ---- тёмный переулок (x24..40, z2..8), света нет ----
		fill(w, 24, Y - 1, 2, 40, Y - 1, 8, Blocks.BLACK_CONCRETE);
		walls(w, 24, Y, 2, 40, Y + 5, 8, Blocks.BLACKSTONE);
		fill(w, 24, Y, 3, 24, Y + 3, 7, Blocks.AIR);                          // вход с запада
		fill(w, 40, Y, 3, 40, Y + 3, 7, Blocks.AIR);                          // выход на восток
		for (int[] c : new int[][]{{26, 3}, {30, 7}, {37, 3}, {38, 7}}) set(w, c[0], Y, c[1], Blocks.CAULDRON);
		set(w, 27, Y, 7, Blocks.BARREL); set(w, 36, Y, 7, Blocks.BARREL);
		ShadyDealerEntity d = ModEntities.SHADY_DEALER.create(w);
		if (d != null) { d.refreshPositionAndAngles(33.5, Y, 5.5, 90f, 0f); d.setAiDisabled(true); w.spawnEntity(d); }

		// ---- чёрный лимузин (x46..56, z3..7) ----
		fill(w, 44, Y - 1, 0, 60, Y - 1, 10, Blocks.BLACK_CONCRETE);
		fill(w, 46, Y, 3, 56, Y + 1, 7, Blocks.BLACK_CONCRETE);
		fill(w, 47, Y, 4, 55, Y + 1, 6, Blocks.AIR);
		fill(w, 46, Y + 2, 3, 56, Y + 2, 7, Blocks.BLACK_CONCRETE);
		for (int x = 48; x <= 54; x += 2) { set(w, x, Y + 1, 3, Blocks.BLACK_STAINED_GLASS); set(w, x, Y + 1, 7, Blocks.BLACK_STAINED_GLASS); }
		fill(w, 48, Y, 3, 49, Y + 1, 3, Blocks.AIR);                          // дверь с севера
		for (int x : new int[]{47, 55}) for (int z : new int[]{3, 7}) set(w, x, Y - 0, z, Blocks.COAL_BLOCK);
		set(w, 56, Y + 1, 3, Blocks.SHROOMLIGHT); set(w, 56, Y + 1, 7, Blocks.SHROOMLIGHT);   // фары
		set(w, 46, Y + 1, 5, Blocks.RED_NETHER_BRICKS);
		set(w, 51, Y + 2, 5, Blocks.SEA_LANTERN);
		set(w, 48, Y, 5, ModBlocks.LIMO_SEAT);                                // «сесть» — ПКМ
		set(w, 49, Y, 5, ModBlocks.LIMO_SEAT);
	}
}
