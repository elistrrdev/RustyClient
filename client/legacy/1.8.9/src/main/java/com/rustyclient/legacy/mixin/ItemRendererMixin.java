package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
	@Inject(method = "renderFireInFirstPerson", at = @At("HEAD"))
	private void rustyclient$lowFireHead(float partialTicks, CallbackInfo ci) {
		float off = Visuals.ScreenOverlays.fireOffset();
		if (off > 0f) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(0f, -off, 0f);
		}
	}

	@Inject(method = "renderFireInFirstPerson", at = @At("RETURN"))
	private void rustyclient$lowFireTail(float partialTicks, CallbackInfo ci) {
		if (Visuals.ScreenOverlays.fireOffset() > 0f) {
			GlStateManager.popMatrix();
		}
	}

	@Inject(method = "transformFirstPersonItem", at = @At("HEAD"))
	private void rustyclient$customHandTransform(float equipProgress, float swingProgress, CallbackInfo ci) {
		Visuals.CustomHand hand = Visuals.CustomHand.active();
		if (hand == null) {
			return;
		}
		GlStateManager.translate(hand.x.f(), hand.y.f(), -hand.z.f());
		float s = hand.scale.f();
		if (Math.abs(s - 1f) > 0.001f) {
			GlStateManager.scale(s, s, s);
		}
	}
}
