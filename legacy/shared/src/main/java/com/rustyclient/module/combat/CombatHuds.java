package com.rustyclient.module.combat;

import com.rustyclient.core.Category;
import com.rustyclient.core.Combat;
import com.rustyclient.core.TextHud;
import com.rustyclient.core.setting.BoolSetting;

import java.util.Locale;

public final class CombatHuds {
	private CombatHuds() {
	}

	public static final class ComboCounter extends TextHud {
		private final BoolSetting hideZero = bool("Hide when zero", GENERAL, false);

		public ComboCounter() {
			super("Combo Counter", "flame", Category.HUD, false, 0.01, 0.64);
		}

		@Override
		public boolean visibleNow() {
			return !hideZero.on() || Combat.combo() > 0;
		}

		@Override
		protected String label() {
			return "Combo";
		}

		@Override
		protected String value() {
			return String.valueOf(Combat.combo());
		}
	}

	public static final class ReachDisplay extends TextHud {
		public ReachDisplay() {
			super("Reach Display", "ruler", Category.HUD, false, 0.01, 0.70);
		}

		@Override
		protected String label() {
			return "Reach";
		}

		@Override
		protected String value() {
			double r = Combat.reach();
			return r < 0 ? "0.00" : String.format(Locale.ROOT, "%.2f", r);
		}
	}
}
