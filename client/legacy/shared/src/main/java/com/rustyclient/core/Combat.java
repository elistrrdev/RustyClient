package com.rustyclient.core;

import com.rustyclient.platform.Compat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Combat {
	private static final class Pending {
		final Object target;
		final int tick;

		Pending(Object target, int tick) {
			this.target = target;
			this.tick = tick;
		}
	}

	private static final List<Pending> PENDING = new ArrayList<>();
	private static int ticks;
	private static int combo;
	private static long lastHit;
	private static double reach = -1;
	private static long reachTime;
	private static int lastHurtTime;

	private Combat() {
	}

	public static void onAttack(Object entity, double hitDistance, boolean living) {
		if (!Compat.bridge.inWorld()) {
			return;
		}
		if (hitDistance >= 0) {
			reach = hitDistance;
			reachTime = System.currentTimeMillis();
		}
		if (living && entity != null) {
			PENDING.add(new Pending(entity, ticks));
		}
	}

	public static void tick(boolean inWorld, int playerHurtTime, EntityProbe probe) {
		ticks++;
		if (!inWorld) {
			PENDING.clear();
			combo = 0;
			lastHurtTime = 0;
			return;
		}
		Iterator<Pending> it = PENDING.iterator();
		while (it.hasNext()) {
			Pending p = it.next();
			int ht = probe.hurtTime(p.target);
			if (ht > 0 && ht >= 8) {
				combo++;
				lastHit = System.currentTimeMillis();
				it.remove();
			} else if (ticks - p.tick > 6 || !probe.alive(p.target)) {
				it.remove();
			}
		}
		if (playerHurtTime > lastHurtTime && playerHurtTime >= 9) {
			combo = 0;
		}
		lastHurtTime = playerHurtTime;
		if (combo > 0 && System.currentTimeMillis() - lastHit > 3000) {
			combo = 0;
		}
	}

	public static int combo() {
		return combo;
	}

	public static double reach() {
		return System.currentTimeMillis() - reachTime > 5000 ? -1 : reach;
	}

	public interface EntityProbe {
		int hurtTime(Object entity);

		boolean alive(Object entity);
	}
}
