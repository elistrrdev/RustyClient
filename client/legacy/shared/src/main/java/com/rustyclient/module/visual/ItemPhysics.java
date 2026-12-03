package com.rustyclient.module.visual;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.NumberSetting;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class ItemPhysics extends Module {
	private static final String AIR = "In the air";
	private static final float AIR_DEGREES_PER_TICK = 16f;
	private static final Map<Integer, Tumble> TUMBLE = new HashMap<>();
	private static long lastCleanup;

	public final BoolSetting flatBlocks = bool("Lay blocks flat", GENERAL, false);
	public final BoolSetting randomRotation = bool("Random ground rotation", GENERAL, true);
	public final NumberSetting itemSize = number("Item size", APPEARANCE, 1, 0.5, 2, 0.05, NumberSetting.times());
	public final BoolSetting airRotation = bool("Rotate in the air", AIR, false);
	public final NumberSetting airSpeed = number("Rotation speed", AIR, 1, 0.1, 3, 0.05, NumberSetting.times());
	public final BoolSetting followSpeed = bool("Faster when moving fast", AIR, true);
	public final BoolSetting slowInWater = bool("Slower in water", AIR, true);
	public final NumberSetting settleSpeed = number("Landing speed", AIR, 1, 0.2, 3, 0.05, NumberSetting.times());

	public ItemPhysics() {
		super("Item Physics", "package-open", Category.VISUAL, false);
		airSpeed.visibleWhen(airRotation::on);
		followSpeed.visibleWhen(airRotation::on);
		slowInWater.visibleWhen(airRotation::on);
		settleSpeed.visibleWhen(airRotation::on);
	}

	public static ItemPhysics active() {
		ItemPhysics p = Modules.get(ItemPhysics.class);
		return p != null && p.enabled() ? p : null;
	}

	private static final class Tumble {
		float angle;
		float age;
		long seen;
	}

	public float tumble(int entityId, float ageInTicks, boolean onGround, boolean inWater, float speed, float step) {
		if (!airRotation.on()) {
			return 0f;
		}
		long now = System.currentTimeMillis();
		cleanup(now);
		Tumble t = TUMBLE.get(entityId);
		if (t == null) {
			t = new Tumble();
			t.age = ageInTicks;
			TUMBLE.put(entityId, t);
		}
		float dt = Math.max(0f, Math.min(5f, ageInTicks - t.age));
		t.age = ageInTicks;
		t.seen = now;
		if (dt <= 0f) {
			return t.angle;
		}
		if (!onGround) {
			float rate = AIR_DEGREES_PER_TICK * airSpeed.f();
			if (followSpeed.on()) {
				rate *= Math.max(0.35f, Math.min(2.5f, speed * 4f));
			}
			if (slowInWater.on() && inWater) {
				rate *= 0.3f;
			}
			t.angle = (t.angle + rate * dt) % 360f;
		} else {
			float rest = Math.round(t.angle / step) * step;
			float ease = 1f - (float) Math.exp(-0.35f * settleSpeed.f() * dt);
			t.angle += (rest - t.angle) * ease;
			if (Math.abs(rest - t.angle) < 0.05f) {
				t.angle = rest % 360f;
			}
		}
		return t.angle;
	}

	private static void cleanup(long now) {
		if (now - lastCleanup < 2000) {
			return;
		}
		lastCleanup = now;
		Iterator<Tumble> it = TUMBLE.values().iterator();
		while (it.hasNext()) {
			if (now - it.next().seen > 3000) {
				it.remove();
			}
		}
	}
}
