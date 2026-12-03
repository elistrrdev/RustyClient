package com.rustyclient.legacy.mixin;

import com.rustyclient.module.utility.Utilities;
import net.minecraft.util.MovementInputFromOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MovementInputFromOptions.class)
public abstract class MovementInputFromOptionsMixin extends net.minecraft.util.MovementInput {
	@Inject(method = "updatePlayerMoveState", at = @At("TAIL"))
	private void rustyclient$toggleSneak(CallbackInfo ci) {
		Utilities.ToggleSprint ts = Utilities.ToggleSprint.active();
		if (ts != null && ts.sneaking()) {
			this.sneak = true;
			this.moveStrafe = (float) (this.moveStrafe * 0.3D);
			this.moveForward = (float) (this.moveForward * 0.3D);
		}
	}
}
