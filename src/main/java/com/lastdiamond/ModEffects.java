package com.lastdiamond;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** Раш: мин. ставка +22. Удача: +50% к шансу джекпота. Последний шанс: одна бесплатная игра на макс. ставке. */
public class ModEffects {
	public static final RegistryEntry<StatusEffect> RUSH = reg("rush", new CasinoEffect(StatusEffectCategory.HARMFUL, 0xD01030));
	public static final RegistryEntry<StatusEffect> FORTUNE = reg("fortune", new CasinoEffect(StatusEffectCategory.BENEFICIAL, 0x32D050));
	public static final RegistryEntry<StatusEffect> LAST_CHANCE = reg("last_chance", new CasinoEffect(StatusEffectCategory.NEUTRAL, 0xB0B0B0));

	public static final RegistryEntry<StatusEffect> HOLY = reg("holy", new CasinoEffect(StatusEffectCategory.BENEFICIAL, 0xF0E070));

	private static RegistryEntry<StatusEffect> reg(String n, StatusEffect e) {
		return Registry.registerReference(Registries.STATUS_EFFECT, LastDiamond.id(n), e);
	}

	private static class CasinoEffect extends StatusEffect {
		CasinoEffect(StatusEffectCategory c, int color) { super(c, color); }
	}

	public static void init() {}
}
