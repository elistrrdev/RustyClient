package com.rustyclient.legacy.mixin;

import com.rustyclient.RustyClient;
import com.rustyclient.legacy.LegacyGameImpl;
import com.rustyclient.legacy.LegacyPostEffects;
import com.rustyclient.legacy.RustyMinecraftAccess;
import com.rustyclient.module.Performance;
import net.minecraft.client.Minecraft;
import org.lwjgl.LWJGLException;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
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

	@Redirect(method = "toggleFullscreen", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;setFullscreen(Z)V", remap = false))
	private void rustyclient$borderless(boolean fullscreen) throws LWJGLException {
		if (fullscreen && Performance.borderlessFullscreen()) {
			DisplayMode dm = Display.getDesktopDisplayMode();
			System.setProperty("org.lwjgl.opengl.Window.undecorated", "true");
			Display.setFullscreen(false);
			Display.setDisplayMode(dm);
			Display.setLocation(0, 0);
			Display.setResizable(false);
		} else {
			System.setProperty("org.lwjgl.opengl.Window.undecorated", "false");
			Display.setResizable(!fullscreen);
			Display.setFullscreen(fullscreen);
		}
	}
}
