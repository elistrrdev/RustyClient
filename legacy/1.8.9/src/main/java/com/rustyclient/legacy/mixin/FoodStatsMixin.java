package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyAccessors;
import net.minecraft.util.FoodStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FoodStats.class)
public abstract class FoodStatsMixin implements LegacyAccessors.FoodStatsAccess {
	@Shadow
	private float foodExhaustionLevel;

	@Override
	public float rusty$exhaustion() {
		return foodExhaustionLevel;
	}
}
