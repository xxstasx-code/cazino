package com.lastdiamond;

import com.lastdiamond.item.*;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public class ModItems {
	public static final Item CHIP = reg("chip", new Item(new Item.Settings()));
	public static final Item PLAYING_CARD = reg("playing_card", new CardItem(new Item.Settings().maxDamage(300), 3f));
	public static final Item ACE_CARD = reg("ace_card", new CardItem(new Item.Settings().maxDamage(500).rarity(Rarity.RARE), 5f));
	public static final Item CHIP_STACK = reg("chip_stack", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
	public static final Item GOLDEN_KEY = reg("golden_key", new Item(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
	public static final Item WHITE_POWDER = reg("white_powder", new DrugItem(new Item.Settings(), true));
	public static final Item CIGARETTE = reg("cigarette", new DrugItem(new Item.Settings(), false));
	public static final Item CELL_KEY = reg("cell_key", new Item(new Item.Settings().maxCount(16)));
	public static final Item GOLDEN_CONTRACT = reg("golden_contract", new Item(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON)));
	public static final Item OLD_BOOT = reg("old_boot", new FlavorItem(new Item.Settings(), "old_boot"));
	public static final Item RETRY_NOTE = reg("retry_note", new FlavorItem(new Item.Settings(), "retry_note"));

	public static final Item DICE = reg("dice", new DiceItem(new Item.Settings().maxDamage(200)));
	public static final Item CHIP_LAUNCHER = reg("chip_launcher", new ChipLauncherItem(new Item.Settings().maxDamage(400).rarity(Rarity.UNCOMMON)));
	public static final Item CUE = reg("cue", new CasinoMeleeItem(ToolMaterials.IRON,
		new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.IRON, 3, -2.0f)), "cue"));
	public static final Item BOUNCER_BAT = reg("bouncer_bat", new CasinoMeleeItem(ToolMaterials.IRON,
		new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.IRON, 6, -3.2f)).rarity(Rarity.UNCOMMON), "bouncer_bat"));

	public static final Item ANGEL_REEL = reg("angel_reel", new PowerItem(new Item.Settings().maxCount(16), 0));
	public static final Item DEVIL_REEL = reg("devil_reel", new PowerItem(new Item.Settings().maxCount(16), 1));
	public static final Item SCREWDRIVER = reg("screwdriver", new PowerItem(new Item.Settings().maxCount(16), 2));
	public static final Item GOLDEN_CHIP = reg("golden_chip", new PowerItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON), 3));
	public static final Item TASER = reg("taser", new PowerItem(new Item.Settings().maxCount(16), 4));
	public static final Item QUOTA_GUN = reg("quota_gun", new PowerItem(new Item.Settings().maxCount(16).rarity(Rarity.RARE), 5));
	public static final Item GAMBLERS_CONFIDENCE = reg("gamblers_confidence", new PowerItem(new Item.Settings().maxCount(16), 6));
	public static final Item HOLY_STATUE = reg("holy_statue", new PowerItem(new Item.Settings().maxCount(16).rarity(Rarity.RARE), 7));
	public static final Item BONUS_DRAW = reg("bonus_draw", new PowerItem(new Item.Settings().maxCount(16), 8));
	public static final Item MYSTERY_BOX = reg("mystery_box", new PowerItem(new Item.Settings().maxCount(16).rarity(Rarity.EPIC), 9));

	public static final Item SLOT_MACHINE = reg("slot_machine", new BlockItem(ModBlocks.SLOT_MACHINE, new Item.Settings()));
	public static final Item NEON_SIGN = reg("neon_sign", new BlockItem(ModBlocks.NEON_SIGN, new Item.Settings()));
	public static final Item DEBT_BOOK = reg("debt_book", new BlockItem(ModBlocks.DEBT_BOOK, new Item.Settings()));

	public static final Item PLINKO = reg("plinko_machine", new BlockItem(ModBlocks.PLINKO, new Item.Settings()));
	public static final Item BLACKJACK = reg("blackjack_table", new BlockItem(ModBlocks.BLACKJACK, new Item.Settings()));
	public static final Item ROULETTE = reg("roulette_table", new BlockItem(ModBlocks.ROULETTE, new Item.Settings()));
	public static final Item CASHIER = reg("cashier_desk", new BlockItem(ModBlocks.CASHIER, new Item.Settings()));

	public static final Item ROULETTE_LAYOUT = reg("roulette_layout", new BlockItem(ModBlocks.ROULETTE_LAYOUT, new Item.Settings()));
	public static final Item CARDBOARD_BOX = reg("cardboard_box", new BlockItem(ModBlocks.CARDBOARD_BOX, new Item.Settings()));
	public static final Item WARDROBE = reg("wardrobe", new BlockItem(ModBlocks.WARDROBE, new Item.Settings()));
	public static final Item BODY_SHREDDER = reg("body_shredder", new BlockItem(ModBlocks.BODY_SHREDDER, new Item.Settings()));
	public static final Item ELEVATOR_PANEL = reg("elevator_panel", new BlockItem(ModBlocks.ELEVATOR_PANEL, new Item.Settings()));
	public static final Item COIN_TABLE = reg("coin_table", new BlockItem(ModBlocks.COIN_TABLE, new Item.Settings()));
	public static final Item LIMO_SEAT = reg("limo_seat", new BlockItem(ModBlocks.LIMO_SEAT, new Item.Settings()));
	public static final Item POKER = reg("poker_table", new BlockItem(ModBlocks.POKER_TABLE, new Item.Settings()));
	public static final Item UPGRADER = reg("upgrader", new BlockItem(ModBlocks.UPGRADER, new Item.Settings()));
	public static final Item GUARD_EGG = reg("guard_spawn_egg", new SpawnEggItem(ModEntities.GUARD, 0x444455, 0xB0B0B0, new Item.Settings()));
	public static final Item SHADY_EGG = reg("shady_dealer_spawn_egg", new SpawnEggItem(ModEntities.SHADY_DEALER, 0x202020, 0x707070, new Item.Settings()));

	public static final Item CROUPIER_EGG = reg("croupier_spawn_egg", new SpawnEggItem(ModEntities.CROUPIER, 0xE8E4D0, 0x111111, new Item.Settings()));
	public static final Item OWNER_EGG = reg("casino_owner_spawn_egg", new SpawnEggItem(ModEntities.CASINO_OWNER, 0xD4AF37, 0x1E783C, new Item.Settings()));
	public static final Item PRISONER_EGG = reg("prisoner_spawn_egg", new SpawnEggItem(ModEntities.PRISONER, 0x78787D, 0xE67820, new Item.Settings()));

	private static Item reg(String n, Item i) { return Registry.register(Registries.ITEM, LastDiamond.id(n), i); }
	public static void init() {}
}
