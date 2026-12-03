package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyAccessors;
import com.rustyclient.module.utility.NameProtect;
import com.rustyclient.module.utility.Utilities;
import com.rustyclient.render.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.List;

@Mixin(GuiNewChat.class)
public abstract class GuiNewChatMixin implements LegacyAccessors.GuiNewChatAccess {
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	@Final
	private List<?> chatLines;
	@Shadow
	@Final
	private List<?> field_146253_i;
	@Shadow
	private int field_146250_j;

	@Unique
	private String rusty$lastPlain;
	@Unique
	private int rusty$repeat = 1;
	@Unique
	private Object rusty$lastAdded;

	@Override
	public List<?> rusty$chatLines() {
		return chatLines;
	}

	@Override
	public List<?> rusty$drawnChatLines() {
		return field_146253_i;
	}

	@Override
	public int rusty$scrollPos() {
		return field_146250_j;
	}

	@ModifyVariable(method = "printChatMessageWithOptionalDeletion", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private IChatComponent rustyclient$decorateMessage(IChatComponent msg) {
		Utilities.Chat chat = Utilities.Chat.active();
		if (chat == null || msg == null) {
			return msg;
		}
		IChatComponent result = msg;
		if (chat.stack.on()) {
			String plain = msg.getUnformattedText();
			if (plain.equals(rusty$lastPlain) && !chatLines.isEmpty() && chatLines.get(0) == rusty$lastAdded) {
				rusty$repeat++;
				ChatLine old = (ChatLine) chatLines.remove(0);
				int oldCounter = old.getUpdatedCounter();
				int oldId = old.getChatLineID();
				Iterator<?> it = field_146253_i.iterator();
				while (it.hasNext()) {
					ChatLine dl = (ChatLine) it.next();
					if (dl.getUpdatedCounter() == oldCounter && dl.getChatLineID() == oldId) {
						it.remove();
					}
				}
				IChatComponent copy = msg.createCopy();
				ChatComponentText suffix = new ChatComponentText(" (x" + rusty$repeat + ")");
				suffix.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GRAY));
				copy.appendSibling(suffix);
				result = copy;
			} else {
				rusty$repeat = 1;
				rusty$lastPlain = plain;
			}
		}
		String prefix = chat.stampPrefix();
		if (prefix != null && !prefix.isEmpty()) {
			ChatComponentText root = new ChatComponentText(prefix);
			root.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GRAY));
			root.appendSibling(result);
			result = root;
		}
		return result;
	}

	@Inject(method = "printChatMessageWithOptionalDeletion", at = @At("TAIL"))
	private void rustyclient$rememberAdded(IChatComponent msg, int id, CallbackInfo ci) {
		rusty$lastAdded = chatLines.isEmpty() ? null : chatLines.get(0);
	}

	@ModifyConstant(method = "func_146237_a", constant = @Constant(intValue = 100), require = 0)
	private int rustyclient$longerHistory(int vanilla) {
		Utilities.Chat chat = Utilities.Chat.active();
		return chat == null ? vanilla : chat.historyLimit(vanilla);
	}

	@Redirect(method = "drawChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;III)I"))
	private int rustyclient$drawLine(FontRenderer fr, String text, int x, int y, int color) {
		String clean = NameProtect.apply(text);
		Utilities.Chat chat = Utilities.Chat.active();
		if (chat != null && !chat.vanillaFont()) {
			int alpha = (color >>> 24) & 255;
			float scale = ((GuiNewChat) (Object) this).func_146244_h();
			ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
			float gs = Math.max(1f, sr.getScaleFactor()) * scale;
			int chatH = sr.getScaledHeight();
			float ux = (2f / scale) + x;
			float uy = ((chatH - 28f) / scale) + y;
			Utilities.Chat.drawCustomLine(clean, ux, uy, gs, alpha);
			return 0;
		}
		if (chat != null && !chat.shadow.on()) {
			return fr.drawString(clean, x, y, color);
		}
		return fr.drawStringWithShadow(clean, x, y, color);
	}
}
