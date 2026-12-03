package com.rustyclient.module;

import com.rustyclient.core.Modules;
import com.rustyclient.module.combat.CombatHuds;
import com.rustyclient.module.hud.InfoHuds;
import com.rustyclient.module.hud.InventoryView;
import com.rustyclient.module.hud.Keystrokes;
import com.rustyclient.module.hud.Saturation;
import com.rustyclient.module.hud.SimpleHuds;
import com.rustyclient.module.hud.Tablist;
import com.rustyclient.module.hud.VanillaHuds;
import com.rustyclient.module.utility.ItemPreviews;
import com.rustyclient.module.utility.NameProtect;
import com.rustyclient.module.utility.Utilities;
import com.rustyclient.module.utility.Waypoints;
import com.rustyclient.module.visual.HealthIndicator;
import com.rustyclient.module.visual.ItemPhysics;
import com.rustyclient.module.visual.Visuals;

public final class ModuleList {
	private ModuleList() {
	}

	public static void registerAll() {
		Modules.register(new ClientSettings());
		Modules.register(new Performance());
		Modules.register(new Keystrokes());
		Modules.register(new SimpleHuds.Cps());
		Modules.register(new SimpleHuds.Fps());
		Modules.register(new InfoHuds.Coordinates());
		Modules.register(new InfoHuds.ArmorStatus());
		Modules.register(new InfoHuds.PotionHud());
		Modules.register(new Visuals.Crosshair());
		Modules.register(new Visuals.BlockOverlay());
		Modules.register(new Visuals.Zoom());
		Modules.register(new Visuals.MotionBlur());
		Modules.register(new Visuals.Nametags());
		Modules.register(new HealthIndicator());
		Modules.register(new Visuals.Fullbright());
		Modules.register(new Utilities.ToggleSprint());
		Modules.register(new SimpleHuds.ServerInfo());
		Modules.register(new SimpleHuds.PingDisplay());
		Modules.register(new InfoHuds.Direction());
		Modules.register(new InfoHuds.ItemCounter());
		Modules.register(new InventoryView());
		Modules.register(new SimpleHuds.Clock());
		Modules.register(new SimpleHuds.Speed());
		Modules.register(new SimpleHuds.Memory());
		Modules.register(new CombatHuds.ComboCounter());
		Modules.register(new CombatHuds.ReachDisplay());
		Modules.register(new InfoHuds.PackDisplay());
		Modules.register(new VanillaHuds.ScoreboardHud());
		Modules.register(new VanillaHuds.BossBar());
		Modules.register(new Tablist());
		Modules.register(new Saturation());
		Modules.register(new Visuals.Freelook());
		Modules.register(new Visuals.HitColor());
		Modules.register(new Visuals.DamageTint());
		Modules.register(new ItemPhysics());
		Modules.register(new Visuals.Particles());
		Modules.register(new Visuals.CustomHand());
		Modules.register(new Visuals.TimeWeather());
		Modules.register(new Visuals.ClearFluids());
		Modules.register(new Visuals.ScreenOverlays());
		Modules.register(new Visuals.LoadingScreen());
		Modules.register(new Utilities.AutoGG());
		Modules.register(new Utilities.ScreenshotHelper());
		Modules.register(new Utilities.Chat());
		Modules.register(new Waypoints());
		Modules.register(new Utilities.HotbarLock());
		Modules.register(new ItemPreviews());
		Modules.register(new NameProtect());
		Modules.register(new Utilities.MenuBlur());
	}
}
