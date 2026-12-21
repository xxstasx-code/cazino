package com.lastdiamond.client;

import com.lastdiamond.entity.ThrownCardEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Карта летит плоско и вращается как сюрикен. */
public class ThrownCardRenderer extends EntityRenderer<ThrownCardEntity> {
	private final ItemRenderer itemRenderer;

	public ThrownCardRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
		this.itemRenderer = ctx.getItemRenderer();
	}

	@Override
	public void render(ThrownCardEntity e, float yaw, float td, MatrixStack m, VertexConsumerProvider vc, int light) {
		m.push();
		m.translate(0, 0.15, 0);
		m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((e.age + td) * 55f)); // вращение вокруг вертикали
		m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));                  // карта лежит плоско
		m.scale(1.5f, 1.5f, 1.5f);
		itemRenderer.renderItem(e.getStack(), ModelTransformationMode.GROUND, light, OverlayTexture.DEFAULT_UV, m, vc, e.getWorld(), e.getId());
		m.pop();
		super.render(e, yaw, td, m, vc, light);
	}

	@Override public Identifier getTexture(ThrownCardEntity e) { return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE; }
}
