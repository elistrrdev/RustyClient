package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Theme;
import com.rustyclient.legacy.LegacyAccessors;
import com.rustyclient.module.utility.Utilities;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiChat.class)
public abstract class GuiChatMixin extends GuiScreen {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void rustyclient$rightClickCopy(int mouseX, int mouseY, int button, CallbackInfo ci) {
		Utilities.Chat chat = Utilities.Chat.active();
		if (button != 1 || chat == null || !chat.copy.on() || mc == null || mc.ingameGUI == null) {
			return;
		}
		GuiNewChat guiChat = mc.ingameGUI.getChatGUI();
		if (!((Object) guiChat instanceof LegacyAccessors.GuiNewChatAccess)) {
			return;
		}
		LegacyAccessors.GuiNewChatAccess acc = (LegacyAccessors.GuiNewChatAccess) (Object) guiChat;
		float scale = guiChat.func_146244_h();
		ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
		int lineH = mc.fontRenderer.FONT_HEIGHT;
		double x = mouseX / scale - 2.0;
		double y = (sr.getScaledHeight() - 28 - mouseY) / (scale * lineH);
		if (x < 0 || x > guiChat.func_146228_f() / scale + 8 || y < 0) {
			return;
		}
		int idx = (int) Math.floor(y) + acc.rusty$scrollPos();
		List<?> lines = acc.rusty$drawnChatLines();
		if (idx < 0 || idx >= lines.size()) {
			return;
		}
		ChatLine cl = (ChatLine) lines.get(idx);
		String raw = EnumChatFormatting.getTextWithoutFormattingCodes(cl.func_151461_a().getUnformattedText()).replaceAll("^\\[[0-9:apm ]+\\] ", "");
		setClipboardString(raw);
		ChatComponentText notice = new ChatComponentText("Copied message to clipboard");
		notice.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA));
		guiChat.printChatMessage(notice);
		ci.cancel();
	}
}
