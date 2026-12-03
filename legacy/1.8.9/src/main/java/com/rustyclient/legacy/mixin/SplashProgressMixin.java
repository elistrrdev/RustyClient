package com.rustyclient.legacy.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.fml.client.SplashProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@Mixin(value = SplashProgress.class, remap = false)
public abstract class SplashProgressMixin {
	@Shadow
	private static int backgroundColor;
	@Shadow
	private static int fontColor;
	@Shadow
	private static int barBorderColor;
	@Shadow
	private static int barColor;
	@Shadow
	private static int barBackgroundColor;

	@Inject(method = "start", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;start()V"))
	private static void rustyclient$darkSplash(CallbackInfo ci) {
		try {
			File home = Launch.minecraftHome;
			if (home == null) {
				return;
			}
			File cfg = new File(new File(home, "config"), "rustyclient.json");
			if (!cfg.isFile()) {
				return;
			}
			String text = new String(Files.readAllBytes(cfg.toPath()), StandardCharsets.UTF_8);
			JsonElement rootEl = new JsonParser().parse(text);
			if (!rootEl.isJsonObject()) {
				return;
			}
			JsonObject modules = rootEl.getAsJsonObject().getAsJsonObject("modules");
			if (modules == null) {
				return;
			}
			JsonObject mod = modules.getAsJsonObject("dark_loading_screen");
			if (mod == null) {
				mod = modules.getAsJsonObject("black_loading_screen");
			}
			if (mod == null || !mod.has("enabled") || !mod.get("enabled").getAsBoolean()) {
				return;
			}
			int col = 0x000000;
			if (mod.has("settings") && mod.get("settings").isJsonObject()) {
				JsonObject s = mod.getAsJsonObject("settings");
				if (s.has("Background color")) {
					col = s.get("Background color").getAsInt() & 0xFFFFFF;
				}
			}
			backgroundColor = col;
			barBackgroundColor = col;
			fontColor = 0xF2EEEA;
			barBorderColor = 0x3A3632;
			barColor = 0x1AB0DD;
		} catch (Throwable ignored) {
		}
	}
}
