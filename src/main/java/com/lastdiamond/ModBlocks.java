package com.lastdiamond;

import com.lastdiamond.block.DebtBookBlock;
import com.lastdiamond.block.GameBlock;
import com.lastdiamond.block.UiBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModBlocks {
	public static final Block SLOT_MACHINE = reg("slot_machine", new GameBlock(
		AbstractBlock.Settings.create().mapColor(MapColor.RED).strength(3.0f).sounds(BlockSoundGroup.METAL).luminance(s -> 5), 6));
	public static final Block NEON_SIGN = reg("neon_sign", new Block(
		AbstractBlock.Settings.create().mapColor(MapColor.MAGENTA).strength(0.6f).sounds(BlockSoundGroup.GLASS).luminance(s -> 15)));
	public static final Block DEBT_BOOK = reg("debt_book", new DebtBookBlock(
		AbstractBlock.Settings.create().mapColor(MapColor.DARK_RED).strength(0.8f).sounds(BlockSoundGroup.WOOD).nonOpaque()));

	private static AbstractBlock.Settings machine(MapColor c) { return AbstractBlock.Settings.create().mapColor(c).strength(3.0f).sounds(BlockSoundGroup.METAL).luminance(s -> 4); }
	public static final Block PLINKO = reg("plinko_machine", new GameBlock(machine(MapColor.BLUE), 0));
	public static final Block BLACKJACK = reg("blackjack_table", new GameBlock(machine(MapColor.GREEN), 1));
	public static final Block ROULETTE = reg("roulette_table", new GameBlock(machine(MapColor.RED), 2));
	public static final Block CASHIER = reg("cashier_desk", new GameBlock(machine(MapColor.GOLD), 3));

	public static final Block ROULETTE_LAYOUT = reg("roulette_layout", new GameBlock(machine(MapColor.GREEN), 2));
	public static final Block POKER_TABLE = reg("poker_table", new GameBlock(machine(MapColor.GREEN), 4));
	public static final Block UPGRADER = reg("upgrader", new GameBlock(machine(MapColor.PURPLE), 5));

	private static AbstractBlock.Settings solid(MapColor c, float hard) { return AbstractBlock.Settings.create().mapColor(c).strength(hard).sounds(BlockSoundGroup.WOOD); }
	public static final Block CARDBOARD_BOX = reg("cardboard_box", new Block(solid(MapColor.BROWN, 0.2f)));
	public static final Block WARDROBE = reg("wardrobe", new UiBlock(solid(MapColor.BROWN, 2.0f), 2));
	public static final Block BODY_SHREDDER = reg("body_shredder", new UiBlock(AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(5f).sounds(BlockSoundGroup.METAL).luminance(s -> 6), 3));
	public static final Block ELEVATOR_PANEL = reg("elevator_panel", new UiBlock(AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(-1f, 3600000f).sounds(BlockSoundGroup.METAL).luminance(s -> 10), 4));
	public static final Block COIN_TABLE = reg("coin_table", new UiBlock(AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(-1f, 3600000f).sounds(BlockSoundGroup.METAL).luminance(s -> 12), 5));
	public static final Block LIMO_SEAT = reg("limo_seat", new UiBlock(AbstractBlock.Settings.create().mapColor(MapColor.BLACK).strength(-1f, 3600000f).sounds(BlockSoundGroup.WOOL), 6));

	private static Block reg(String n, Block b) { return Registry.register(Registries.BLOCK, LastDiamond.id(n), b); }
	public static void init() {}
}
