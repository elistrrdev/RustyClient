package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyWorldRender;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderManager.class)
public abstract class RenderManagerMixin {
	@Inject(method = "renderEntityStatic", at = @At("HEAD"), cancellable = true)
	private void rustyclient$cullEntity(Entity entity, float partialTicks, boolean p_147936_3_, CallbackInfoReturnable<Boolean> cir) {
		if (LegacyWorldRender.hideEntity(entity)) {
			cir.setReturnValue(false);
		}
	}
}
