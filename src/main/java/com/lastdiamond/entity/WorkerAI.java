package com.lastdiamond.entity;

import net.minecraft.block.*;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Рабочее поведение помощника: шахта, лес, разведение животных, ферма. Выполняется только на сервере. */
public class WorkerAI {
	private final PrisonerEntity w;
	private BlockPos target, stairOrigin;
	private Direction dir = Direction.NORTH;
	private int progress, stuck, cooldown, stair;
	private boolean hinted, noFoodHint;
	private AnimalEntity victim;
	private final List<BlockPos> tree = new ArrayList<>();
	private final Set<BlockPos> blacklist = new HashSet<>();

	public WorkerAI(PrisonerEntity w) { this.w = w; }

	public void reset() {
		target = null; victim = null; progress = 0; stuck = 0; cooldown = 0; stair = 0;
		hinted = false; noFoodHint = false;
		tree.clear(); blacklist.clear();
		stairOrigin = w.getBlockPos();
		dir = w.getHorizontalFacing();
	}

	private ServerWorld sw() { return (ServerWorld) w.getWorld(); }
	private boolean passable(BlockPos p) { return sw().getBlockState(p).getCollisionShape(sw(), p).isEmpty(); }
	private boolean fluidAround(BlockPos p) {
		for (Direction d : Direction.values()) if (!sw().getFluidState(p.offset(d)).isEmpty()) return true;
		return !sw().getFluidState(p).isEmpty();
	}

	public void tick(PlayerEntity o, int task) {
		if (cooldown > 0) { cooldown--; return; }
		if (!hinted) {
			hinted = true;
			if ((task == PrisonerEntity.T_MINE || task == PrisonerEntity.T_CHOP) && w.getMainHandStack().isEmpty())
				o.sendMessage(Text.translatable("msg.lastdiamond.need_tool"), true);
		}
		switch (task) {
			case PrisonerEntity.T_MINE -> mine();
			case PrisonerEntity.T_CHOP -> chop();
			case PrisonerEntity.T_BREED -> breed(o);
			case PrisonerEntity.T_FARM -> farm();
		}
	}

