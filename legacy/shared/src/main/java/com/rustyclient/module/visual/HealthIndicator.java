package com.rustyclient.module.visual;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.NumberSetting;

public final class HealthIndicator extends Module {
	public final BoolSetting players = bool("Show on players", GENERAL, true);
	public final BoolSetting mobs = bool("Show on other mobs", GENERAL, false);
	public final BoolSetting self = bool("Show on yourself", GENERAL, false);
	public final BoolSetting stacking = bool("Heart stacking", GENERAL, true);
	public final BoolSetting absorption = bool("Show absorption", GENERAL, true);
	public final BoolSetting empty = bool("Show empty hearts", GENERAL, true);
	public final BoolSetting effects = bool("Status effect colors", GENERAL, true);
	public final BoolSetting hideFull = bool("Hide at full health", GENERAL, false);
	public final ChoiceSetting position = choice("Position", APPEARANCE, "Below name", "Below name", "Above name");
	public final ChoiceSetting style = choice("Heart style", APPEARANCE, "Follow world", "Follow world", "Normal", "Hardcore");
	public final NumberSetting offset = number("Heart offset", APPEARANCE, 0, -30, 60, 1, NumberSetting.integer(" px"));
	public final NumberSetting scale = number("Heart scale", APPEARANCE, 1, 0.5, 2, 0.05, NumberSetting.times());
	public final NumberSetting perRow = number("Hearts per row", APPEARANCE, 10, 5, 20, 1, NumberSetting.integer(""));
	public final NumberSetting distance = number("Max distance", APPEARANCE, 48, 4, 128, 1, NumberSetting.integer(" blocks"));

	public HealthIndicator() {
		super("Health Indicator", "heart", Category.VISUAL, false);
		perRow.visibleWhen(stacking::on);
	}

	public static HealthIndicator active() {
		HealthIndicator h = Modules.get(HealthIndicator.class);
		return h != null && h.enabled() ? h : null;
	}
}
