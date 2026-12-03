package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyWorldRender;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityRendererDispatcher.class)
public abstract class TileEntityRendererDispatcherMixin {
	@Inject(method = "renderTileEntity", at = @At("HEAD"), cancellable = true)
	private void rustyclient$cullBlockEntity(TileEntity te, float partialTicks, int destroyStage, CallbackInfo ci) {
		if (LegacyWorldRender.hideBlockEntity(te)) {
			ci.cancel();
		}
	}
}