	// ---------------- общие помощники ----------------
	private boolean moveNear(BlockPos p) {
		List<BlockPos> c = new ArrayList<>();
		for (Direction d : Direction.values()) { BlockPos q = p.offset(d); if (passable(q)) c.add(q); }
		c.sort(Comparator.comparingDouble(q -> q.getSquaredDistance(w.getPos())));
		for (BlockPos q : c) if (w.getNavigation().startMovingTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 1.0)) return true;
		return false;
	}

	private int breakTicks(BlockState st, BlockPos p) {
		ItemStack tool = w.getMainHandStack();
		float h = Math.max(0.1f, st.getHardness(sw(), p));
		float speed = Math.max(1f, tool.getMiningSpeedMultiplier(st));
		int t = (int) Math.ceil(h * (tool.isSuitableFor(st) || !st.isToolRequired() ? 30 : 100) / speed);
		return Math.max(4, Math.min(300, t));
	}

	private void breakAt(BlockPos p) {
		ServerWorld s = sw();
		BlockState st = s.getBlockState(p);
		ItemStack tool = w.getMainHandStack();
		if (!st.isToolRequired() || tool.isSuitableFor(st))
			for (ItemStack d : Block.getDroppedStacks(st, s, p, s.getBlockEntity(p), w, tool)) w.give(d);
		s.breakBlock(p, false, w);
		if (!tool.isEmpty() && tool.isDamageable()) tool.damage(1, w, EquipmentSlot.MAINHAND);
	}

	private boolean goPickup() {
		List<ItemEntity> l = w.getWorld().getEntitiesByClass(ItemEntity.class, w.getBoundingBox().expand(12), i -> i.isAlive());
		if (l.isEmpty()) return false;
		ItemEntity it = l.get(0);
		if (w.getNavigation().isIdle() || w.age % 10 == 0) w.getNavigation().startMovingTo(it, 1.1);
		return true;
	}

	private static boolean isOre(BlockState s) {
		return s.isIn(BlockTags.COAL_ORES) || s.isIn(BlockTags.IRON_ORES) || s.isIn(BlockTags.COPPER_ORES) || s.isIn(BlockTags.GOLD_ORES)
			|| s.isIn(BlockTags.REDSTONE_ORES) || s.isIn(BlockTags.LAPIS_ORES) || s.isIn(BlockTags.DIAMOND_ORES) || s.isIn(BlockTags.EMERALD_ORES);
	}

	// ---------------- шахта ----------------
	private void mine() {
		if (target == null) {
			if (blacklist.size() > 200) blacklist.clear();
			target = findMine();
			if (target == null) target = stairTarget();
			progress = 0; stuck = 0;
			if (target == null) { cooldown = 40; return; }
		}
		BlockState st = sw().getBlockState(target);
		if (st.isAir() || !st.getFluidState().isEmpty()) { target = null; return; }
		if (++stuck > 400) { blacklist.add(target); target = null; return; }
		if (w.squaredDistanceTo(Vec3d.ofCenter(target)) > 20) {
			if (w.age % 10 == 0 || w.getNavigation().isIdle()) if (!moveNear(target)) { blacklist.add(target); target = null; }
			return;
		}
		w.getNavigation().stop();
		w.getLookControl().lookAt(Vec3d.ofCenter(target));
		if (progress % 6 == 0) w.swingHand(Hand.MAIN_HAND);
		if (++progress >= breakTicks(st, target)) { breakAt(target); target = null; progress = 0; }
	}

	private BlockPos findMine() {
		ServerWorld s = sw();
		BlockPos c = w.getBlockPos();
		BlockPos best = null;
		double bc = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.iterate(c.add(-8, -5, -8), c.add(8, 5, 8))) {
			BlockState st = s.getBlockState(p);
			if (st.isAir() || !st.isIn(BlockTags.PICKAXE_MINEABLE) || st.hasBlockEntity()) continue;
			float h = st.getHardness(s, p);
			if (h < 0 || h > 25) continue;
			BlockPos ip = p.toImmutable();
			if (blacklist.contains(ip)) continue;
			boolean exposed = false, unsafe = false;
			for (Direction d : Direction.values()) {
				BlockPos q = ip.offset(d);
				if (!s.getFluidState(q).isEmpty()) { unsafe = true; break; }
				if (passable(q)) exposed = true;
			}
			if (unsafe || !exposed) continue;
			double dist = ip.getSquaredDistance(w.getPos());
			double cost = isOre(st) ? dist : dist + 400;
			if (cost < bc) { bc = cost; best = ip; }
		}
		return best;
	}

	/** Если вокруг нечего копать — роет лестницу вниз (2 блока в высоту). */
	private BlockPos stairTarget() {
		ServerWorld s = sw();
		for (int i = stair; i < stair + 3 && i <= 45; i++) {
			BlockPos base = stairOrigin.offset(dir, i).down(i);
			for (BlockPos q : new BlockPos[]{base.up(), base}) {
				if (passable(q)) continue;
				BlockState st = s.getBlockState(q);
				float h = st.getHardness(s, q);
				if (fluidAround(q) || h < 0 || h > 25 || st.hasBlockEntity()) { stair = 999; return null; }
				return q;
			}
			if (i == stair) stair++;
		}
		return null;
	}

	// ---------------- лес ----------------
	private void chop() {
		if (target == null) {
			if (!findTree()) { cooldown = goPickup() ? 10 : 30; return; }
			progress = 0; stuck = 0;
		}
		BlockState st = sw().getBlockState(target);
		if (!st.isIn(BlockTags.LOGS)) { target = null; tree.clear(); return; }
		if (++stuck > 400) { blacklist.add(target); target = null; tree.clear(); return; }
		if (w.squaredDistanceTo(Vec3d.ofCenter(target)) > 20) {
			if (w.age % 10 == 0 || w.getNavigation().isIdle()) if (!moveNear(target)) { blacklist.add(target); target = null; tree.clear(); }
			return;
		}
		w.getNavigation().stop();
		w.getLookControl().lookAt(Vec3d.ofCenter(target));
		if (progress % 6 == 0) w.swingHand(Hand.MAIN_HAND);
		if (++progress >= breakTicks(st, target) * (1 + tree.size() / 6)) {
			BlockPos base = target;
			for (BlockPos l : tree) if (sw().getBlockState(l).isIn(BlockTags.LOGS)) breakAt(l);
			replant(base);
			target = null; tree.clear(); progress = 0;
		}
	}

	private boolean findTree() {
		ServerWorld s = sw();
		BlockPos c = w.getBlockPos();
		List<BlockPos> bases = new ArrayList<>();
		for (BlockPos p : BlockPos.iterate(c.add(-14, -4, -14), c.add(14, 8, 14))) {
			if (!s.getBlockState(p).isIn(BlockTags.LOGS) || s.getBlockState(p.down()).isIn(BlockTags.LOGS)) continue;
			BlockPos ip = p.toImmutable();
			if (!blacklist.contains(ip)) bases.add(ip);
		}
		bases.sort(Comparator.comparingDouble(b -> b.getSquaredDistance(w.getPos())));
		int tries = 0;
		for (BlockPos b : bases) {
			if (tries++ >= 6) break;
			List<BlockPos> t = bfsLogs(b);
			if (isNatural(t)) { target = b; tree.clear(); tree.addAll(t); return true; }
			blacklist.add(b); // постройка из брёвен — не трогаем
		}
		return false;
	}

	private List<BlockPos> bfsLogs(BlockPos base) {
		ServerWorld s = sw();
		List<BlockPos> out = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> q = new ArrayDeque<>();
		q.add(base); seen.add(base);
		while (!q.isEmpty() && out.size() < 80) {
			BlockPos p = q.poll();
			out.add(p);
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				BlockPos n = p.add(dx, dy, dz);
				if (seen.contains(n) || Math.abs(n.getX() - base.getX()) > 8 || Math.abs(n.getZ() - base.getZ()) > 8
					|| n.getY() < base.getY() || n.getY() - base.getY() > 40) continue;
				if (s.getBlockState(n).isIn(BlockTags.LOGS)) { seen.add(n); q.add(n); }
			}
		}
		return out;
	}

	private boolean isNatural(List<BlockPos> logs) {
		ServerWorld s = sw();
		for (BlockPos l : logs) for (Direction d : Direction.values()) {
			BlockState st = s.getBlockState(l.offset(d));
			if (st.getBlock() instanceof LeavesBlock && st.contains(LeavesBlock.PERSISTENT) && !st.get(LeavesBlock.PERSISTENT)) return true;
		}
		return false;
	}

	private void replant(BlockPos base) {
		ServerWorld s = sw();
		if (!s.getBlockState(base).isAir() || !s.getBlockState(base.down()).isIn(BlockTags.DIRT)) return;
		SimpleInventory in = w.inv().storage;
		for (int i = 0; i < in.size(); i++) {
			ItemStack st = in.getStack(i);
			if (st.isIn(ItemTags.SAPLINGS) && st.getItem() instanceof BlockItem bi) {
				BlockState ns = bi.getBlock().getDefaultState();
				if (ns.canPlaceAt(s, base)) { s.setBlockState(base, ns); st.decrement(1); return; }
			}
		}
	}

	// ---------------- животные ----------------
	private ItemStack foodFor(AnimalEntity a) {
		SimpleInventory in = w.inv().storage;
		for (int i = 0; i < in.size(); i++) if (a.isBreedingItem(in.getStack(i))) return in.getStack(i);
		return ItemStack.EMPTY;
	}

	private AnimalEntity findBreedable() {
		List<AnimalEntity> all = w.getWorld().getEntitiesByClass(AnimalEntity.class, w.getBoundingBox().expand(16), a -> a.isAlive());
		Map<EntityType<?>, List<AnimalEntity>> byType = new HashMap<>();
		Map<EntityType<?>, Integer> pop = new HashMap<>();
		for (AnimalEntity a : all) {
			pop.merge(a.getType(), 1, Integer::sum);
			if (a instanceof TameableEntity t && t.isTamed()) continue;
			if (a.getBreedingAge() != 0 || a.isInLove()) continue;
			byType.computeIfAbsent(a.getType(), k -> new ArrayList<>()).add(a);
		}
		boolean foodMissing = false;
		for (var e : byType.entrySet()) {
			if (e.getValue().size() < 2 || pop.get(e.getKey()) > 14) continue;
			AnimalEntity a = e.getValue().get(0);
			if (foodFor(a).isEmpty()) { foodMissing = true; continue; }
			return a;
		}
		if (foodMissing && !noFoodHint && w.getWorld().getPlayerByUuid(w.getOwnerUuid()) instanceof PlayerEntity o) {
			noFoodHint = true;
			o.sendMessage(Text.translatable("msg.lastdiamond.need_food"), true);
		}
		return null;
	}

	private void breed(PlayerEntity o) {
		if (victim != null && (!victim.isAlive() || victim.isInLove())) victim = null;
		if (victim == null) {
			victim = findBreedable(); stuck = 0;
			if (victim == null) { cooldown = 60; return; }
		}
		if (w.squaredDistanceTo(victim) > 6.25) {
			if (w.age % 10 == 0 || w.getNavigation().isIdle()) w.getNavigation().startMovingTo(victim, 1.1);
			if (++stuck > 300) { victim = null; stuck = 0; }
			return;
		}
		ItemStack food = foodFor(victim);
		if (food.isEmpty()) { victim = null; cooldown = 40; return; }
		food.decrement(1);
		victim.lovePlayer(o);
		w.swingHand(Hand.MAIN_HAND);
		victim = null; cooldown = 20;
	}

	// ---------------- ферма ----------------
	private ItemStack seed() {
		SimpleInventory in = w.inv().storage;
		for (int i = 0; i < in.size(); i++) {
			ItemStack s = in.getStack(i);
			if (s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock) return s;
		}
		return ItemStack.EMPTY;
	}

	private static boolean harvestable(BlockState st) {
		return (st.getBlock() instanceof CropBlock c && c.isMature(st)) || st.isOf(Blocks.MELON) || st.isOf(Blocks.PUMPKIN);
	}

	private void farm() {
		ServerWorld s = sw();
		BlockPos home = w.getHome();
		if (target == null) {
			target = findFarm(home); progress = 0; stuck = 0;
			if (target == null) {
				if (w.squaredDistanceTo(Vec3d.ofCenter(home)) > 25) w.getNavigation().startMovingTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
				cooldown = 20; return;
			}
		}
		BlockState st = s.getBlockState(target);
		boolean harvest = harvestable(st);
		boolean plant = st.isAir() && s.getBlockState(target.down()).isOf(Blocks.FARMLAND) && !seed().isEmpty();
		if (!harvest && !plant) { target = null; return; }
		if (++stuck > 300) { blacklist.add(target); target = null; return; }
		if (w.squaredDistanceTo(Vec3d.ofCenter(target)) > 9) {
			if (w.age % 10 == 0 || w.getNavigation().isIdle()) w.getNavigation().startMovingTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
			return;
		}
		w.getLookControl().lookAt(Vec3d.ofCenter(target));
		if (progress++ == 0) w.swingHand(Hand.MAIN_HAND);
		if (progress < 8) return;
		if (harvest) {
			if (st.getBlock() instanceof CropBlock c) {
				for (ItemStack d : Block.getDroppedStacks(st, s, target, null, w, w.getMainHandStack())) w.give(d);
				s.setBlockState(target, c.withAge(0));
			} else breakAt(target);
		} else {
			ItemStack sd = seed();
			if (!sd.isEmpty() && sd.getItem() instanceof BlockItem bi) { s.setBlockState(target, bi.getBlock().getDefaultState()); sd.decrement(1); }
		}
		target = null; progress = 0;
	}

	private BlockPos findFarm(BlockPos home) {
		ServerWorld s = sw();
		boolean hasSeed = !seed().isEmpty();
		BlockPos best = null;
		double bc = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.iterate(home.add(-12, -2, -12), home.add(12, 2, 12))) {
			BlockState st = s.getBlockState(p);
			double cost;
			if (harvestable(st)) cost = p.getSquaredDistance(w.getPos());
			else if (hasSeed && st.isAir() && s.getBlockState(p.down()).isOf(Blocks.FARMLAND)) cost = p.getSquaredDistance(w.getPos()) + 50;
			else continue;
			BlockPos ip = p.toImmutable();
			if (blacklist.contains(ip)) continue;
			if (cost < bc) { bc = cost; best = ip; }
		}
		return best;
	}
}
