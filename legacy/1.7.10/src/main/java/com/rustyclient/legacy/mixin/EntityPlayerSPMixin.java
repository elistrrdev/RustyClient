package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.module.utility.Utilities;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityPlayerSP.class)
public abstract class EntityPlayerSPMixin {
	@Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;getIsKeyPressed()Z"))
	private boolean rustyclient$toggleSprint(KeyBinding kb) {
		Utilities.ToggleSprint ts = Utilities.ToggleSprint.active();
		if (ts == null) {
			return kb.getIsKeyPressed();
		}
		if (ts.shouldSprint()) {
			return true;
		}
		return ts.allowsVanilla() && kb.getIsKeyPressed();
	}
}
