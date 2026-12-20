package com.lastdiamond.item;

import com.lastdiamond.Enchants;
import com.lastdiamond.entity.PrisonerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.List;

/** Кий («Карамболь» — урон по соседям) и бита вышибалы («Вышибала» — отбрасывание и замедление). */
public class CasinoMeleeItem extends SwordItem {
	private final String key;

	public CasinoMeleeItem(ToolMaterial m, Settings s, String key) { super(m, s); this.key = key; }

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		World w = attacker.getWorld();
		if (!w.isClient) {
			int carom = Enchants.level(w, Enchants.CAROM, stack);
			int bounce = Enchants.level(w, Enchants.BOUNCER, stack);
			if (carom > 0) {
				DamageSource ds = attacker instanceof PlayerEntity p ? w.getDamageSources().playerAttack(p) : w.getDamageSources().mobAttack(attacker);
				for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, target.getBoundingBox().expand(3),
					x -> x != target && x != attacker && x.isAlive() && !(x instanceof PrisonerEntity pr && pr.isOwnedBy(attacker)))) {
					e.damage(ds, 2f * carom);
					e.takeKnockback(0.4, target.getX() - e.getX(), target.getZ() - e.getZ());
				}
			}
			if (bounce > 0) {
				target.takeKnockback(0.8 * bounce, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40 * bounce, 1));
			}
		}
		return super.postHit(stack, target, attacker);
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("item.lastdiamond." + key + ".desc"));
	}
}
