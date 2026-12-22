package com.lastdiamond;

import com.lastdiamond.block.GameBlock;
import com.lastdiamond.entity.CroupierEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Процедурная генерация этажей казино: каждый раз новая расстановка залов, света и дилеров. Этаж 10 — финальная монетка. */
public class FloorBuilder {
	private static final int Y = 64, HALF = 24, CEIL = Y + 6;
	private static final Block[] FLOOR_A = {Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE};
	private static final Block[] FLOOR_B = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE};
	private static final Block[] WALL = {Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA};

	public static int originX(int floor) { return 200 + floor * 100; }
	public static double arrivalX(int floor) { return originX(floor) + 0.5; }
	public static final double ARRIVAL_Z = 20.5;

	private static void set(ServerWorld w, int x, int y, int z, BlockState s) { w.setBlockState(new BlockPos(x, y, z), s, Block.NOTIFY_LISTENERS); }
	private static void set(ServerWorld w, int x, int y, int z, Block b) { set(w, x, y, z, b.getDefaultState()); }
	private static void fill(ServerWorld w, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
		for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) set(w, x, y, z, b);
	}

	private static BlockState tall(Block b, Direction f, DoubleBlockHalf h) { return b.getDefaultState().with(HorizontalFacingBlock.FACING, f).with(GameBlock.HALF, h); }
	private static void machine(ServerWorld w, int x, int z, Block b, Direction f) {
		set(w, x, Y, z, tall(b, f, DoubleBlockHalf.LOWER)); set(w, x, Y + 1, z, tall(b, f, DoubleBlockHalf.UPPER));
	}
	private static void table(ServerWorld w, int x, int z, Block b, Direction f) { set(w, x, Y, z, b.getDefaultState().with(HorizontalFacingBlock.FACING, f)); }
	private static void stool(ServerWorld w, int x, int z, Direction f) { set(w, x, Y, z, Blocks.SPRUCE_STAIRS.getDefaultState().with(StairsBlock.FACING, f)); }
	private static void dealer(ServerWorld w, double x, double z, Direction f) {
		CroupierEntity c = ModEntities.CROUPIER.create(w);
		if (c == null) return;
		c.refreshPositionAndAngles(x, Y, z, f.asRotation(), 0f);
		c.setAiDisabled(true);
		w.spawnEntity(c);
	}

	/** Строит этаж, если на нём сейчас нет других игроков. */
	public static void build(ServerWorld w, int floor) {
		int ox = originX(floor);
		Box area = new Box(ox - HALF - 2, Y - 2, -HALF - 2, ox + HALF + 3, CEIL + 4, HALF + 3);
		if (!w.getEntitiesByClass(PlayerEntity.class, area, p -> true).isEmpty()) return;
		for (Entity e : w.getEntitiesByClass(Entity.class, area, x -> !(x instanceof PlayerEntity))) e.discard();
		Random r = new Random();
		int tier = floor >= 10 ? 3 : Math.min(2, (floor - 1) / 3);

		fill(w, ox - HALF, Y, -HALF, ox + HALF, CEIL + 1, HALF, Blocks.AIR);
		for (int x = ox - HALF; x <= ox + HALF; x++) for (int z = -HALF; z <= HALF; z++) {
			set(w, x, Y - 1, z, ((x + z) & 1) == 0 ? FLOOR_A[tier] : FLOOR_B[tier]);
			set(w, x, CEIL, z, Blocks.BLACKSTONE);
		}
		for (int y = Y; y < CEIL; y++) {
			for (int x = ox - HALF; x <= ox + HALF; x++) { set(w, x, y, -HALF, y == Y + 3 ? Blocks.GOLD_BLOCK : WALL[tier]); set(w, x, y, HALF, WALL[tier]); }
			for (int z = -HALF; z <= HALF; z++) { set(w, ox - HALF, y, z, WALL[tier]); set(w, ox + HALF, y, z, WALL[tier]); }
		}
		// свет: потолочные лампы и неоновые полосы
		for (int x = ox - 20; x <= ox + 20; x += 5) for (int z = -20; z <= 20; z += 5) set(w, x, CEIL, z, Blocks.SEA_LANTERN);
		for (int x = ox - HALF + 2; x <= ox + HALF - 2; x += 2) { set(w, x, Y + 4, -HALF + 1, ModBlocks.NEON_SIGN); set(w, x, Y + 4, HALF - 1, ModBlocks.NEON_SIGN); }
		for (int z = -HALF + 2; z <= HALF - 2; z += 2) { set(w, ox - HALF + 1, Y + 4, z, ModBlocks.NEON_SIGN); set(w, ox + HALF - 1, Y + 4, z, ModBlocks.NEON_SIGN); }
		// лифт
		fill(w, ox - 1, Y, HALF - 1, ox + 1, Y + 3, HALF - 1, Blocks.GOLD_BLOCK);
		set(w, ox, Y, HALF - 1, ModBlocks.ELEVATOR_PANEL);
		set(w, ox, Y + 1, HALF - 1, Blocks.GLOWSTONE);

		if (floor >= 10) { buildFinale(w, ox); return; }

		List<int[]> zones = new ArrayList<>();
		for (int cx = -16; cx <= 16; cx += 16) for (int cz = -16; cz <= 16; cz += 16) if (!(cx == 0 && cz == 16)) zones.add(new int[]{cx, cz});
		Collections.shuffle(zones, r);
		List<Integer> kinds = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 0, 2));
		Collections.shuffle(kinds, r);
		kinds.add(0, 6); // кассы — всегда
		int count = Math.min(zones.size(), 4 + floor / 2);
		for (int i = 0; i < count; i++) station(w, ox + zones.get(i)[0], zones.get(i)[1], kinds.get(i), r.nextBoolean() ? Direction.SOUTH : Direction.NORTH);
		for (int i = count; i < zones.size(); i++) { // пустые зоны — колонны с золотом
			int cx = ox + zones.get(i)[0], cz = zones.get(i)[1];
			for (int y = Y; y < CEIL; y++) set(w, cx, y, cz, Blocks.POLISHED_BLACKSTONE_BRICKS);
			set(w, cx, Y + 2, cz, Blocks.GOLD_BLOCK);
		}
	}

	private static void station(ServerWorld w, int cx, int cz, int kind, Direction f) {
		int s = f == Direction.SOUTH ? 1 : -1;
		switch (kind) {
			case 0 -> { // игровые автоматы двумя рядами спина к спине
				for (int i = 0; i < 5; i++) {
					machine(w, cx - 2 + i, cz - 2 * s, ModBlocks.SLOT_MACHINE, f); stool(w, cx - 2 + i, cz - 2 * s + s, f);
					machine(w, cx - 2 + i, cz + 2 * s, ModBlocks.SLOT_MACHINE, f.getOpposite()); stool(w, cx - 2 + i, cz + 2 * s - s, f.getOpposite());
				}
			}
			case 1 -> { for (int i = 0; i < 4; i++) { machine(w, cx - 3 + 2 * i, cz - 3 * s, ModBlocks.PLINKO, f); stool(w, cx - 3 + 2 * i, cz - 3 * s + s, f); } }
			case 2 -> { // два блэкджек-стола 2 × 0.9 м с дилерами
				for (int t = 0; t < 2; t++) {
					int x0 = cx - 4 + t * 6;
					table(w, x0, cz, ModBlocks.BLACKJACK, f); table(w, x0 + 1, cz, ModBlocks.BLACKJACK, f);
					dealer(w, x0 + 1.0, cz - s + 0.5, f);
					stool(w, x0, cz + 2 * s, f); stool(w, x0 + 1, cz + 2 * s, f);
				}
			}
			case 3 -> { // рулетка: колесо + 3 блока раскладки
				table(w, cx - 2, cz, ModBlocks.ROULETTE, f);
				for (int i = 1; i <= 3; i++) table(w, cx - 2 + i, cz, ModBlocks.ROULETTE_LAYOUT, f);
				dealer(w, cx + 0.0, cz - s + 0.5, f);
				for (int i = 0; i < 4; i++) stool(w, cx - 2 + i, cz + 2 * s, f);
			}
			case 4 -> { for (int i = -1; i <= 1; i++) { table(w, cx + i, cz, ModBlocks.POKER_TABLE, f); stool(w, cx + i, cz + 2 * s, f); } dealer(w, cx + 0.5, cz - s + 0.5, f); }
			case 5 -> { for (int i = 0; i < 3; i++) { machine(w, cx - 2 + 2 * i, cz - 3 * s, ModBlocks.UPGRADER, f); stool(w, cx - 2 + 2 * i, cz - 3 * s + s, f); } }
			default -> { // кассы обмена: изумруд, золото, алмаз → $
				for (int i = 0; i < 3; i++) { table(w, cx - 2 + 2 * i, cz, ModBlocks.CASHIER, f); set(w, cx - 2 + 2 * i, Y + 1, cz, Blocks.GOLD_BLOCK); }
			}
		}
	}

	private static void buildFinale(ServerWorld w, int ox) {
		fill(w, ox - 6, Y - 1, -6, ox + 6, Y - 1, 6, Blocks.GOLD_BLOCK);
		for (int y = Y; y < Y + 4; y++) for (int a : new int[]{-6, 6}) { set(w, ox + a, y, -6, Blocks.GOLD_BLOCK); set(w, ox + a, y, 6, Blocks.GOLD_BLOCK); }
		set(w, ox, Y, 0, ModBlocks.COIN_TABLE);
		set(w, ox, Y + 1, 0, Blocks.GLOWSTONE);
		for (int dx : new int[]{-3, 3}) for (int dz : new int[]{-3, 3}) { for (int y = Y; y < Y + 5; y++) set(w, ox + dx, y, dz, Blocks.GOLD_BLOCK); set(w, ox + dx, Y + 5, dz, Blocks.SEA_LANTERN); }
	}
}
