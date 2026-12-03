package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyAccessors;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GuiPlayerTabOverlay.class)
public abstract class GuiPlayerTabOverlayMixin implements LegacyAccessors.TabHeaderAccess {
	@Shadow
	private IChatComponent header;
	@Shadow
	private IChatComponent footer;

	@Override
	public IChatComponent rusty$header() {
		return header;
	}

	@Override
	public IChatComponent rusty$footer() {
		return footer;
	}
}
