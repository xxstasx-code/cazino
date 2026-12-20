package com.lastdiamond.entity;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Хозяин побеждён: казино превращается в общественный зал. */
public class Liberation {
	public static void liberate(ServerWorld w, BlockPos c) {
		com.lastdiamond.CasinoData.reset(w.getServer());
		Box box = new Box(c).expand(80);
		for (PrisonerEntity p : w.getEntitiesByClass(PrisonerEntity.class, box, e -> true)) p.joinChessClub();
		for (CroupierEntity cr : w.getEntitiesByClass(CroupierEntity.class, box, e -> true)) cr.reform();
	}
}
