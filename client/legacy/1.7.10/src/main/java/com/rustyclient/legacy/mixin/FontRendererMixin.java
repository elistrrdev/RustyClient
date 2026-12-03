package com.rustyclient.legacy.mixin;

import com.rustyclient.module.utility.NameProtect;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FontRenderer.class)
public abstract class FontRendererMixin {
	@ModifyVariable(method = "renderString", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private String rustyclient$protectRender(String text) {
		return NameProtect.apply(text);
	}

	@ModifyVariable(method = "getStringWidth", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private String rustyclient$protectWidth(String text) {
		return NameProtect.apply(text);
	}
}
