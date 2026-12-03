package com.rustyclient.module.utility;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.platform.Compat;

public final class ItemPreviews extends Module {
	private static final String CONTAINERS = "Containers";
	private static final String MAPS = "Maps";

	public final BoolSetting containers = bool("Containers", GENERAL, true);
	public final BoolSetting maps = bool("Map preview", GENERAL, true);
	public final BoolSetting shiftOnly = bool("Only while Shift is held", GENERAL, false);
	public final BoolSetting compact = bool("Compact (stack same items)", CONTAINERS, false);
	public final BoolSetting hideEmpty = bool("Hide empty containers", CONTAINERS, true);
	public final ChoiceSetting slots = choice("Slot style", CONTAINERS, "Boxes", "Boxes", "Plain");
	public final ColorSetting background = colorAlpha("Background color", CONTAINERS, 0xC0100F0E);
	public final ColorSetting slotColor = colorAlpha("Slot color", CONTAINERS, 0x50FFFFFF);
	public final NumberSetting mapSize = number("Map size", MAPS, 96, 48, 160, 8, NumberSetting.integer("px"));
	public final BoolSetting mapFrame = bool("Map frame", MAPS, true);

	public ItemPreviews() {
		super("Item Previews", "scan-eye", Category.UTILITY, false);
		compact.visibleWhen(containers::on);
		hideEmpty.visibleWhen(containers::on);
		slots.visibleWhen(() -> containers.on() && !compact.on());
		mapFrame.visibleWhen(maps::on);
		mapSize.visibleWhen(maps::on);
	}

	public static ItemPreviews active() {
		ItemPreviews m = Modules.get(ItemPreviews.class);
		if (m == null || !m.enabled()) {
			return null;
		}
		if (m.shiftOnly.on() && !Compat.hasShiftDown()) {
			return null;
		}
		return m;
	}
}
