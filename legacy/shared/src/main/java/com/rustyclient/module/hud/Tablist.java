package com.rustyclient.module.hud;

import com.rustyclient.RustyClient;
import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.RustyUsers;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.module.ClientSettings;
import com.rustyclient.platform.Compat;
import com.rustyclient.platform.LegacyGame;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Fonts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class Tablist extends Module {
	private static final String SORTING = "Sorting";
	private static final String PING = "Ping";
	private static final String LAYOUT = "Layout";
	private static final String TEXT = "Text";
	private static final String ICONS = "textures/gui/icons.png";

	private static final Comparator<LegacyGame.TabEntry> VANILLA_ORDER = new Comparator<LegacyGame.TabEntry>() {
		@Override
		public int compare(LegacyGame.TabEntry a, LegacyGame.TabEntry b) {
			if (a.spectator != b.spectator) {
				return a.spectator ? 1 : -1;
			}
			int teamCmp = a.teamName.compareTo(b.teamName);
			if (teamCmp != 0) {
				return teamCmp;
			}
			return a.sortName.compareToIgnoreCase(b.sortName);
		}
	};

	private final BoolSetting header = bool("Show header", GENERAL, true);
	private final BoolSetting footer = bool("Show footer", GENERAL, true);
	private final ChoiceSetting heads = choice("Player heads", GENERAL, "Auto", "Auto", "Always", "Never");
	private final BoolSetting scores = bool("Show scores", GENERAL, true);
	private final BoolSetting count = bool("Show player count", GENERAL, false);
	private final BoolSetting hideSpectators = bool("Hide spectators", GENERAL, false);
	private final BoolSetting highlightSelf = bool("Highlight yourself", GENERAL, false);
	private final BoolSetting shadow = bool("Text shadow", TEXT, true);
	private final ChoiceSetting font = choice("Font", TEXT, "Global", "Global", "Vanilla", "Rusty Client");
	private final NumberSetting textSize = number("Text size", TEXT, 9, 6, 14, 0.5, NumberSetting.decimal(""));
	private final ChoiceSetting nameAlign = choice("Name alignment", TEXT, "Left", "Left", "Center");
	private final ChoiceSetting headerAlign = choice("Header alignment", TEXT, "Center", "Left", "Center", "Right");
	private final ColorSetting nameColor = color("Name color", TEXT, 0xFFFFFFFF);
	private final ColorSetting spectatorColor = colorAlpha("Spectator color", TEXT, 0x90FFFFFF);
	private final ChoiceSetting ping = choice("Ping style", PING, "Bars", "Bars", "Number", "Bars and number", "Hidden");
	private final BoolSetting pingColors = bool("Color ping number", PING, true);
	private final BoolSetting pingMs = bool("Show ms", PING, true);
	private final ChoiceSetting sort = choice("Sort by", SORTING, "Server order", "Server order", "Name", "Ping");
	private final BoolSetting selfFirst = bool("Yourself first", SORTING, false);
	private final NumberSetting maxPlayers = number("Max players", SORTING, 80, 10, 200, 1, NumberSetting.integer(""));
	private final NumberSetting scale = number("Scale", LAYOUT, 1, 0.5, 2, 0.05, NumberSetting.times());
	private final NumberSetting maxRows = number("Rows per column", LAYOUT, 20, 5, 40, 1, NumberSetting.integer(""));
	private final NumberSetting rowHeight = number("Row height", LAYOUT, 8, 8, 16, 0.5, NumberSetting.decimal(""));
	private final NumberSetting rowGap = number("Row spacing", LAYOUT, 1, 0, 6, 0.5, NumberSetting.decimal(""));
	private final NumberSetting columnGap = number("Column spacing", LAYOUT, 5, 0, 24, 0.5, NumberSetting.decimal(""));
	private final NumberSetting padding = number("Padding", LAYOUT, 1, 0, 10, 0.5, NumberSetting.decimal(""));
	private final NumberSetting minWidth = number("Minimum column width", LAYOUT, 0, 0, 300, 1, NumberSetting.integer(""));
	private final NumberSetting top = number("Distance from top", LAYOUT, 10, 0, 120, 1, NumberSetting.integer(""));
	private final BoolSetting onePanel = add(new BoolSetting("single_panel", "One background panel", APPEARANCE, true));
	private final NumberSetting radius = number("Border radius", APPEARANCE, 0, 0, 12, 0.5, NumberSetting.decimal("px"));
	private final ColorSetting background = colorAlpha("Background color", APPEARANCE, 0x80000000);
	private final ColorSetting headerBackground = colorAlpha("Header and footer background", APPEARANCE, 0x80000000);
	private final ColorSetting rowColor = colorAlpha("Row color", APPEARANCE, 0x20FFFFFF);
	private final ColorSetting selfColor = colorAlpha("Your row color", APPEARANCE, 0x401AB0DD);

	public Tablist() {
		super("Tablist", "users", Category.HUD, false);
		heads.visibleWhen(Compat::is18);
		header.visibleWhen(Compat::is18);
		footer.visibleWhen(Compat::is18);
		hideSpectators.visibleWhen(Compat::is18);
		pingColors.visibleWhen(() -> ping.is("Number") || ping.is("Bars and number"));
		pingMs.visibleWhen(() -> ping.is("Number") || ping.is("Bars and number"));
		selfColor.visibleWhen(highlightSelf::on);
		headerBackground.visibleWhen(() -> !onePanel.on());
	}

	public static boolean renderTab() {
		Tablist tablist = Modules.get(Tablist.class);
		if (tablist == null || !tablist.enabled()) {
			return false;
		}
		Draw d = new Draw(Draw.guiScale() * tablist.scale.f());
		try {
			d.hudText(tablist.vanillaFont());
			tablist.draw(d);
		} catch (Throwable t) {
			RustyClient.warn("tablist failed to render", t);
		} finally {
			d.end();
		}
		return true;
	}

	private boolean vanillaFont() {
		if (font.is("Vanilla")) {
			return true;
		}
		if (font.is("Rusty Client")) {
			return false;
		}
		ClientSettings settings = ClientSettings.get();
		return settings == null || settings.hudFont.is("Vanilla");
	}

	private static final class Entry {
		final LegacyGame.TabEntry info;
		final float nameWidth;
		final boolean icon;
		final String scoreText;
		final float scoreWidth;

		Entry(LegacyGame.TabEntry info, float nameWidth, boolean icon, String scoreText, float scoreWidth) {
			this.info = info;
			this.nameWidth = nameWidth;
			this.icon = icon;
			this.scoreText = scoreText;
			this.scoreWidth = scoreWidth;
		}
	}

	private List<LegacyGame.TabEntry> sorted(LegacyGame.TabData data) {
		List<LegacyGame.TabEntry> list = new ArrayList<>();
		for (LegacyGame.TabEntry e : data.entries) {
			if (!hideSpectators.on() || !e.spectator) {
				list.add(e);
			}
		}
		Comparator<LegacyGame.TabEntry> order;
		if (sort.is("Name")) {
			order = (a, b) -> a.sortName.compareToIgnoreCase(b.sortName);
		} else if (sort.is("Ping")) {
			order = (a, b) -> {
				int ap = a.ping < 0 ? Integer.MAX_VALUE : a.ping;
				int bp = b.ping < 0 ? Integer.MAX_VALUE : b.ping;
				int c = Integer.compare(ap, bp);
				return c != 0 ? c : VANILLA_ORDER.compare(a, b);
			};
		} else {
			order = VANILLA_ORDER;
		}
		if (selfFirst.on()) {
			final Comparator<LegacyGame.TabEntry> inner = order;
			order = (a, b) -> {
				int c = Integer.compare(a.self ? 0 : 1, b.self ? 0 : 1);
				return c != 0 ? c : inner.compare(a, b);
			};
		}
		Collections.sort(list, order);
		int max = maxPlayers.i();
		return list.size() > max ? list.subList(0, max) : list;
	}

	private float width(Draw d, String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		if (d.vanillaFont()) {
			return Draw.vanillaWidth(text, textSize.f());
		}
		return d.styledWidth(text, Fonts.Style.SEMIBOLD, textSize.f());
	}

	private void text(Draw d, String text, float x, float y, float h, int argb) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float size = textSize.f();
		d.styledText(text, x, y + h / 2f, Fonts.Style.SEMIBOLD, size, argb, shadow.on());
	}

	private static List<String> splitLines(String raw) {
		List<String> out = new ArrayList<>();
		if (raw == null || raw.isEmpty()) {
			return out;
		}
		String[] parts = raw.split("\n", -1);
		String carry = "";
		for (String part : parts) {
			out.add(carry + part);
			carry = carryFormatting(carry, part);
		}
		return out;
	}

	private static String carryFormatting(String carry, String text) {
		StringBuilder out = new StringBuilder(carry);
		for (int i = 0; i + 1 < text.length(); i++) {
			if (text.charAt(i) != '\u00a7') {
				continue;
			}
			char c = Character.toLowerCase(text.charAt(i + 1));
			if (c == 'r') {
				out.setLength(0);
			} else if ("0123456789abcdef".indexOf(c) >= 0) {
				out.setLength(0);
				out.append('\u00a7').append(c);
			} else if ("klmno".indexOf(c) >= 0) {
				out.append('\u00a7').append(c);
			}
			i++;
		}
		return out.toString();
	}

	private static int pingColor(int latency) {
		if (latency < 0) {
			return 0xFFAAAAAA;
		}
		if (latency < 80) {
			return 0xFF55FF55;
		}
		if (latency < 150) {
			return 0xFFFFFF55;
		}
		if (latency < 250) {
			return 0xFFFFAA00;
		}
		return 0xFFFF5555;
	}

	private String pingText(int latency) {
		if (latency < 0) {
			return "?";
		}
		return latency + (pingMs.on() ? "ms" : "");
	}

	private void draw(Draw d) {
		if (!Compat.bridge.inWorld()) {
			return;
		}
		LegacyGame.TabData data = Compat.game.tabData();
		if (data == null || data.entries.isEmpty()) {
			return;
		}
		List<LegacyGame.TabEntry> infos = sorted(data);
		boolean showScores = scores.on() && data.hasScoreboard;
		float rowH = rowHeight.f();
		float pitch = rowH + rowGap.f();
		float iconW = 11f * textSize.f() / 9f;
		float spacer = width(d, " ");
		List<Entry> entries = new ArrayList<>(infos.size());
		float maxName = 0;
		float maxScore = 0;
		boolean showIcons = Compat.is18() && RustyUsers.tablistIcon();
		for (LegacyGame.TabEntry info : infos) {
			boolean icon = showIcons && info.rustyUser;
			float nw = width(d, info.formattedName) + (icon ? iconW : 0);
			maxName = Math.max(maxName, nw);
			String st = null;
			float sw = 0;
			if (showScores && info.hasScore) {
				st = "\u00a7e" + info.score;
				sw = width(d, st);
				maxScore = Math.max(maxScore, sw > 0 ? spacer + sw : 0);
			}
			entries.add(new Entry(info, nw, icon, st, sw));
		}

		int slots = entries.size();
		int limit = maxRows.i();
		int rows = slots;
		int cols = 1;
		while (rows > limit) {
			cols++;
			rows = (slots + cols - 1) / cols;
		}
		boolean showHead = Compat.is18() && (heads.is("Always") || (heads.is("Auto") && data.canShowHeads));
		float headW = showHead ? rowH + 1 : 0;
		float scoreArea = !showScores ? 0 : maxScore;
		float pingW = 0;
		if (ping.is("Bars")) {
			pingW = 11;
		} else if (ping.is("Number") || ping.is("Bars and number")) {
			float numberW = width(d, pingText(999));
			pingW = numberW + 3 + (ping.is("Bars and number") ? 11 : 0);
		}
		float screenW = Draw.windowWidth() / d.s;
		float colGap = columnGap.f();
		float slotW = Math.min(cols * (headW + maxName + scoreArea + pingW + 2), screenW - 50) / cols;
		slotW = Math.max(slotW, minWidth.f());
		float listW = slotW * cols + (cols - 1) * colGap;
		float pad = padding.f();
		float lineH = 9f * textSize.f() / 9f;

		List<String> headerLines = new ArrayList<>();
		if (Compat.is18() && header.on() && data.header != null && !data.header.isEmpty()) {
			headerLines.addAll(splitLines(data.header));
		}
		if (count.on()) {
			headerLines.add("\u00a77" + infos.size() + (infos.size() == 1 ? " player" : " players"));
		}
		List<String> footerLines = new ArrayList<>();
		if (Compat.is18() && footer.on() && data.footer != null && !data.footer.isEmpty()) {
			footerLines.addAll(splitLines(data.footer));
		}
		float maxW = listW;
		for (String line : headerLines) {
			maxW = Math.max(maxW, width(d, line));
		}
		for (String line : footerLines) {
			maxW = Math.max(maxW, width(d, line));
		}
		float boxW = maxW + pad * 2;
		float boxX = screenW / 2f - boxW / 2f;
		float y = top.f();
		float headerH = headerLines.isEmpty() ? 0 : headerLines.size() * lineH + pad * 2;
		float listH = rows * pitch - rowGap.f() + pad * 2;
		float footerH = footerLines.isEmpty() ? 0 : footerLines.size() * lineH + pad * 2;
		float gap = onePanel.on() ? 0 : 1;
		float r = radius.f();

		if (onePanel.on()) {
			float total = headerH + listH + footerH;
			d.round(boxX, y, boxW, total, Math.min(r, Math.min(boxW, total) / 2f), background.argb());
		}

		if (!headerLines.isEmpty()) {
			if (!onePanel.on()) {
				d.round(boxX, y, boxW, headerH, Math.min(r, Math.min(boxW, headerH) / 2f), headerBackground.argb());
			}
			float ly = y + pad;
			for (String line : headerLines) {
				drawLine(d, line, boxX + pad, maxW, ly, lineH);
				ly += lineH;
			}
			y += headerH + gap;
		}

		if (!onePanel.on()) {
			d.round(boxX, y, boxW, listH, Math.min(r, Math.min(boxW, listH) / 2f), background.argb());
		}
		float listX = screenW / 2f - listW / 2f;
		float listY = y + pad;
		for (int i = 0; i < slots; i++) {
			int col = i / rows;
			int row = i % rows;
			float x = listX + col * (slotW + colGap);
			float ry = listY + row * pitch;
			Entry entry = entries.get(i);
			LegacyGame.TabEntry info = entry.info;
			int fill = highlightSelf.on() && info.self ? selfColor.argb() : rowColor.argb();
			d.rect(x, ry, slotW, rowH, fill);
			float cx = x;
			if (showHead) {
				d.tabHead(info.handle, cx, ry, rowH);
				cx += headW;
			}
			float nameStart = cx;
			float nameRoom = slotW - headW - pingW - (showScores && !info.spectator ? scoreArea : 0);
			if (nameAlign.is("Center")) {
				nameStart = cx + Math.max(0, (nameRoom - entry.nameWidth) / 2f);
			}
			float tx = nameStart;
			if (entry.icon) {
				float size = 8f * textSize.f() / 9f;
				com.rustyclient.render.Tex logo = RustyUsers.logo();
				if (logo != null) {
					d.image(logo, tx, ry + (rowH - size) / 2f, size, size, 0xFFFFFFFF);
				}
				tx += iconW;
			}
			String shown = info.spectator ? "\u00a7o" + info.formattedName : info.formattedName;
			text(d, shown, tx, ry, rowH, info.spectator ? spectatorColor.argb() : nameColor.argb());
			if (showScores && !info.spectator && entry.scoreText != null) {
				float right = cx + maxName + 1 + scoreArea;
				text(d, entry.scoreText, right - entry.scoreWidth, ry, rowH, 0xFFFFFFFF);
			}
			drawPing(d, info.ping, x + slotW, ry, rowH);
		}
		y += listH + gap;

		if (!footerLines.isEmpty()) {
			if (!onePanel.on()) {
				d.round(boxX, y, boxW, footerH, Math.min(r, Math.min(boxW, footerH) / 2f), headerBackground.argb());
			}
			float ly = y + pad;
			for (String line : footerLines) {
				drawLine(d, line, boxX + pad, maxW, ly, lineH);
				ly += lineH;
			}
		}
	}

	private void drawLine(Draw d, String line, float x, float w, float y, float h) {
		float lw = width(d, line);
		float lx;
		if (headerAlign.is("Left")) {
			lx = x;
		} else if (headerAlign.is("Right")) {
			lx = x + w - lw;
		} else {
			lx = x + (w - lw) / 2f;
		}
		text(d, line, lx, y, h, 0xFFFFFFFF);
	}

	private void drawPing(Draw d, int latency, float right, float y, float h) {
		if (ping.is("Hidden")) {
			return;
		}
		float x = right;
		if (ping.is("Bars") || ping.is("Bars and number")) {
			x -= 11;
			int bar;
			if (latency < 0) {
				bar = 5;
			} else if (latency < 150) {
				bar = 0;
			} else if (latency < 300) {
				bar = 1;
			} else if (latency < 600) {
				bar = 2;
			} else if (latency < 1000) {
				bar = 3;
			} else {
				bar = 4;
			}
			d.resourceRegion(ICONS, 256, 256, 0, 176 + bar * 8, 10, 8, x, y + (h - 8f) / 2f, 10, 8, 0xFFFFFFFF);
			x -= 2;
		}
		if (ping.is("Number") || ping.is("Bars and number")) {
			String text = pingText(latency);
			float size = Math.min(7.5f, textSize.f());
			float w = width(d, text) * size / textSize.f();
			int color = pingColors.on() ? pingColor(latency) : 0xFFAAAAAA;
			d.styledText(text, x - w, y + h / 2f, Fonts.Style.SEMIBOLD, size, color, shadow.on());
		}
	}
}
