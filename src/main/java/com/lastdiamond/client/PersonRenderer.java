package com.lastdiamond.client;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

public class PersonRenderer<T extends MobEntity> extends BipedEntityRenderer<T, BipedEntityModel<T>> {
	private final Identifier tex;
	private final float scale;

	public PersonRenderer(EntityRendererFactory.Context ctx, Identifier tex, float scale) {
		super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.5f * scale);
		addFeature(new net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
		this.tex = tex;
		this.scale = scale;
	}

	@Override public Identifier getTexture(T e) { return tex; }

	@Override protected void scale(T e, MatrixStack m, float d) { m.scale(scale, scale, scale); }
}
