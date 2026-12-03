package com.rustyclient.legacy.mixin;

import com.rustyclient.RustyClient;
import com.rustyclient.legacy.LegacyGameImpl;
import com.rustyclient.legacy.LegacyPostEffects;
import com.rustyclient.legacy.RustyMinecraftAccess;
import com.rustyclient.module.Performance;
import com.rustyclient.platform.Compat;
import net.minecraft.client.Minecraft;
import org.lwjgl.LWJGLException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin implements RustyMinecraftAccess {
	@Shadow
	private static int debugFPS;
	@Shadow
	private boolean fullscreen;

	@Override
	public int rusty$fps() {
		return debugFPS;
	}

	@Inject(method = "runTick", at = @At("TAIL"))
	private void rustyclient$onTick(CallbackInfo ci) {
		LegacyGameImpl.trackSprintSneak();
		RustyClient.tick();
	}

	@Inject(method = "shutdownMinecraftApplet", at = @At("HEAD"))
	private void rustyclient$onShutdown(CallbackInfo ci) {
		LegacyPostEffects.deleteMenuBlur();
		LegacyPostEffects.deleteMotionBlur();
		RustyClient.shutdown();
	}

	@Inject(method = "getLimitFramerate", at = @At("RETURN"), cancellable = true)
	private void rustyclient$limitFps(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(Performance.framerate(cir.getReturnValue()));
	}

	@Inject(method = "toggleFullscreen", at = @At("HEAD"))
	private void rustyclient$prepareFullscreenToggle(CallbackInfo ci) {
		Compat.prepareFullscreenToggle(!this.fullscreen, Performance.borderlessFullscreen());
	}

	@Redirect(method = "toggleFullscreen", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;setFullscreen(Z)V", remap = false))
	private void rustyclient$borderless(boolean fullscreen) throws LWJGLException {
		Compat.applyBorderlessFullscreen(fullscreen, Performance.borderlessFullscreen());
	}
}
