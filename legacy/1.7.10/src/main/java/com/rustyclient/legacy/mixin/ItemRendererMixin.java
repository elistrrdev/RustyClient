package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.renderer.ItemRenderer;
import org.lwjgl.opengl.GL11;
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
			GL11.glPushMatrix();
			GL11.glTranslatef(0f, -off, 0f);
		}
	}

	@Inject(method = "renderFireInFirstPerson", at = @At("RETURN"))
	private void rustyclient$lowFireTail(float partialTicks, CallbackInfo ci) {
		if (Visuals.ScreenOverlays.fireOffset() > 0f) {
			GL11.glPopMatrix();
		}
	}

	@Inject(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;getItemInUseCount()I", ordinal = 1))
	private void rustyclient$customHandTransform(float partialTicks, CallbackInfo ci) {
		Visuals.CustomHand hand = Visuals.CustomHand.active();
		if (hand == null) {
			return;
		}
		GL11.glTranslatef(hand.x.f() * 2.5f, hand.y.f() * 2.5f, -hand.z.f() * 2.5f);
		float s = hand.scale.f();
		if (Math.abs(s - 1f) > 0.001f) {
			GL11.glScalef(s, s, s);
		}
	}
}
