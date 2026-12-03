package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.module.visual.ItemPhysics;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderEntityItem.class)
public abstract class RenderEntityItemMixin {
	@Unique
	private EntityItem rusty$item;

	@Unique
	private float rusty$partial;

	@Unique
	private IBakedModel rusty$model;

	@Inject(method = "func_177077_a", at = @At("HEAD"))
	private void rustyclient$capture(EntityItem item, double x, double y, double z, float partialTicks, IBakedModel model, CallbackInfoReturnable<Integer> cir) {
		rusty$item = item;
		rusty$partial = partialTicks;
		rusty$model = model;
	}

	@Redirect(method = "func_177077_a", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderEntityItem;shouldBob()Z", remap = false))
	private boolean rustyclient$noBob(RenderEntityItem instance) {
		return ItemPhysics.active() == null && instance.shouldBob();
	}

	@Redirect(method = "func_177077_a", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 0))
	private void rustyclient$noSpin(float angle, float x, float y, float z) {
		if (ItemPhysics.active() != null) {
			return;
		}
		GlStateManager.rotate(angle, x, y, z);
	}

	@Inject(method = "func_177077_a", at = @At("RETURN"))
	private void rustyclient$physicsTransform(EntityItem item, double x, double y, double z, float partialTicks, IBakedModel model, CallbackInfoReturnable<Integer> cir) {
		ItemPhysics phys = Modules.get(ItemPhysics.class);
		if (phys == null || !phys.enabled() || item == null || model == null) {
			return;
		}
		boolean block = model.isGui3d();
		boolean flat = !block || phys.flatBlocks.on();
		float k = phys.itemSize.f();
		float scaleY = model.getItemCameraTransforms().getTransform(ItemCameraTransforms.TransformType.GROUND).scale.y;
		float yaw = phys.randomRotation.on() ? Math.abs(item.getEntityId() * 31 + Float.floatToIntBits(item.hoverStart)) % 360 : 0f;
		float speed = (float) Math.sqrt(item.motionX * item.motionX + item.motionY * item.motionY + item.motionZ * item.motionZ);
		float age = item.getAge() + partialTicks;
		float tumble = phys.airRotation.on() ? phys.tumble(item.getEntityId(), age, item.onGround, item.isInWater(), speed, flat ? 180f : 90f) : 0f;

		if (!flat) {
			GlStateManager.translate(0f, -0.25f * scaleY + 0.25f * scaleY * k, 0f);
			GlStateManager.rotate(yaw, 0f, 1f, 0f);
			if (Math.abs(tumble) >= 0.01f) {
				GlStateManager.rotate(tumble, 1f, 0f, 0f);
			}
		} else {
			GlStateManager.translate(0f, -0.25f * scaleY + 0.025f * k, 0f);
			GlStateManager.rotate(-yaw, 0f, 1f, 0f);
			GlStateManager.rotate(90f + tumble, 1f, 0f, 0f);
		}
		if (Math.abs(k - 1f) > 0.001f) {
			GlStateManager.scale(k, k, k);
		}
	}
}
