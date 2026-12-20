package com.lastdiamond.entity;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;

/** 0..17 — рюкзак; 18..21 — шлем, нагрудник, поножи, ботинки; 22 — основная рука; 23 — вторая рука. */
public class WorkerInventory implements Inventory {
	public static final int STORAGE = 18;
	public static final EquipmentSlot[] EQ = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
		EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	public final SimpleInventory storage = new SimpleInventory(STORAGE);
	private final MobEntity e;

	public WorkerInventory(MobEntity e) { this.e = e; }

	@Override public int size() { return STORAGE + EQ.length; }

	@Override
	public boolean isEmpty() {
		for (int i = 0; i < size(); i++) if (!getStack(i).isEmpty()) return false;
		return true;
	}

	@Override public ItemStack getStack(int i) { return i < STORAGE ? storage.getStack(i) : e.getEquippedStack(EQ[i - STORAGE]); }

	@Override
	public ItemStack removeStack(int i, int amount) {
		if (i < STORAGE) return storage.removeStack(i, amount);
		ItemStack s = getStack(i);
		if (s.isEmpty()) return ItemStack.EMPTY;
		ItemStack r = s.split(amount);
		if (s.isEmpty()) e.equipStack(EQ[i - STORAGE], ItemStack.EMPTY);
		return r;
	}

	@Override
	public ItemStack removeStack(int i) {
		if (i < STORAGE) return storage.removeStack(i);
		ItemStack s = e.getEquippedStack(EQ[i - STORAGE]);
		e.equipStack(EQ[i - STORAGE], ItemStack.EMPTY);
		return s;
	}

	@Override
	public void setStack(int i, ItemStack s) {
		if (i < STORAGE) storage.setStack(i, s); else e.equipStack(EQ[i - STORAGE], s);
	}

	@Override public void markDirty() {}
	@Override public boolean canPlayerUse(PlayerEntity p) { return true; }

	@Override
	public void clear() {
		storage.clear();
		for (EquipmentSlot s : EQ) e.equipStack(s, ItemStack.EMPTY);
	}
}
