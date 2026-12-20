package com.lastdiamond.entity;

import com.lastdiamond.ModScreens;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Инвентарь помощника: слоты 0–17 рюкзак, 18–21 броня, 22–23 руки, затем инвентарь игрока. */
public class WorkerScreenHandler extends ScreenHandler {
	public final PrisonerEntity worker;
	private final Inventory inv;

	public WorkerScreenHandler(int syncId, PlayerInventory pi, int entityId) {
		super(ModScreens.WORKER, syncId);
		Entity e = pi.player.getWorld().getEntityById(entityId);
		worker = e instanceof PrisonerEntity p ? p : null;
		inv = worker != null ? worker.inv() : new SimpleInventory(WorkerInventory.STORAGE + 6);

		for (int i = 0; i < WorkerInventory.STORAGE; i++) addSlot(new Slot(inv, i, 8 + (i % 9) * 18, 98 + (i / 9) * 18));
		for (int i = 0; i < 4; i++) addSlot(new ArmorSlot(inv, 18 + i, 8, 18 + i * 18, WorkerInventory.EQ[i]));
		addSlot(new Slot(inv, 22, 104, 18));
		addSlot(new Slot(inv, 23, 104, 36));
		for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(pi, 9 + r * 9 + c, 8 + c * 18, 150 + r * 18));
		for (int c = 0; c < 9; c++) addSlot(new Slot(pi, c, 8 + c * 18, 208));
	}

	private static class ArmorSlot extends Slot {
		private final EquipmentSlot es;
		ArmorSlot(Inventory inv, int i, int x, int y, EquipmentSlot es) { super(inv, i, x, y); this.es = es; }
		@Override public boolean canInsert(ItemStack s) { return s.getItem() instanceof ArmorItem a && a.getSlotType() == es; }
		@Override public int getMaxItemCount() { return 1; }
	}

	@Override
	public boolean canUse(PlayerEntity p) {
		return worker != null && worker.isAlive() && worker.squaredDistanceTo(p) < 64 && worker.isOwnedBy(p);
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int idx) {
		ItemStack orig = ItemStack.EMPTY;
		Slot slot = slots.get(idx);
		if (slot != null && slot.hasStack()) {
			ItemStack st = slot.getStack();
			orig = st.copy();
			if (idx < 24) {
				if (!insertItem(st, 24, slots.size(), true)) return ItemStack.EMPTY;
			} else {
				boolean moved = false;
				for (int i = 18; i < 22 && !moved; i++)
					if (slots.get(i).canInsert(st) && !slots.get(i).hasStack()) moved = insertItem(st, i, i + 1, false);
				if (!moved && !insertItem(st, 0, WorkerInventory.STORAGE, false)) return ItemStack.EMPTY;
			}
			if (st.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
		}
		return orig;
	}
}
