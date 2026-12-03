package com.rustyclient.render;

import com.rustyclient.module.ClientSettings;
import com.rustyclient.module.utility.NameProtect;
import com.rustyclient.platform.Compat;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

public final class Draw {
	public final float s;
	private float ox;
	private float oy;
	private float alpha = 1f;
	private boolean vanilla;
	private boolean hud;
	private boolean bold;
	private boolean texturing = true;

	public Draw(float unitPx) {
		this.s = unitPx;
		Compat.bridge.beginDraw();
		Compat.bridge.enableTexture2D();
	}

	public static float guiScale() {
		return Compat.bridge.guiScale();
	}

	public static int windowWidth() {
		return Compat.bridge.windowWidth();
	}

	public static int windowHeight() {
		return Compat.bridge.windowHeight();
	}

	public void end() {
		ensureTexture(true);
		Compat.bridge.endDraw();
	}

	public void origin(float x, float y) {
		this.ox = x;
		this.oy = y;
	}

	public float originX() {
		return ox;
	}

	public float originY() {
		return oy;
	}

	public Draw hudText(boolean vanillaFont) {
		this.hud = true;
		this.vanilla = vanillaFont;
		return this;
	}

	public boolean vanillaFont() {
		return vanilla;
	}

	public Draw vanillaBold(boolean on) {
		this.bold = on;
		return this;
	}

	private float vanillaScale(float size) {
		float k = Math.max(0.25f, size * s / 9f);
		float whole = Math.round(k);
		return whole >= 1 && Math.abs(k - whole) < 0.12f ? whole : k;
	}

	private float vanillaWidthPx(String text, float size) {
		return Compat.bridge.vanillaWidth(text, bold) * vanillaScale(size);
	}

	private float vanillaVisualPx(String text, float size) {
		return Math.max(0, vanillaWidthPx(text, size) - vanillaScale(size));
	}

