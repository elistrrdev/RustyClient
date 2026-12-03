package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.module.hud.InfoHuds;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.inventory.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryEffectRenderer.class)
public abstract class InventoryEffectRendererMixin extends GuiContainer {
	@Shadow
	private boolean field_147045_u;

	protected InventoryEffectRendererMixin(Container container) {
		super(container);
	}

	@Inject(method = "initGui", at = @At("RETURN"))
	private void rustyclient$centerInventory(CallbackInfo ci) {
		InfoHuds.PotionHud hud = Modules.get(InfoHuds.PotionHud.class);
		if (hud != null && hud.hidesVanilla()) {
			this.field_147045_u = false;
			this.guiLeft = (this.width - this.xSize) / 2;
		}
	}

	@Inject(method = "func_147044_g", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hideEffects(CallbackInfo ci) {
		InfoHuds.PotionHud hud = Modules.get(InfoHuds.PotionHud.class);
		if (hud != null && hud.hidesVanilla()) {
			ci.cancel();
		}
	}
}
