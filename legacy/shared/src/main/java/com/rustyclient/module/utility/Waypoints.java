package com.rustyclient.module.utility;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Theme;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.KeySetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.gui.RustyScreen;
import com.rustyclient.module.ClientSettings;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Fonts;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Waypoints extends Module {
	public static final class Point {
		public final String world;
		public String name;
		public final double x;
		public final double y;
		public final double z;
		public int color;
		public boolean visible = true;
		public final boolean death;

		Point(String world, String name, double x, double y, double z, int color, boolean visible, boolean death) {
			this.world = world;
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
			this.visible = visible;
			this.death = death;
		}
	}

	public static final int[] COLORS = {0xFF1AB0DD, 0xFFF2C14E, 0xFF6CCB8C, 0xFFF07EA8, 0xFFEF5B52, 0xFFA78BFA, 0xFFFF9F43, 0xFFF2EEEA};
	private static final int DEATH_COLOR = 0xFFEF5B52;
	private static final String LABEL = "Label";
	private static final String DRAW_OVER = "Draw over";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public final KeySetting addKey = key("Add waypoint key", KEYBIND, "key.keyboard.n");
	public final KeySetting menuKey = key("Waypoints menu key", KEYBIND, "key.keyboard.m");
	public final KeySetting removeKey = key("Remove nearest key", KEYBIND, KeySetting.NONE);
	public final BoolSetting beam = bool("Show beam", GENERAL, true);
	public final BoolSetting labels = bool("Show labels", GENERAL, true);
	public final BoolSetting distance = bool("Show distance", GENERAL, true);
	public final BoolSetting deathPoint = bool("Waypoint on death", GENERAL, false);
	public final NumberSetting beamWidth = number("Beam width", APPEARANCE, 0.35, 0.1, 1, 0.05, NumberSetting.decimal(""));
	public final NumberSetting beamOpacity = number("Beam opacity", APPEARANCE, 0.45, 0.1, 1, 0.05, NumberSetting.percent());
	public final NumberSetting maxDistance = number("Max distance", APPEARANCE, 5000, 100, 20000, 100, NumberSetting.integer(" blocks"));
	public final BoolSetting fade = bool("Fade beam and label when close", GENERAL, true);
	public final NumberSetting fadeFull = number("Fully visible from", APPEARANCE, 32, 4, 128, 1, NumberSetting.integer(" blocks"));
	public final NumberSetting fadeHidden = number("Hidden closer than", APPEARANCE, 4, 0, 64, 1, NumberSetting.integer(" blocks"));
	public final ChoiceSetting labelStyle = choice("Label design", LABEL, "Classic", "Classic", "Rusty");
	public final NumberSetting labelSize = number("Label size", LABEL, 1, 0.5, 2.5, 0.05, NumberSetting.percent());
	public final ChoiceSetting classicText = choice("Text color", LABEL, "White", "White", "Waypoint color");
	public final ChoiceSetting classicBorder = choice("Border color", LABEL, "Waypoint color", "Waypoint color", "Dark", "None");
	public final ColorSetting classicBack = colorAlpha("Background", LABEL, 0x90000000);
	public final BoolSetting classicShadow = bool("Text shadow", LABEL, false);
	public final BoolSetting classicBrackets = bool("Distance in brackets", LABEL, true);
	public final BoolSetting overBlocks = bool("Blocks", DRAW_OVER, true);
	public final BoolSetting overPlayers = bool("Players", DRAW_OVER, false);
	public final BoolSetting overHostile = bool("Hostile mobs", DRAW_OVER, false);
	public final BoolSetting overFriendly = bool("Friendly mobs", DRAW_OVER, false);
	public final BoolSetting overOther = bool("Other entities", DRAW_OVER, true);
	public final ChoiceSetting whenCovered = choice("When covered", DRAW_OVER, "Hide", "Hide", "Dim");

	private final Map<Point, Float> coverFade = new HashMap<>();
	private final List<Point> points = new ArrayList<>();
	private long lastDraw = System.nanoTime();
	private boolean loaded;
	private boolean addWas;
	private boolean removeWas;
	private boolean menuWas;
	private boolean wasDead;

	public Waypoints() {
		super("Waypoints", "map-pin", Category.UTILITY, false);
		whenCovered.visibleWhen(() -> !overBlocks.on() || !overPlayers.on() || !overHostile.on() || !overFriendly.on() || !overOther.on());
		classicText.visibleWhen(this::classic);
		classicBorder.visibleWhen(this::classic);
		classicBack.visibleWhen(this::classic);
		classicShadow.visibleWhen(this::classic);
		classicBrackets.visibleWhen(() -> classic() && distance.on());
	}

	public boolean classic() {
		return labelStyle.is("Classic");
	}

	private Path file() {
		return Compat.bridge.configDir().resolve("rustyclient-waypoints.json");
	}

	public String world() {
		if (!Compat.bridge.inWorld()) {
			return "";
		}
		String ip = Compat.bridge.serverIp();
		String base = ip != null && !ip.isEmpty() ? ip : "local";
		return base + "|" + Compat.bridge.dimensionId();
	}

	public static String worldLabel(String world) {
		int split = world.indexOf('|');
		if (split < 0) {
			return world;
		}
		String server = world.substring(0, split);
		String dimension = world.substring(split + 1);
		int colon = dimension.indexOf(':');
		dimension = colon >= 0 ? dimension.substring(colon + 1) : dimension;
		dimension = dimension.replace('_', ' ');
		return (server.equals("local") ? "Singleplayer" : server) + ", " + dimension;
	}

	public void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			if (!Files.isRegularFile(file())) {
				return;
			}
			String raw = new String(Files.readAllBytes(file()), StandardCharsets.UTF_8);
			JsonElement root = new JsonParser().parse(raw);
			for (JsonElement e : root.getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				boolean visible = !o.has("visible") || o.get("visible").getAsBoolean();
				boolean death = o.has("death") && o.get("death").getAsBoolean();
				points.add(new Point(o.get("world").getAsString(), o.get("name").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(), o.get("color").getAsInt(), visible, death));
			}
		} catch (Exception ignored) {
		}
	}

	public void save() {
		JsonArray arr = new JsonArray();
		for (Point p : points) {
			JsonObject o = new JsonObject();
			o.addProperty("world", p.world);
			o.addProperty("name", p.name);
			o.addProperty("x", p.x);
			o.addProperty("y", p.y);
			o.addProperty("z", p.z);
			o.addProperty("color", p.color);
			o.addProperty("visible", p.visible);
			o.addProperty("death", p.death);
			arr.add(o);
		}
		try {
			Files.createDirectories(file().getParent());
			Files.write(file(), GSON.toJson(arr).getBytes(StandardCharsets.UTF_8));
		} catch (Exception ignored) {
		}
	}

	public List<Point> points() {
		load();
		return Collections.unmodifiableList(points);
	}

	public Point addHere() {
		load();
		double[] pos = Compat.bridge.playerPos();
		if (pos == null) {
			return null;
		}
		int count = 0;
		String here = world();
		for (Point p : points) {
			if (p.world.equals(here) && !p.death) {
				count++;
			}
		}
		Point point = new Point(here, "Waypoint " + (count + 1), Math.floor(pos[0]) + 0.5, Math.floor(pos[1]), Math.floor(pos[2]) + 0.5, COLORS[count % COLORS.length], true, false);
		points.add(point);
		save();
		return point;
	}

	private void addDeath() {
		double[] pos = Compat.bridge.playerPos();
		if (pos == null) {
			return;
		}
		String here = world();
		int count = 0;
		for (Point p : points) {
			if (p.world.equals(here) && p.death) {
				count++;
			}
		}
		String name = count == 0 ? "Death" : "Death " + (count + 1);
		points.add(new Point(here, name, Math.floor(pos[0]) + 0.5, Math.floor(pos[1]), Math.floor(pos[2]) + 0.5, DEATH_COLOR, true, true));
		save();
		Compat.bridge.addChatMessage("Saved " + name + " at " + (int) Math.floor(pos[0]) + " " + (int) Math.floor(pos[1]) + " " + (int) Math.floor(pos[2]));
	}

	public void remove(Point point) {
		load();
		points.remove(point);
		coverFade.remove(point);
		save();
	}

	public double distanceTo(Point p) {
		double[] pos = Compat.bridge.playerPos();
		if (pos == null || !p.world.equals(world())) {
			return -1;
		}
		double dx = pos[0] - p.x, dy = pos[1] - p.y, dz = pos[2] - p.z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	@Override
	public void tick() {
		load();
		boolean free = !Compat.bridge.isScreenOpen();
		boolean add = free && addKey.bound() && Compat.isKeyDown(addKey.get());
		boolean remove = free && removeKey.bound() && Compat.isKeyDown(removeKey.get());
		boolean menu = free && menuKey.bound() && Compat.isKeyDown(menuKey.get());
		double[] pos = Compat.bridge.playerPos();
		if (add && !addWas && pos != null) {
			Point p = addHere();
			if (p != null) {
				Compat.bridge.addChatMessage("Added " + p.name + " at " + (int) Math.floor(p.x) + " " + (int) Math.floor(p.y) + " " + (int) Math.floor(p.z));
			}
		}
		if (remove && !removeWas && pos != null) {
			Point nearest = null;
			double best = Double.MAX_VALUE;
			String here = world();
			for (Point p : points) {
				if (!p.world.equals(here)) {
					continue;
				}
				double dx = pos[0] - p.x, dy = pos[1] - p.y, dz = pos[2] - p.z;
				double dist = dx * dx + dy * dy + dz * dz;
				if (dist < best) {
					best = dist;
					nearest = p;
				}
			}
			if (nearest != null) {
				remove(nearest);
				Compat.bridge.addChatMessage("Removed " + nearest.name);
			}
		}
		if (menu && !menuWas) {
			RustyScreen.open(RustyScreen.Page.WAYPOINTS);
		}
		addWas = add;
		removeWas = remove;
		menuWas = menu;
		boolean dead = Compat.bridge.playerDead();
		if (dead && !wasDead && deathPoint.on()) {
			addDeath();
		}
		wasDead = dead;
	}

	public float closeness(double distance) {
		float hidden = fadeHidden.f();
		float full = Math.max(hidden + 1f, fadeFull.f());
		return (float) Math.max(0, Math.min(1, (distance - hidden) / (full - hidden)));
	}

	public float stepCover(Point p, boolean covered, float dt) {
		float target = covered ? (whenCovered.is("Dim") ? 0.3f : 0f) : 1f;
		Float prev = coverFade.get(p);
		float shown = prev == null ? target : prev;
		shown += (target - shown) * Math.min(1f, dt * 14f);
		if (Math.abs(target - shown) < 0.01f) {
			shown = target;
		}
		coverFade.put(p, shown);
		return shown;
	}

	public float stepDt() {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastDraw) / 1e9f);
		lastDraw = now;
		return dt;
	}

	public String classicText(Point p, String meters) {
		if (meters.isEmpty()) {
			return p.name;
		}
		return p.name + (classicBrackets.on() ? " [" + meters + "]" : " " + meters);
	}

	public float labelWidth(Draw d, Point p, String meters, float sc) {
		if (classic()) {
			boolean was = d.vanillaFont();
			d.hudText(true);
			float w = d.width(classicText(p, meters), Fonts.Style.SEMIBOLD, 9 * sc) + 7 * sc;
			d.hudText(was);
			return w;
		}
		float nameW = d.width(p.name, Fonts.Style.SEMIBOLD, 8 * sc);
		float distW = meters.isEmpty() ? 0 : d.width(meters, Fonts.Style.MEDIUM, 7.5f * sc) + 5 * sc;
		return nameW + distW + 18 * sc;
	}

	public void drawLabel(Draw d, Point p, double dist, float x, float y, float alphaMul) {
		if (alphaMul <= 0f) {
			return;
		}
		ClientSettings settings = ClientSettings.get();
		d.hudText(settings == null || settings.hudFont.is("Vanilla"));
		String meters = distance.on() ? String.format(Locale.ROOT, "%.0fm", dist) : "";
		float sc = labelSize.f();
		float before = d.alpha();
		d.alpha(before * alphaMul);
		if (classic()) {
			classicLabel(d, p, meters, x, y, sc);
			d.hudText(settings == null || settings.hudFont.is("Vanilla"));
		} else {
			float nameW = d.width(p.name, Fonts.Style.SEMIBOLD, 8 * sc);
			float distW = meters.isEmpty() ? 0 : d.width(meters, Fonts.Style.MEDIUM, 7.5f * sc) + 5 * sc;
			float w = nameW + distW + 18 * sc, h = 13 * sc;
			float left = x - w / 2f, topY = y - h / 2f;
			d.round(left, topY, w, h, 4 * sc, 0xC00F0E0D);
			d.circle(left + 7 * sc, y, 2.5f * sc, p.color);
			d.textMid(p.name, left + 12 * sc, y, Fonts.Style.SEMIBOLD, 8 * sc, Theme.TEXT);
			if (!meters.isEmpty()) {
				d.textMid(meters, left + 12 * sc + nameW + 5 * sc, y, Fonts.Style.MEDIUM, 7.5f * sc, Theme.MUTED);
			}
		}
		d.alpha(before);
	}

	private void classicLabel(Draw d, Point p, String meters, float x, float y, float sc) {
		d.hudText(true);
		String text = classicText(p, meters);
		float size = 9 * sc;
		float tw = d.width(text, Fonts.Style.SEMIBOLD, size);
		float w = snap(d, tw + 5 * sc), h = snap(d, 11 * sc);
		float left = snap(d, x - w / 2f), top = snap(d, y - h / 2f);
		d.rect(left, top, w, h, classicBack.argb());
		if (!classicBorder.is("None")) {
			int border = classicBorder.is("Waypoint color") ? p.color : 0xC0000000;
			float t = Math.max(1f, snap(d, sc));
			d.rect(left - t, top - t, w + 2 * t, t, border);
			d.rect(left - t, top + h, w + 2 * t, t, border);
			d.rect(left - t, top, t, h, border);
			d.rect(left + w, top, t, h, border);
		}
		int color = classicText.is("Waypoint color") ? (p.color | 0xFF000000) : 0xFFFFFFFF;
		d.textShadowed(text, left + snap(d, 3 * sc), top + h / 2f, Fonts.Style.SEMIBOLD, size, color, classicShadow.on());
	}

	private static float snap(Draw d, float units) {
		return Math.round(units * d.s) / d.s;
	}
}
