package com.rustyclient.legacy;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.util.Constants;

import java.util.List;

public final class LegacyAccessors {
	private LegacyAccessors() {
	}

	public interface FoodStatsAccess {
		float rusty$exhaustion();
	}

	public interface ShaderBlurAccess {
		void rusty$setRadius(float radius);
	}

	public interface GuiNewChatAccess {
		List<?> rusty$chatLines();

		List<?> rusty$drawnChatLines();

		int rusty$scrollPos();
	}

	public interface TabHeaderAccess {
		IChatComponent rusty$header();

		IChatComponent rusty$footer();
	}

	public static float playerExhaustion(EntityPlayer player) {
		if (player == null) {
			return 0f;
		}
		Object stats = player.getFoodStats();
		if (stats instanceof FoodStatsAccess) {
			return ((FoodStatsAccess) stats).rusty$exhaustion();
		}
		return 0f;
	}

	public static int nbtCompoundType() {
		return Constants.NBT.TAG_COMPOUND;
	}
}
