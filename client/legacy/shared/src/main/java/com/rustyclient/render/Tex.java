package com.rustyclient.render;

import com.rustyclient.platform.Compat;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;

public final class Tex {
	public final int glId;
	public final int width;
	public final int height;
	private final ByteBuffer pixels;

	private Tex(int width, int height, ByteBuffer pixels) {
		this.width = width;
		this.height = height;
		this.pixels = pixels;
		this.glId = GL11.glGenTextures();
		Compat.bridge.bindTexture(glId);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
	}

	public static Tex alpha(String kind, int width, int height, float[] coverage) {
		ByteBuffer buf = BufferUtils.createByteBuffer(width * height * 4);
		for (int i = 0; i < width * height; i++) {
			int a = Math.round(Math.max(0f, Math.min(1f, coverage[i])) * 255f);
			buf.put((byte) 255);
			buf.put((byte) 255);
			buf.put((byte) 255);
			buf.put((byte) a);
		}
		buf.flip();
		return new Tex(width, height, buf);
	}

	public static Tex image(String kind, BufferedImage source) {
		int w = source.getWidth();
		int h = source.getHeight();
		ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
		copyMask(source, buf, 0, 0, w, h, w);
		buf.position(0);
		return new Tex(w, h, buf);
	}

	public static Tex rgba(BufferedImage source) {
		int w = source.getWidth();
		int h = source.getHeight();
		ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
		int[] row = new int[w];
		for (int y = 0; y < h; y++) {
			source.getRGB(0, y, w, 1, row, 0, w);
			for (int i = 0; i < w; i++) {
				int argb = row[i];
				buf.put((byte) ((argb >> 16) & 255));
				buf.put((byte) ((argb >> 8) & 255));
				buf.put((byte) (argb & 255));
				buf.put((byte) ((argb >>> 24) & 255));
			}
		}
		buf.flip();
		return new Tex(w, h, buf);
	}

	public static Tex resource(String path) {
		try (InputStream in = Tex.class.getResourceAsStream(path)) {
			if (in == null) {
				return null;
			}
			BufferedImage img = ImageIO.read(in);
			return img == null ? null : rgba(img);
		} catch (Exception e) {
			return null;
		}
	}

	public static Tex dynamicRgba(int width, int height) {
		ByteBuffer buf = BufferUtils.createByteBuffer(width * height * 4);
		for (int i = 0; i < width * height * 4; i++) {
			buf.put((byte) 0);
		}
		buf.flip();
		return new Tex(width, height, buf);
	}

	public void writeRgba(int[] argbPixels, int width, int height) {
		pixels.clear();
		for (int i = 0; i < width * height; i++) {
			int argb = argbPixels[i];
			pixels.put((byte) ((argb >> 16) & 255));
			pixels.put((byte) ((argb >> 8) & 255));
			pixels.put((byte) (argb & 255));
			pixels.put((byte) ((argb >>> 24) & 255));
		}
		pixels.flip();
		Compat.bridge.bindTexture(glId);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
		GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
	}

	public void write(BufferedImage source, int x, int y, int w, int h) {
		copyMask(source, pixels, x, y, w, h, width);
	}

	public void upload(int y, int h) {
		if (h <= 0) {
			return;
		}
		Compat.bridge.bindTexture(glId);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
		ByteBuffer slice = pixels.duplicate();
		slice.position(y * width * 4);
		slice.limit((y + h) * width * 4);
		GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, y, width, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, slice);
	}

	public void close() {
		GL11.glDeleteTextures(glId);
	}

	private static void copyMask(BufferedImage source, ByteBuffer buf, int x0, int y0, int w, int h, int stride) {
		int[] row = new int[w];
		for (int y = y0; y < y0 + h; y++) {
			source.getRGB(x0, y, w, 1, row, 0, w);
			int pos = (y * stride + x0) * 4;
			for (int i = 0; i < w; i++) {
				int a = row[i] >>> 24;
				buf.put(pos, (byte) 255);
				buf.put(pos + 1, (byte) 255);
				buf.put(pos + 2, (byte) 255);
				buf.put(pos + 3, (byte) a);
				pos += 4;
			}
		}
	}
}
