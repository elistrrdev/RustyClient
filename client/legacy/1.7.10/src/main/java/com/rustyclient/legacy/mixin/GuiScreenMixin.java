package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.legacy.LegacyPostEffects;
import com.rustyclient.legacy.LegacyWorldRender;
import com.rustyclient.module.utility.Utilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiScreen.class)
public abstract class GuiScreenMixin extends Gui {
	@Shadow
	public Minecraft mc;
	@Shadow
	public int width;
	@Shadow
	public int height;
	@Shadow
	protected FontRenderer fontRendererObj;

	@Inject(method = "drawWorldBackground", at = @At("HEAD"), cancellable = true)
	private void rustyclient$menuBlur(int tint, CallbackInfo ci) {
		if (mc == null || mc.theWorld == null) {
			return;
		}
		Utilities.MenuBlur blur = Modules.get(Utilities.MenuBlur.class);
		if (blur == null || !blur.blurs(this)) {
			return;
		}
		LegacyPostEffects.drawMenuBlur();
		int alpha = Math.round(blur.dim.f() * 255);
		if (alpha > 0) {
			this.drawRect(0, 0, width, height, alpha << 24);
		}
		ci.cancel();
	}

	@Inject(method = "renderToolTip", at = @At("RETURN"))
	private void rustyclient$drawPreview(ItemStack stack, int x, int y, CallbackInfo ci) {
		if (stack == null || mc == null || mc.thePlayer == null) {
			return;
		}
		FontRenderer font = stack.getItem().getFontRenderer(stack);
		if (font == null) {
			font = this.fontRendererObj;
		}
		if (font == null) {
			return;
		}
		List<?> lines = stack.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips);
		int maxW = 0;
		for (int i = 0; i < lines.size(); i++) {
			String s = String.valueOf(lines.get(i));
			if (i == 0) {
				s = stack.getRarity().rarityColor + s;
			}
			int w = font.getStringWidth(s);
			if (w > maxW) {
				maxW = w;
			}
		}
		int tipX = x + 12;
		int tipY = y - 12;
		int tipH = 8 + (lines.size() > 1 ? 2 + (lines.size() - 1) * 10 : 0);
		if (tipX + maxW > this.width) {
			tipX -= 28 + maxW;
		}
		if (tipY + tipH + 6 > this.height) {
			tipY = this.height - tipH - 6;
		}
		LegacyWorldRender.drawTooltipPreview(stack, tipX - 3, tipY - 3, maxW + 6, tipH + 6, font);
	}
}
