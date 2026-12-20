package com.lastdiamond;

import com.lastdiamond.net.ScreamerS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class Payout {
	/** Выдаёт выигрыш. С шансом 12% берёт налог 50% с прибыли. Возвращает выданную сумму. */
	public static int give(ServerPlayerEntity p, Stake s, int gross) {
		if (gross > s.base() && p.getRandom().nextInt(100) < 12) {
			int tax = (gross - s.base()) / 2;
			gross -= tax;
			p.sendMessage(Text.translatable("msg.lastdiamond.tax", tax), false);
		}
		if (gross > 0) SlotLogic.giveChips(p, gross);
		return gross;
	}

	/** Проигрыш в автомате: 20% шанс скримера и эффекта «Раш» на 15 секунд. */
	public static void lose(ServerPlayerEntity p) {
		if (p.getRandom().nextInt(100) < 20) {
			ServerPlayNetworking.send(p, new ScreamerS2C());
			p.addStatusEffect(new StatusEffectInstance(ModEffects.RUSH, 300));
			p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_GHAST_SCREAM, SoundCategory.PLAYERS, 1f, 0.7f);
		}
	}
}