	private void vanillaRun(String text, float px, float topPx, float size, int argb, boolean shadow) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		float k = vanillaScale(size);
		ensureTexture(true);
		Compat.bridge.drawVanillaString(text, Math.round(px), Math.round(topPx), k, col(argb), bold, shadow);
		Compat.bridge.beginDraw();
		texturing = true;
		Compat.bridge.enableTexture2D();
	}

	public void alpha(float a) {
		this.alpha = Math.max(0f, Math.min(1f, a));
	}

	public float alpha() {
		return alpha;
	}

	public int px(float v) {
		return Math.round(v * s);
	}

	private int sx(float x) {
		return Math.round(ox + x * s);
	}

	private int sy(float y) {
		return Math.round(oy + y * s);
	}

	private int col(int argb) {
		if (alpha >= 1f) {
			return argb;
		}
		int a = Math.round((argb >>> 24) * alpha);
		return (a << 24) | (argb & 0xFFFFFF);
	}

	private void ensureTexture(boolean on) {
		if (texturing != on) {
			texturing = on;
			if (on) {
				Compat.bridge.enableTexture2D();
			} else {
				Compat.bridge.disableTexture2D();
			}
		}
	}

	private static void glColor(int argb) {
		GL11.glColor4f(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
	}

	private void fillPx(int x0, int y0, int x1, int y1, int color) {
		if (x1 <= x0 || y1 <= y0 || (color >>> 24) == 0) {
			return;
		}
		ensureTexture(false);
		glColor(color);
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glVertex2f(x0, y0);
		GL11.glVertex2f(x0, y1);
		GL11.glVertex2f(x1, y1);
		GL11.glVertex2f(x1, y0);
		GL11.glEnd();
	}

	private void gradientVPx(int x0, int y0, int x1, int y1, int top, int bottom) {
		if (x1 <= x0 || y1 <= y0) {
			return;
		}
		ensureTexture(false);
		GL11.glShadeModel(GL11.GL_SMOOTH);
		GL11.glBegin(GL11.GL_QUADS);
		glColor(top);
		GL11.glVertex2f(x0, y0);
		glColor(bottom);
		GL11.glVertex2f(x0, y1);
		GL11.glVertex2f(x1, y1);
		glColor(top);
		GL11.glVertex2f(x1, y0);
		GL11.glEnd();
		GL11.glShadeModel(GL11.GL_FLAT);
	}

	public void rect(float x, float y, float w, float h, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		fillPx(sx(x), sy(y), sx(x + w), sy(y + h), col(argb));
	}

	public void round(float x, float y, float w, float h, float r, int argb) {
		shape(x, y, w, h, r, 0, 0, argb);
	}

	public void ring(float x, float y, float w, float h, float r, float t, int argb) {
		shape(x, y, w, h, r, Math.max(1, Math.round(t * s)), 0, argb);
	}

	public void shadow(float x, float y, float w, float h, float r, float blur, int argb) {
		shape(x, y, w, h, r, 0, Math.max(1, Math.round(blur * s)), argb);
	}

	public void cornerMask(float x, float y, float w, float h, float r, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int x0 = sx(x), y0 = sy(y), x1 = sx(x + w), y1 = sy(y + h);
		int radius = Math.max(1, Math.min(Math.round(r * s), Math.min(x1 - x0, y1 - y0) / 2));
		Tex tex = Shapes.get(radius, -1, 0);
		int size = tex.width;
		int c = col(argb);
		blit(tex, x0, y0, radius, radius, 0, 0, radius, radius, c);
		blit(tex, x1 - radius, y0, radius, radius, size - radius, 0, radius, radius, c);
		blit(tex, x0, y1 - radius, radius, radius, 0, size - radius, radius, radius, c);
		blit(tex, x1 - radius, y1 - radius, radius, radius, size - radius, size - radius, radius, radius, c);
	}

	public void gradientV(float x, float y, float w, float h, int top, int bottom) {
		if (alpha <= 0f) {
			return;
		}
		gradientVPx(sx(x), sy(y), sx(x + w), sy(y + h), col(top), col(bottom));
	}

	public void pixelColumnGradients(float x, float y, float w, float h, IntFunction<int[]> column) {
		int x0 = sx(x), y0 = sy(y), x1 = sx(x + w), y1 = sy(y + h);
		int span = Math.max(1, x1 - x0);
		for (int px = x0; px < x1; px++) {
			int[] colors = column.apply(Math.round((px - x0) * 1000f / span));
			gradientVPx(px, y0, px + 1, y1, col(colors[0]), col(colors[1]));
		}
	}

	public void circle(float cx, float cy, float r, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int size = Math.max(1, Math.round(r * 2 * s));
		int x0 = Math.round(ox + cx * s - size / 2f);
		int y0 = Math.round(oy + cy * s - size / 2f);
		blit(Shapes.disc(size), x0, y0, size, size, 0, 0, size, size, col(argb));
	}

	private void shape(float x, float y, float w, float h, float r, int thickness, int blur, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int x0 = sx(x) - blur;
		int y0 = sy(y) - blur;
		int x1 = sx(x + w) + blur;
		int y1 = sy(y + h) + blur;
		int pw = x1 - x0;
		int ph = y1 - y0;
		if (pw <= 0 || ph <= 0) {
			return;
		}
		int radius = Math.round(r * s);
		radius = Math.max(0, Math.min(radius, Math.min(pw - blur * 2, ph - blur * 2) / 2));
		int n = radius + blur;
		if (n == 0) {
			fillPx(x0, y0, x1, y1, col(argb));
			return;
		}
		Tex tex = Shapes.get(radius, thickness, blur);
		int c = col(argb);
		int size = tex.width;
		int midW = pw - n * 2;
		int midH = ph - n * 2;
		int leftN = Math.min(n, pw / 2);
		int topN = Math.min(n, ph / 2);
		int rightN = pw - leftN - Math.max(0, midW);
		int bottomN = ph - topN - Math.max(0, midH);
		blit(tex, x0, y0, leftN, topN, 0, 0, leftN, topN, c);
		blit(tex, x1 - rightN, y0, rightN, topN, size - rightN, 0, rightN, topN, c);
		blit(tex, x0, y1 - bottomN, leftN, bottomN, 0, size - bottomN, leftN, bottomN, c);
		blit(tex, x1 - rightN, y1 - bottomN, rightN, bottomN, size - rightN, size - bottomN, rightN, bottomN, c);
		if (midW > 0) {
			blit(tex, x0 + leftN, y0, midW, topN, n, 0, 1, topN, c);
			blit(tex, x0 + leftN, y1 - bottomN, midW, bottomN, n, size - bottomN, 1, bottomN, c);
		}
		if (midH > 0) {
			blit(tex, x0, y0 + topN, leftN, midH, 0, n, leftN, 1, c);
			blit(tex, x1 - rightN, y0 + topN, rightN, midH, size - rightN, n, rightN, 1, c);
		}
		if (midW > 0 && midH > 0 && thickness == 0) {
			fillPx(x0 + leftN, y0 + topN, x0 + leftN + midW, y0 + topN + midH, c);
		}
	}

	private void blit(Tex tex, int x, int y, int w, int h, int u, int v, int uw, int vh, int color) {
		if (w <= 0 || h <= 0 || uw <= 0 || vh <= 0 || tex == null) {
			return;
		}
		ensureTexture(true);
		Compat.bridge.bindTexture(tex.glId);
		glColor(color);
		float u0 = u / (float) tex.width;
		float v0 = v / (float) tex.height;
		float u1 = (u + uw) / (float) tex.width;
		float v1 = (v + vh) / (float) tex.height;
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2f(u0, v0);
		GL11.glVertex2f(x, y);
		GL11.glTexCoord2f(u0, v1);
		GL11.glVertex2f(x, y + h);
		GL11.glTexCoord2f(u1, v1);
		GL11.glVertex2f(x + w, y + h);
		GL11.glTexCoord2f(u1, v0);
		GL11.glVertex2f(x + w, y);
		GL11.glEnd();
	}

	public void texture(Tex tex, int x, int y, int w, int h, int argb) {
		if (tex == null || (argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		blit(tex, x, y, w, h, 0, 0, tex.width, tex.height, col(argb));
	}

	public void image(Tex tex, float x, float y, float w, float h, int argb) {
		if (tex == null || (argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int x0 = sx(x), y0 = sy(y);
		blit(tex, x0, y0, sx(x + w) - x0, sy(y + h) - y0, 0, 0, tex.width, tex.height, col(argb));
	}

	public void region(Tex tex, float x, float y, float w, float h, int u, int v, int uw, int vh, int argb) {
		if (tex == null || (argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int x0 = sx(x), y0 = sy(y);
		blit(tex, x0, y0, sx(x + w) - x0, sy(y + h) - y0, u, v, uw, vh, col(argb));
	}

	public void icon(String name, float cx, float cy, float size, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int px = Math.max(2, Math.round(size * s));
		Tex tex = Icons.get(name, px);
		int x = Math.round(ox + cx * s - px / 2f);
		int y = Math.round(oy + cy * s - px / 2f);
		blit(tex, x, y, px, px, 0, 0, px, px, col(argb));
	}

	public FontAtlas font(Fonts.Style style, float size) {
		return Fonts.atlas(style, Math.round(size * s));
	}

	public float visualWidth(String text, Fonts.Style style, float size) {
		if (vanilla) {
			return vanillaVisualPx(text, size) / s;
		}
		return font(style, size).width(text) / s;
	}

	public float width(String text, Fonts.Style style, float size) {
		if (vanilla) {
			return vanillaWidthPx(text, size) / s;
		}
		return font(style, size).width(text) / s;
	}

	public float text(String text, float x, float y, Fonts.Style style, float size, int argb) {
		if (vanilla) {
			vanillaRun(text, ox + x * s, oy + y * s, size, argb, false);
			return vanillaWidthPx(text, size) / s;
		}
		FontAtlas atlas = font(style, size);
		float baseline = oy + y * s + atlas.ascent;
		return drawRun(atlas, text, ox + x * s, baseline, argb) / s;
	}

	public float textMid(String text, float x, float cy, Fonts.Style style, float size, int argb) {
		return textMid(text, x, cy, style, size, argb, false);
	}

	private float textMid(String text, float x, float cy, Fonts.Style style, float size, int argb, boolean shadow) {
		if (vanilla) {
			vanillaRun(text, ox + x * s, oy + cy * s - vanillaScale(size) * 3.5f, size, argb, shadow);
			return vanillaWidthPx(text, size) / s;
		}
		FontAtlas atlas = font(style, size);
		float baseline = oy + cy * s + atlas.capHeight / 2f;
		return drawRun(atlas, text, ox + x * s, baseline, argb) / s;
	}

	public void textCenter(String text, float cx, float cy, Fonts.Style style, float size, int argb) {
		if (vanilla) {
			float w = vanillaVisualPx(text, size);
			vanillaRun(text, ox + cx * s - w / 2f, oy + cy * s - vanillaScale(size) * 3.5f, size, argb, hudShadow(false));
			return;
		}
		FontAtlas atlas = font(style, size);
		float w = atlas.width(text);
		float baseline = oy + cy * s + atlas.capHeight / 2f;
		drawRun(atlas, text, ox + cx * s - w / 2f, baseline, argb);
	}

	public void textRight(String text, float rx, float cy, Fonts.Style style, float size, int argb) {
		if (vanilla) {
			float w = vanillaVisualPx(text, size);
			vanillaRun(text, ox + rx * s - w, oy + cy * s - vanillaScale(size) * 3.5f, size, argb, hudShadow(false));
			return;
		}
		FontAtlas atlas = font(style, size);
		float w = atlas.width(text);
		float baseline = oy + cy * s + atlas.capHeight / 2f;
		drawRun(atlas, text, ox + rx * s - w, baseline, argb);
	}

	public boolean hudShadow(boolean shadow) {
		if (!hud) {
			return shadow;
		}
		ClientSettings settings = ClientSettings.get();
		if (settings == null || settings.textShadow.is("Per module")) {
			return shadow;
		}
		return settings.textShadow.is("Always");
	}

	public void textShadowed(String text, float x, float cy, Fonts.Style style, float size, int argb, boolean shadow) {
		shadow = hudShadow(shadow);
		if (vanilla) {
			textMid(text, x, cy, style, size, argb, shadow);
			return;
		}
		if (shadow) {
			int a = (argb >>> 24) * 3 / 5;
			float off = Math.max(1f, s * 0.6f) / s;
			textMid(text, x + off, cy + off, style, size, a << 24);
		}
		textMid(text, x, cy, style, size, argb);
	}

	private float drawRun(FontAtlas atlas, String text, float x, float baseline, int argb) {
		text = NameProtect.apply(text);
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return atlas.width(text);
		}
		int c = col(argb);
		float pen = x;
		int by = Math.round(baseline);
		for (int i = 0; i < text.length(); ) {
			int cp = text.codePointAt(i);
			i += Character.charCount(cp);
			FontAtlas.Glyph glyph = atlas.glyph(cp);
			if (glyph.w > 0) {
				Tex tex = atlas.texture();
				int gx = Math.round(pen) + glyph.ox;
				int gy = by + glyph.oy;
				blit(tex, gx, gy, glyph.w, glyph.h, glyph.u, glyph.v, glyph.w, glyph.h, c);
			}
			pen += glyph.advance;
		}
		atlas.texture();
		return pen - x;
	}

	public void item(Object stack, float x, float y, float size, boolean decorations) {
		if (stack == null || alpha <= 0.05f) {
			return;
		}
		ensureTexture(true);
		Compat.bridge.drawItem(stack, ox + x * s, oy + y * s, size * s, decorations);
		Compat.bridge.beginDraw();
		texturing = true;
		Compat.bridge.enableTexture2D();
	}

	public void resourceTexture(String path, int texW, int texH, float u, float v, float x, float y, int uw, int vh, int argb) {
		if (alpha <= 0f || uw <= 0 || vh <= 0) {
			return;
		}
		ensureTexture(true);
		Compat.bridge.drawResourceTexture(path, texW, texH, u, v, uw, vh, ox + x * s, oy + y * s, s, col(argb));
		Compat.bridge.beginDraw();
		texturing = true;
		Compat.bridge.enableTexture2D();
	}

	public void resourceRegion(String path, int texW, int texH, float u, float v, float uw, float vh, float x, float y, float w, float h, int argb) {
		resourceRegion(path, texW, texH, u, v, uw, vh, x, y, w, h, argb, false);
	}

	public void resourceRegion(String path, int texW, int texH, float u, float v, float uw, float vh, float x, float y, float w, float h, int argb, boolean rotate90) {
		if (alpha <= 0f || w <= 0 || h <= 0) {
			return;
		}
		ensureTexture(true);
		Compat.bridge.drawResourceRegion(path, texW, texH, u, v, uw, vh, ox + x * s, oy + y * s, w * s, h * s, col(argb), rotate90);
		Compat.bridge.beginDraw();
		texturing = true;
		Compat.bridge.enableTexture2D();
	}

	public void tabHead(Object entry, float x, float y, float size) {
		if (entry == null || alpha <= 0f) {
			return;
		}
		ensureTexture(true);
		Compat.bridge.drawTabPlayerHead(entry, ox + x * s, oy + y * s, size * s);
		Compat.bridge.beginDraw();
		texturing = true;
		Compat.bridge.enableTexture2D();
	}

	public void roundSides(float x, float y, float w, float h, float r, boolean top, boolean bottom, int argb) {
		if ((argb >>> 24) == 0 || alpha <= 0f) {
			return;
		}
		int x0 = sx(x), y0 = sy(y), x1 = sx(x + w), y1 = sy(y + h);
		int pw = x1 - x0, ph = y1 - y0;
		if (pw <= 0 || ph <= 0) {
			return;
		}
		int sides = (top ? 1 : 0) + (bottom ? 1 : 0);
		int radius = sides == 0 ? 0 : Math.max(0, Math.min(Math.round(r * s), Math.min(pw / 2, ph / sides)));
		int c = col(argb);
		if (radius == 0) {
			fillPx(x0, y0, x1, y1, c);
			return;
		}
		Tex tex = Shapes.get(radius, 0, 0);
		int size = tex.width;
		int midTop = y0, midBottom = y1;
		if (top) {
			blit(tex, x0, y0, radius, radius, 0, 0, radius, radius, c);
			blit(tex, x1 - radius, y0, radius, radius, size - radius, 0, radius, radius, c);
			if (pw > radius * 2) {
				fillPx(x0 + radius, y0, x1 - radius, y0 + radius, c);
			}
			midTop = y0 + radius;
		}
		if (bottom) {
			blit(tex, x0, y1 - radius, radius, radius, 0, size - radius, radius, radius, c);
			blit(tex, x1 - radius, y1 - radius, radius, radius, size - radius, size - radius, radius, radius, c);
			if (pw > radius * 2) {
				fillPx(x0 + radius, y1 - radius, x1 - radius, y1, c);
			}
			midBottom = y1 - radius;
		}
		if (midBottom > midTop) {
			fillPx(x0, midTop, x1, midBottom, c);
		}
	}

	public void knob(float cx, float cy, float r, boolean active, int color) {
		if (alpha <= 0f) {
			return;
		}
		int body = Math.max(2, Math.round(r * 2 * s));
		int edge = Math.max(1, Math.round(Math.max(0.75f, 1f / s) * s));
		int dot = Math.max(1, Math.round(r * (active ? 0.62f : 0.5f) * 2 * s));
		if ((body - dot) % 2 != 0) {
			dot += dot + 1 <= body ? 1 : -1;
		}
		int x0 = Math.round(ox + cx * s - body / 2f);
		int y0 = Math.round(oy + cy * s - body / 2f);
		disc(x0 - edge, y0 - edge, body + edge * 2, 0x24FFFFFF);
		disc(x0, y0, body, 0xFF45423F);
		disc(x0 + (body - dot) / 2, y0 + (body - dot) / 2, dot, color);
	}

	private void disc(int x, int y, int size, int argb) {
		if ((argb >>> 24) == 0 || size <= 0) {
			return;
		}
		blit(Shapes.disc(size), x, y, size, size, 0, 0, size, size, col(argb));
	}

	private static final class Run {
		final String text;
		final int color;
		final boolean bold;
		final boolean strike;
		final boolean underline;

		Run(String text, int color, boolean bold, boolean strike, boolean underline) {
			this.text = text;
			this.color = color;
			this.bold = bold;
			this.strike = strike;
			this.underline = underline;
		}
	}

	private static final int[] LEGACY_COLORS = {
		0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
		0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
		0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
		0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};
	private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
	private static final float SMALL_CAPS_SIZE = 0.8f;

	private static int smallCap(int cp) {
		int i = SMALL_CAPS.indexOf(cp);
		return i >= 0 && cp != 'x' ? 'A' + i : -1;
	}

	private static boolean hasSmallCaps(String text) {
		for (int i = 0; i < text.length(); i++) {
			if (smallCap(text.charAt(i)) >= 0) {
				return true;
			}
		}
		return false;
	}

	private static List<Run> runs(String text, int argb) {
		List<Run> out = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			return out;
		}
		int color = argb;
		boolean bold = false, strike = false, underline = false;
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			if (ch == '§' && i + 1 < text.length()) {
				char code = Character.toLowerCase(text.charAt(i + 1));
				if (sb.length() > 0) {
					out.add(new Run(sb.toString(), color, bold, strike, underline));
					sb.setLength(0);
				}
				int hex = "0123456789abcdef".indexOf(code);
				if (hex >= 0) {
					color = (argb & 0xFF000000) | LEGACY_COLORS[hex];
					bold = false;
					strike = false;
					underline = false;
				} else if (code == 'l') {
					bold = true;
				} else if (code == 'm') {
					strike = true;
				} else if (code == 'n') {
					underline = true;
				} else if (code == 'r') {
					color = argb;
					bold = false;
					strike = false;
					underline = false;
				}
				i++;
				continue;
			}
			sb.append(ch);
		}
		if (sb.length() > 0) {
			out.add(new Run(sb.toString(), color, bold, strike, underline));
		}
		return out;
	}

	private boolean ownFont(String text, Fonts.Style style, float size) {
		FontAtlas atlas = font(style, size);
		for (int i = 0; i < text.length(); ) {
			int cp = text.codePointAt(i);
			i += Character.charCount(cp);
			if (!Character.isWhitespace(cp) && smallCap(cp) < 0 && !atlas.canDisplay(cp)) {
				return false;
			}
		}
		return true;
	}

	private List<String[]> pieces(String text) {
		List<String[]> out = new ArrayList<>();
		if (!hasSmallCaps(text)) {
			out.add(new String[]{text, ""});
			return out;
		}
		StringBuilder normal = new StringBuilder(), small = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			int cap = smallCap(c);
			if (cap < 0 && c >= 'a' && c <= 'z') {
				cap = Character.toUpperCase(c);
			}
			if (cap >= 0) {
				if (normal.length() > 0) {
					out.add(new String[]{normal.toString(), ""});
					normal.setLength(0);
				}
				small.append((char) cap);
			} else {
				if (small.length() > 0) {
					out.add(new String[]{small.toString(), "s"});
					small.setLength(0);
				}
				normal.append(c);
			}
		}
		if (normal.length() > 0) {
			out.add(new String[]{normal.toString(), ""});
		}
		if (small.length() > 0) {
			out.add(new String[]{small.toString(), "s"});
		}
		return out;
	}

	private float ownWidth(String text, Fonts.Style style, float size) {
		float w = 0;
		for (String[] piece : pieces(text)) {
			w += width(piece[0], style, piece[1].isEmpty() ? size : size * SMALL_CAPS_SIZE);
		}
		return w;
	}

	private static String stripFormatting(String text) {
		if (text == null || text.indexOf('§') < 0) {
			return text == null ? "" : text;
		}
		StringBuilder out = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == '§' && i + 1 < text.length()) {
				i++;
				continue;
			}
			out.append(text.charAt(i));
		}
		return out.toString();
	}

	public float styledWidth(String text, Fonts.Style style, float size) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		if (vanilla) {
			return Compat.bridge.vanillaWidth(text, false) * vanillaScale(size) / s;
		}
		float w = 0;
		for (Run run : runs(text, 0xFFFFFFFF)) {
			Fonts.Style fs = run.bold ? Fonts.Style.BOLD : style;
			if (ownFont(run.text, fs, size)) {
				w += ownWidth(run.text, fs, size);
			} else {
				w += Compat.bridge.vanillaWidth(run.text, run.bold) * vanillaScale(size) / s;
			}
		}
		return w;
	}

	public void styledText(String text, float x, float cy, Fonts.Style style, float size, int argb, boolean shadow) {
		if (text == null || text.isEmpty()) {
			return;
		}
		boolean drop = hudShadow(shadow);
		if (vanilla) {
			if ((argb >>> 24) == 0 || alpha <= 0f) {
				return;
			}
			vanillaRun(text, ox + x * s, oy + cy * s - vanillaScale(size) * 3.5f, size, argb, drop);
			return;
		}
		float pen = x;
		for (Run run : runs(text, argb)) {
			Fonts.Style fs = run.bold ? Fonts.Style.BOLD : style;
			String clean = run.text;
			boolean canOwn = ownFont(clean, fs, size);
			float w = canOwn ? ownWidth(clean, fs, size) : Compat.bridge.vanillaWidth(clean, run.bold) * vanillaScale(size) / s;
			if (canOwn) {
				float cap = font(fs, size).capHeight / s;
				float px = pen;
				for (String[] piece : pieces(clean)) {
					boolean small = !piece[1].isEmpty();
					float ps = small ? size * SMALL_CAPS_SIZE : size;
					float pcy = small ? cy + (cap - font(fs, ps).capHeight / s) / 2f : cy;
					textShadowed(piece[0], px, pcy, fs, ps, run.color, drop);
					px += width(piece[0], fs, ps);
				}
				float t = Math.max(1f / s, size / 10f);
				if (run.strike) {
					if (drop) {
						rect(pen + t * 0.7f, cy - t / 2f + t * 0.7f, w, t, ((run.color >>> 24) * 3 / 5) << 24);
					}
					rect(pen, cy - t / 2f, w, t, run.color);
				}
				if (run.underline) {
					float uy = cy + cap / 2f + t * 0.8f;
					rect(pen, uy, w, t, run.color);
				}
			} else if ((argb >>> 24) != 0 && alpha > 0f) {
				float k = vanillaScale(size);
				ensureTexture(true);
				Compat.bridge.drawVanillaString(clean, Math.round(ox + pen * s), Math.round(oy + cy * s - k * 3.5f), k, col(run.color), run.bold, drop);
				Compat.bridge.beginDraw();
				texturing = true;
				Compat.bridge.enableTexture2D();
			}
			pen += w;
		}
	}

	public static float vanillaWidth(String text, float size) {
		return Compat.bridge.vanillaWidth(stripFormatting(text), false) * size / 9f;
	}

	public void scissor(float x, float y, float w, float h) {
		int x0 = sx(x), y0 = sy(y), x1 = sx(x + w), y1 = sy(y + h);
		Compat.bridge.scissor(x0, y0, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
	}

	public void endScissor() {
		Compat.bridge.endScissor();
	}
}
