package com.rustyclient.legacy.mixin;

import com.rustyclient.core.RustyUsers;
import net.minecraft.network.play.client.C15PacketClientSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(C15PacketClientSettings.class)
public abstract class C15PacketClientSettingsMixin {
	@Shadow
	private int modelPartFlags;

	@Inject(method = "<init>(Ljava/lang/String;ILnet/minecraft/entity/player/EntityPlayer$EnumChatVisibility;ZI)V", at = @At("RETURN"))
	private void rustyclient$markUser(String lang, int view, net.minecraft.entity.player.EntityPlayer.EnumChatVisibility vis, boolean colors, int parts, CallbackInfo ci) {
		this.modelPartFlags = RustyUsers.mark(this.modelPartFlags);
	}
}
