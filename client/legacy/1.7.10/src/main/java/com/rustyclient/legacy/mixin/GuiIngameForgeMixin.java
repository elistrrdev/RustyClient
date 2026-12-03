package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.module.hud.VanillaHuds;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class GuiIngameForgeMixin {
	@Shadow
	public static boolean renderObjective;

	@Inject(method = "renderGameOverlay", at = @At("HEAD"))
	private void rustyclient$toggleScoreboard(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
		renderObjective = !Modules.on(VanillaHuds.ScoreboardHud.class);
	}
}
