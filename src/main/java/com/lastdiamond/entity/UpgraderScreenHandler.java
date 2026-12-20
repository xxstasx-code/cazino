package com.lastdiamond.entity;

import com.lastdiamond.ModScreens;
import com.lastdiamond.Quests;
import com.lastdiamond.Upgrades;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Апгрейдер: кладёшь предмет в слот, выбираешь шанс (кнопка = шанс в %), при успехе получаешь улучшенный предмет, иначе предмет сгорает. */
public class UpgraderScreenHandler extends ScreenHandler {
	private final SimpleInventory input = new SimpleInventory(1);
	private final BlockPos pos;

	public UpgraderScreenHandler(int syncId, PlayerInventory pi, BlockPos pos) {
		super(ModScreens.UPGRADER, syncId);
		this.pos = pos;
		addSlot(new Slot(input, 0, 80, 34));
		for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(pi, 9 + r * 9 + c, 8 + c * 18, 98 + r * 18));
		for (int c = 0; c < 9; c++) addSlot(new Slot(pi, c, 8 + c * 18, 156));
	}

	public ItemStack inputStack() { return input.getStack(0); }

	public static ExtendedScreenHandlerFactory<BlockPos> factory(BlockPos pos) {
		return new ExtendedScreenHandlerFactory<>() {
			@Override public BlockPos getScreenOpeningData(ServerPlayerEntity p) { return pos; }
			@Override public Text getDisplayName() { return Text.translatable("block.lastdiamond.upgrader"); }
			@Override public ScreenHandler createMenu(int id, PlayerInventory pi, PlayerEntity p) { return new UpgraderScreenHandler(id, pi, pos); }
		};
	}

	@Override
	public boolean onButtonClick(PlayerEntity p, int chance) {
		if (chance < 5 || chance > 95 || chance % 5 != 0) return false;
		ItemStack s = input.getStack(0);
		ItemStack result = Upgrades.preview(s, chance);
		if (result.isEmpty()) return false;
		s.decrement(1);
		boolean ok = p.getRandom().nextInt(100) < chance;
		if (ok) {
			p.getInventory().offerOrDrop(result);
			p.sendMessage(Text.translatable("msg.lastdiamond.upgrade_ok", result.getName()), true);
		} else p.sendMessage(Text.translatable("msg.lastdiamond.upgrade_fail"), true);
		p.getWorld().playSound(null, pos, ok ? SoundEvents.ENTITY_PLAYER_LEVELUP : SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.BLOCKS, 0.9f, 1f);
		if (ok && p instanceof ServerPlayerEntity sp) Quests.add(sp, 6, 1);
		return true;
	}

	@Override public boolean canUse(PlayerEntity p) { return p.squaredDistanceTo(Vec3d.ofCenter(pos)) < 64; }

	@Override
	public ItemStack quickMove(PlayerEntity player, int idx) {
		ItemStack orig = ItemStack.EMPTY;
		Slot slot = slots.get(idx);
		if (slot != null && slot.hasStack()) {
			ItemStack st = slot.getStack();
			orig = st.copy();
			if (idx == 0) { if (!insertItem(st, 1, slots.size(), true)) return ItemStack.EMPTY; }
			else if (!insertItem(st, 0, 1, false)) return ItemStack.EMPTY;
			if (st.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
		}
		return orig;
	}

	@Override
	public void onClosed(PlayerEntity p) {
		super.onClosed(p);
		dropInventory(p, input);
	}
}
