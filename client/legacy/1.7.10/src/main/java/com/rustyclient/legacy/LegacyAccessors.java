package com.rustyclient.legacy;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.Constants;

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
		java.util.List<?> rusty$chatLines();

		java.util.List<?> rusty$drawnChatLines();

		int rusty$scrollPos();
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

	public static boolean isCreative(WorldSettings.GameType type) {
		return type == WorldSettings.GameType.CREATIVE;
	}
}
