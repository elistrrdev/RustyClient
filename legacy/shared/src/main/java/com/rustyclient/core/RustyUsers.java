package com.rustyclient.core;

import com.rustyclient.module.ClientSettings;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Tex;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RustyUsers {
	public static final int MARK = 0x80;
	private static final Set<UUID> USERS = Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());
	private static Boolean shared;
	private static Tex logoTex;

	private RustyUsers() {
	}

	public static boolean sharing() {
		ClientSettings settings = ClientSettings.get();
		return settings == null || settings.shareUsage.on();
	}

	public static int mark(int parts) {
		return sharing() ? parts | MARK : parts & ~MARK;
	}

	public static void setRemote(UUID id, boolean uses) {
		if (id == null) {
			return;
		}
		if (uses) {
			USERS.add(id);
		} else {
			USERS.remove(id);
		}
	}

	public static boolean shareChanged() {
		if (!Compat.bridge.inWorld()) {
			USERS.clear();
			shared = null;
			return false;
		}
		boolean share = sharing();
		boolean changed = shared != null && shared != share;
		shared = share;
		return changed;
	}

	public static boolean uses(UUID id) {
		if (id == null) {
			return false;
		}
		String self = Compat.bridge.uuid();
		if (self != null && self.equals(id.toString())) {
			return true;
		}
		return USERS.contains(id);
	}

	public static boolean nametagIcon() {
		ClientSettings settings = ClientSettings.get();
		return settings == null || settings.nametagIcon.on();
	}

	public static boolean tablistIcon() {
		ClientSettings settings = ClientSettings.get();
		return settings == null || settings.tablistIcon.on();
	}

	public static Tex logo() {
		if (logoTex == null) {
			logoTex = Tex.resource("/assets/rustyclient/textures/gui/sprites/logo.png");
		}
		return logoTex;
	}
}
