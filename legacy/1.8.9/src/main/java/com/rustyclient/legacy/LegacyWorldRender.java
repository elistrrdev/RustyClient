package com.rustyclient.legacy;

import com.rustyclient.core.Modules;
import com.rustyclient.core.RustyUsers;
import com.rustyclient.core.Theme;
import com.rustyclient.module.Performance;
import com.rustyclient.module.utility.ItemPreviews;
import com.rustyclient.module.utility.NameProtect;
import com.rustyclient.module.utility.Waypoints;
import com.rustyclient.module.visual.HealthIndicator;
import com.rustyclient.module.visual.Visuals;
import com.rustyclient.render.Draw;
import com.rustyclient.render.FontAtlas;
import com.rustyclient.render.Fonts;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.storage.MapData;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class LegacyWorldRender {
	private static final ResourceLocation ICONS_TEX = new ResourceLocation("textures/gui/icons.png");
	private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
	private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
	private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
	private static final FloatBuffer WIN = BufferUtils.createFloatBuffer(3);
	private static final Map<Waypoints.Point, Boolean> WP_BLOCK_HIDDEN = new HashMap<>();
	private static final Map<Waypoints.Point, Long> WP_BLOCK_CHECK = new HashMap<>();
	private static final List<ProjectedWaypoint> PROJECTED_WAYPOINTS = new ArrayList<>();
	private static final List<ParticleBurst> PARTICLE_BURSTS = new ArrayList<>();

	private static final int[] MC_COLORS = {
		0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
		0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
		0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
		0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private LegacyWorldRender() {
	}

	private static final class ProjectedWaypoint {
		final Waypoints.Point point;
		final double dist;
		final float sx;
		final float sy;
		final boolean covered;

		ProjectedWaypoint(Waypoints.Point point, double dist, float sx, float sy, boolean covered) {
			this.point = point;
			this.dist = dist;
			this.sx = sx;
			this.sy = sy;
			this.covered = covered;
		}
	}

	private static final class ParticleBurst {
		final Entity entity;
		final boolean crit;
		final boolean magic;
		final int mult;
		final int magicMult;
		int ticksLeft;

		ParticleBurst(Entity entity, boolean crit, boolean magic, int mult, int magicMult, int ticksLeft) {
			this.entity = entity;
			this.crit = crit;
			this.magic = magic;
			this.mult = mult;
			this.magicMult = magicMult;
			this.ticksLeft = ticksLeft;
		}
	}

	public static void onAttackEntity(Entity target) {
		Visuals.Particles p = Visuals.Particles.active();
		if (p == null || target == null) {
			return;
		}
		if (target instanceof EntityPlayer) {
			if (!p.onPlayers.on()) {
				return;
			}
		} else if (target instanceof EntityLivingBase && !(target instanceof EntityArmorStand)) {
			if (!p.onMobs.on()) {
				return;
			}
		} else {
			return;
		}
		if (!p.alwaysCrits.on() && !p.alwaysSharpness.on()) {
			return;
		}
		synchronized (PARTICLE_BURSTS) {
			PARTICLE_BURSTS.add(new ParticleBurst(target, p.alwaysCrits.on(), p.alwaysSharpness.on(), p.multiplier.i(), p.magicMultiplier.i(), p.duration.i()));
		}
	}

	public static void tickParticleBursts() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null) {
			synchronized (PARTICLE_BURSTS) {
				PARTICLE_BURSTS.clear();
			}
			return;
		}
		synchronized (PARTICLE_BURSTS) {
			Iterator<ParticleBurst> it = PARTICLE_BURSTS.iterator();
			while (it.hasNext()) {
				ParticleBurst b = it.next();
				if (b.ticksLeft <= 0 || b.entity.isDead) {
					it.remove();
					continue;
				}
				if (b.crit) {
					for (int i = 0; i < b.mult; i++) {
						mc.theWorld.spawnParticle(EnumParticleTypes.CRIT,
							b.entity.posX + (Math.random() - 0.5) * b.entity.width,
							b.entity.posY + Math.random() * b.entity.height,
							b.entity.posZ + (Math.random() - 0.5) * b.entity.width,
							(Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4);
					}
				}
				if (b.magic) {
					for (int i = 0; i < b.magicMult; i++) {
						mc.theWorld.spawnParticle(EnumParticleTypes.CRIT_MAGIC,
							b.entity.posX + (Math.random() - 0.5) * b.entity.width,
							b.entity.posY + Math.random() * b.entity.height,
							b.entity.posZ + (Math.random() - 0.5) * b.entity.width,
							(Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4);
					}
				}
				b.ticksLeft--;
			}
		}
	}

	public static boolean hideEntity(Entity entity) {
		Performance p = Performance.get();
		Minecraft mc = Minecraft.getMinecraft();
		Entity view = mc.getRenderViewEntity();
		if (p == null || entity == null || mc.thePlayer == null || entity == view || entity == mc.thePlayer) {
			return false;
		}
		int max;
		if (entity instanceof EntityPlayer) {
			max = p.players.i();
		} else if (entity instanceof EntityArmorStand) {
			max = p.armorStands.i();
		} else if (entity instanceof EntityLiving) {
			max = p.mobs.i();
		} else if (entity instanceof EntityItem) {
			max = p.items.i();
		} else if (entity instanceof EntityHanging) {
			max = p.frames.i();
		} else {
			max = p.others.i();
		}
		if (max >= Performance.FAR) {
			return false;
		}
		if (view == null) {
			view = mc.thePlayer;
		}
		double dx = entity.posX - view.posX;
		double dy = entity.posY - view.posY;
		double dz = entity.posZ - view.posZ;
		return dx * dx + dy * dy + dz * dz > (double) max * max;
	}

	public static boolean hideBlockEntity(TileEntity te) {
		Performance p = Performance.get();
		Minecraft mc = Minecraft.getMinecraft();
		if (p == null || te == null || mc.thePlayer == null) {
			return false;
		}
		int max = p.blockEntities.i();
		if (max >= Performance.FAR) {
			return false;
		}
		Entity view = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.thePlayer;
		double dx = (te.getPos().getX() + 0.5) - view.posX;
		double dy = (te.getPos().getY() + 0.5) - view.posY;
		double dz = (te.getPos().getZ() + 0.5) - view.posZ;
		return dx * dx + dy * dy + dz * dz > (double) max * max;
	}

	public static boolean hideParticle(int particleID) {
		EnumParticleTypes type = EnumParticleTypes.getParticleFromId(particleID);
		if (type == null) {
			return false;
		}
		Performance p = Performance.get();
		Visuals.Particles vp = Visuals.Particles.active();
		if (p != null) {
			if (!p.explosions.on() && (type == EnumParticleTypes.EXPLOSION_NORMAL || type == EnumParticleTypes.EXPLOSION_LARGE || type == EnumParticleTypes.EXPLOSION_HUGE)) {
				return true;
			}
			if (!p.potions.on() && (type == EnumParticleTypes.SPELL_MOB || type == EnumParticleTypes.SPELL_MOB_AMBIENT || type == EnumParticleTypes.SPELL || type == EnumParticleTypes.SPELL_INSTANT || type == EnumParticleTypes.SPELL_WITCH)) {
				return true;
			}
			if (!p.rain.on() && (type == EnumParticleTypes.WATER_SPLASH || type == EnumParticleTypes.WATER_WAKE || type == EnumParticleTypes.WATER_DROP)) {
				return true;
			}
			if (!p.drips.on() && (type == EnumParticleTypes.DRIP_WATER || type == EnumParticleTypes.DRIP_LAVA)) {
				return true;
			}
			if (!p.fireworks.on() && type == EnumParticleTypes.FIREWORKS_SPARK) {
				return true;
			}
		}
		if (vp != null) {
			if (!vp.hearts.on() && type == EnumParticleTypes.HEART) {
				return true;
			}
			if (!vp.angry.on() && type == EnumParticleTypes.VILLAGER_ANGRY) {
				return true;
			}
		}
		return false;
	}

	public static void renderWorldLast(float partialTicks) {
		Waypoints wp = Modules.get(Waypoints.class);
		if (wp == null || !wp.enabled()) {
			PROJECTED_WAYPOINTS.clear();
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.theWorld == null) {
			PROJECTED_WAYPOINTS.clear();
			return;
		}
		wp.load();
		String here = wp.world();
		List<Waypoints.Point> active = new ArrayList<>();
		for (Waypoints.Point p : wp.points()) {
			if (p.visible && p.world.equals(here)) {
				active.add(p);
			}
		}
		if (active.isEmpty()) {
			PROJECTED_WAYPOINTS.clear();
			return;
		}

		RenderManager rm = mc.getRenderManager();
		double camX = rm.viewerPosX;
		double camY = rm.viewerPosY;
		double camZ = rm.viewerPosZ;

		if (wp.beam.on()) {
			drawWaypointBeams(wp, active, camX, camY, camZ);
		}

		PROJECTED_WAYPOINTS.clear();
		if (!wp.labels.on()) {
			return;
		}

		MODELVIEW.clear();
		PROJECTION.clear();
		VIEWPORT.clear();
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
		GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
		GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);

		long now = System.nanoTime();
		Vec3 eye = new Vec3(camX, camY + mc.thePlayer.getEyeHeight(), camZ);
		boolean checkEntities = !wp.overPlayers.on() || !wp.overHostile.on() || !wp.overFriendly.on() || !wp.overOther.on();

		for (Waypoints.Point p : active) {
			double dx = p.x - camX;
			double dy = p.y + 1.6 - camY;
			double dz = p.z - camZ;
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (dist > wp.maxDistance.v()) {
				continue;
			}
			WIN.clear();
			if (!GLU.gluProject((float) dx, (float) dy, (float) dz, MODELVIEW, PROJECTION, VIEWPORT, WIN)) {
				continue;
			}
			float wz = WIN.get(2);
			if (wz <= 0f || wz >= 1f) {
				continue;
			}
			float sx = WIN.get(0);
			float sy = mc.displayHeight - WIN.get(1);
			if (sx < -120 || sx > mc.displayWidth + 120 || sy < -80 || sy > mc.displayHeight + 80) {
				continue;
			}
			boolean covered = false;
			if (!wp.overBlocks.on()) {
				Long lastCheck = WP_BLOCK_CHECK.get(p);
				if (lastCheck == null || now - lastCheck > 100_000_000L) {
					WP_BLOCK_CHECK.put(p, now);
					Vec3 to = new Vec3(p.x, p.y + 1.6, p.z);
					MovingObjectPosition mop = mc.theWorld.rayTraceBlocks(eye, to, false, true, false);
					boolean hit = mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
					WP_BLOCK_HIDDEN.put(p, hit);
				}
				Boolean b = WP_BLOCK_HIDDEN.get(p);
				covered = b != null && b;
			}
			if (!covered && checkEntities) {
				covered = coveredByEntity(wp, mc, camX, camY, camZ, dist, sx, sy, eye);
			}
			PROJECTED_WAYPOINTS.add(new ProjectedWaypoint(p, dist, sx, sy, covered));
		}
	}

	private static boolean coveredByEntity(Waypoints wp, Minecraft mc, double camX, double camY, double camZ, double dist, float px, float py, Vec3 eye) {
		double pad = 28.0;
		Entity view = mc.getRenderViewEntity();
		for (Entity e : mc.theWorld.loadedEntityList) {
			if (e == mc.thePlayer || e == view || e.isInvisibleToPlayer(mc.thePlayer) || hideEntity(e)) {
				continue;
			}
			boolean over;
			if (e instanceof EntityPlayer) {
				over = wp.overPlayers.on();
			} else if (e instanceof IMob) {
				over = wp.overHostile.on();
			} else if (e instanceof EntityLiving) {
				over = wp.overFriendly.on();
			} else {
				over = wp.overOther.on();
			}
			if (over) {
				continue;
			}
			AxisAlignedBB bb = e.getEntityBoundingBox();
			if (bb == null) {
				continue;
			}
			double ex = e.posX - camX;
			double ey = (bb.minY + bb.maxY) * 0.5 - camY;
			double ez = e.posZ - camZ;
			if (ex * ex + ey * ey + ez * ez >= dist * dist) {
				continue;
			}
			float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
			boolean behind = false;
			for (int i = 0; i < 8; i++) {
				float cx = (float) (((i & 1) == 0 ? bb.minX : bb.maxX) - camX);
				float cy = (float) (((i & 2) == 0 ? bb.minY : bb.maxY) - camY);
				float cz = (float) (((i & 4) == 0 ? bb.minZ : bb.maxZ) - camZ);
				WIN.clear();
				if (!GLU.gluProject(cx, cy, cz, MODELVIEW, PROJECTION, VIEWPORT, WIN) || WIN.get(2) <= 0f || WIN.get(2) >= 1f) {
					behind = true;
					break;
				}
				float x = WIN.get(0);
				float y = mc.displayHeight - WIN.get(1);
				minX = Math.min(minX, x);
				maxX = Math.max(maxX, x);
				minY = Math.min(minY, y);
				maxY = Math.max(maxY, y);
			}
			if (!behind && maxX > px - pad && minX < px + pad && maxY > py - 14 && minY < py + 14) {
				Vec3 target = new Vec3(e.posX, (bb.minY + bb.maxY) * 0.5, e.posZ);
				MovingObjectPosition mop = mc.theWorld.rayTraceBlocks(eye, target, false, true, false);
				if (mop == null || mop.typeOfHit == MovingObjectPosition.MovingObjectType.MISS) {
					return true;
				}
			}
		}
		return false;
	}

	private static void drawWaypointBeams(Waypoints wp, List<Waypoints.Point> list, double camX, double camY, double camZ) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.depthMask(false);

		float half = wp.beamWidth.f() / 2f;
		int coreAlpha = Math.round(wp.beamOpacity.f() * 255);
		int glowAlpha = Math.round(wp.beamOpacity.f() * 90);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for (Waypoints.Point point : list) {
			float x = (float) (point.x - camX);
			float y = (float) (point.y - camY);
			float z = (float) (point.z - camZ);
			double dist = Math.sqrt(x * x + y * y + z * z);
			if (dist > wp.maxDistance.v()) {
				continue;
			}
			float k = wp.fade.on() ? wp.closeness(Math.sqrt(x * x + z * z)) : 1f;
			if (k <= 0f) {
				continue;
			}
			float top = y + 384f;
			drawColumn(wr, x, y, z, top, half, Theme.withAlpha(point.color, Math.round(coreAlpha * k)));
			drawColumn(wr, x, y, z, top, half * 2.2f, Theme.withAlpha(point.color, Math.round(glowAlpha * k)));
		}
		tess.draw();

		GlStateManager.depthMask(true);
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.popMatrix();
	}

	private static void drawColumn(WorldRenderer wr, float cx, float y0, float cz, float y1, float r, int argb) {
		float x0 = cx - r, x1 = cx + r, z0 = cz - r, z1 = cz + r;
		int rd = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255, a = (argb >>> 24) & 255;
		addFace(wr, x0, z0, x1, z0, y0, y1, rd, g, b, a);
		addFace(wr, x1, z0, x1, z1, y0, y1, rd, g, b, a);
		addFace(wr, x1, z1, x0, z1, y0, y1, rd, g, b, a);
		addFace(wr, x0, z1, x0, z0, y0, y1, rd, g, b, a);
	}

	private static void addFace(WorldRenderer wr, float ax, float az, float bx, float bz, float y0, float y1, int r, int g, int b, int a) {
		wr.pos(ax, y0, az).color(r, g, b, a).endVertex();
		wr.pos(bx, y0, bz).color(r, g, b, a).endVertex();
		wr.pos(bx, y1, bz).color(r, g, b, a).endVertex();
		wr.pos(ax, y1, az).color(r, g, b, a).endVertex();
	}

	public static void drawWaypointLabels() {
		Waypoints wp = Modules.get(Waypoints.class);
		if (wp == null || !wp.enabled() || !wp.labels.on() || PROJECTED_WAYPOINTS.isEmpty()) {
			return;
		}
		float dt = wp.stepDt();
		Draw d = new Draw(Draw.guiScale());
		try {
			for (ProjectedWaypoint pw : PROJECTED_WAYPOINTS) {
				float k = wp.fade.on() ? wp.closeness(pw.dist) : 1f;
				if (k <= 0f) {
					continue;
				}
				float shown = wp.stepCover(pw.point, pw.covered, dt);
				if (shown <= 0f) {
					continue;
				}
				wp.drawLabel(d, pw.point, pw.dist, pw.sx / d.s, pw.sy / d.s, k * shown);
			}
		} finally {
			d.end();
		}
	}

	public static boolean drawBlockOverlay(MovingObjectPosition target, float partialTicks) {
		Visuals.BlockOverlay overlay = Modules.get(Visuals.BlockOverlay.class);
		if (overlay == null || !overlay.enabled() || target == null || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
			return false;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null) {
			return false;
		}
		Block block = mc.theWorld.getBlockState(target.getBlockPos()).getBlock();
		if (block == null || block.getMaterial() == Material.air) {
			return false;
		}
		block.setBlockBoundsBasedOnState(mc.theWorld, target.getBlockPos());
		AxisAlignedBB bb = block.getSelectedBoundingBox(mc.theWorld, target.getBlockPos());
		if (bb == null) {
			return false;
		}
		Entity view = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.thePlayer;
		double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * partialTicks;
		double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * partialTicks;
		double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partialTicks;
		AxisAlignedBB b = bb.expand(0.002, 0.002, 0.002).offset(-vx, -vy, -vz);

		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableAlpha();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.depthMask(false);

		if (overlay.fill.on()) {
			int c = overlay.fill();
			float a = ((c >>> 24) & 255) / 255f;
			float r = ((c >> 16) & 255) / 255f;
			float g = ((c >> 8) & 255) / 255f;
			float bl = (c & 255) / 255f;
			GlStateManager.disableCull();
			GlStateManager.color(r, g, bl, a);
			drawFilledBox(b);
			GlStateManager.enableCull();
		}
		if (overlay.outline.on()) {
			int c = overlay.outline();
			float a = ((c >>> 24) & 255) / 255f;
			float r = ((c >> 16) & 255) / 255f;
			float g = ((c >> 8) & 255) / 255f;
			float bl = (c & 255) / 255f;
			GL11.glEnable(GL11.GL_LINE_SMOOTH);
			GL11.glLineWidth(Math.max(0.5f, overlay.width.f()));
			GlStateManager.color(r, g, bl, a);
			drawOutlinedBox(b);
			GL11.glLineWidth(1f);
			GL11.glDisable(GL11.GL_LINE_SMOOTH);
		}

		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.depthMask(true);
		GlStateManager.enableTexture2D();
		GlStateManager.enableAlpha();
		GlStateManager.disableBlend();
		GlStateManager.popMatrix();
		return true;
	}

	private static void drawFilledBox(AxisAlignedBB b) {
		double x0 = b.minX, y0 = b.minY, z0 = b.minZ, x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glVertex3d(x0, y0, z0); GL11.glVertex3d(x1, y0, z0); GL11.glVertex3d(x1, y0, z1); GL11.glVertex3d(x0, y0, z1);
		GL11.glVertex3d(x0, y1, z0); GL11.glVertex3d(x0, y1, z1); GL11.glVertex3d(x1, y1, z1); GL11.glVertex3d(x1, y1, z0);
		GL11.glVertex3d(x0, y0, z0); GL11.glVertex3d(x0, y1, z0); GL11.glVertex3d(x1, y1, z0); GL11.glVertex3d(x1, y0, z0);
		GL11.glVertex3d(x0, y0, z1); GL11.glVertex3d(x1, y0, z1); GL11.glVertex3d(x1, y1, z1); GL11.glVertex3d(x0, y1, z1);
		GL11.glVertex3d(x0, y0, z0); GL11.glVertex3d(x0, y0, z1); GL11.glVertex3d(x0, y1, z1); GL11.glVertex3d(x0, y1, z0);
		GL11.glVertex3d(x1, y0, z0); GL11.glVertex3d(x1, y1, z0); GL11.glVertex3d(x1, y1, z1); GL11.glVertex3d(x1, y0, z1);
		GL11.glEnd();
	}

	private static void drawOutlinedBox(AxisAlignedBB b) {
		double x0 = b.minX, y0 = b.minY, z0 = b.minZ, x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;
		GL11.glBegin(GL11.GL_LINES);
		GL11.glVertex3d(x0, y0, z0); GL11.glVertex3d(x1, y0, z0);
		GL11.glVertex3d(x1, y0, z0); GL11.glVertex3d(x1, y0, z1);
		GL11.glVertex3d(x1, y0, z1); GL11.glVertex3d(x0, y0, z1);
		GL11.glVertex3d(x0, y0, z1); GL11.glVertex3d(x0, y0, z0);

		GL11.glVertex3d(x0, y1, z0); GL11.glVertex3d(x1, y1, z0);
		GL11.glVertex3d(x1, y1, z0); GL11.glVertex3d(x1, y1, z1);
		GL11.glVertex3d(x1, y1, z1); GL11.glVertex3d(x0, y1, z1);
		GL11.glVertex3d(x0, y1, z1); GL11.glVertex3d(x0, y1, z0);

		GL11.glVertex3d(x0, y0, z0); GL11.glVertex3d(x0, y1, z0);
		GL11.glVertex3d(x1, y0, z0); GL11.glVertex3d(x1, y1, z0);
		GL11.glVertex3d(x1, y0, z1); GL11.glVertex3d(x1, y1, z1);
		GL11.glVertex3d(x0, y0, z1); GL11.glVertex3d(x0, y1, z1);
		GL11.glEnd();
	}

	public static float nametagLift(EntityLivingBase entity, boolean hasNameTag) {
		HealthIndicator h = HealthIndicator.active();
		if (h == null || !h.position.is("Below name") || !hasNameTag || !shouldShowHealth(h, entity)) {
			return 0f;
		}
		int maxHealth = (int) Math.ceil(entity.getMaxHealth());
		int extra = h.absorption.on() ? (int) Math.ceil(entity.getAbsorptionAmount()) : 0;
		int total = (int) Math.ceil(maxHealth / 2f) + (int) Math.ceil(extra / 2f);
		if (total <= 0) {
			return 0f;
		}
		int row = h.stacking.on() ? h.perRow.i() : total;
		int rows = (total + row - 1) / row;
		int rowOffset = Math.max(10 - (rows - 2), 3);
		float height = (9f + (rows - 1) * rowOffset) * h.scale.f();
		return (height + 3f + Math.max(0f, h.offset.f())) * 0.025f;
	}

	public static void drawHealthAbove(EntityLivingBase entity, double x, double y, double z, boolean hasNameTag) {
		HealthIndicator h = HealthIndicator.active();
		if (h == null || !shouldShowHealth(h, entity)) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		int healthRed = (int) Math.ceil(entity.getHealth());
		int maxHealth = (int) Math.ceil(entity.getMaxHealth());
		int healthYellow = h.absorption.on() ? (int) Math.ceil(entity.getAbsorptionAmount()) : 0;
		int heartsRed = (int) Math.ceil(healthRed / 2f);
		boolean lastRedHalf = (healthRed & 1) == 1;
		int heartsNormal = (int) Math.ceil(maxHealth / 2f);
		int heartsYellow = (int) Math.ceil(healthYellow / 2f);
		boolean lastYellowHalf = (healthYellow & 1) == 1;
		int total = heartsNormal + heartsYellow;
		if (total <= 0) {
			return;
		}
		int row = h.stacking.on() ? h.perRow.i() : total;
		int rows = (total + row - 1) / row;
		int rowOffset = Math.max(10 - (rows - 2), 3);
		int pixels = Math.min(total, row) * 8 + 1;
		float startX = -pixels / 2f;
		float bottom = (!hasNameTag || h.position.is("Below name")) ? 8f : -2f;
		bottom -= h.offset.f();

		int uOffset = 0;
		if (h.effects.on()) {
			if (entity.isPotionActive(Potion.wither)) {
				uOffset = 72;
			} else if (entity.isPotionActive(Potion.poison)) {
				uOffset = 36;
			}
		}
		boolean hardcore = "Hardcore".equals(h.style.get()) || ("Follow world".equals(h.style.get()) && mc.theWorld != null && mc.theWorld.getWorldInfo().isHardcoreModeEnabled());
		int vRow = hardcore ? 45 : 0;
		int containerU = 16;

		RenderManager rm = mc.getRenderManager();
		float k = 0.016666668f * 1.6f * h.scale.f();
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y + entity.height + 0.5f, (float) z);
		GL11.glNormal3f(0f, 1f, 0f);
		GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
		GlStateManager.rotate(rm.playerViewX, 1f, 0f, 0f);
		GlStateManager.scale(-k, -k, k);
		GlStateManager.disableLighting();
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.depthMask(true);
		GlStateManager.color(1f, 1f, 1f, 1f);
		mc.getTextureManager().bindTexture(ICONS_TEX);

		float base = bottom / h.scale.f();
		boolean showEmpty = h.empty.on();
		for (int heart = 0; heart < total; heart++) {
			float hx = startX + (heart % row) * 8;
			float hy = base - (heart / row) * rowOffset - 9f;
			int fillU = heartFillU(heart, heartsRed, lastRedHalf, heartsNormal, total, lastYellowHalf, uOffset);
			if (showEmpty || fillU >= 0) {
				drawIconQuad(hx, hy, containerU, vRow, 0.01f);
			}
			if (fillU >= 0) {
				drawIconQuad(hx, hy, fillU, vRow, 0f);
			}
		}

		GlStateManager.enableLighting();
		GlStateManager.disableBlend();
		GlStateManager.popMatrix();
	}

	private static int heartFillU(int heart, int heartsRed, boolean lastRedHalf, int heartsNormal, int total, boolean lastYellowHalf, int offset) {
		if (heart < heartsRed) {
			return 52 + offset + ((heart == heartsRed - 1 && lastRedHalf) ? 9 : 0);
		}
		if (heart >= heartsNormal) {
			return 160 + ((heart == total - 1 && lastYellowHalf) ? 9 : 0);
		}
		return -1;
	}

	private static void drawIconQuad(float x, float y, int u, int v, float z) {
		float u0 = u / 256f, v0 = v / 256f, u1 = (u + 9) / 256f, v1 = (v + 9) / 256f;
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2f(u0, v0); GL11.glVertex3f(x, y, z);
		GL11.glTexCoord2f(u0, v1); GL11.glVertex3f(x, y + 9f, z);
		GL11.glTexCoord2f(u1, v1); GL11.glVertex3f(x + 9f, y + 9f, z);
		GL11.glTexCoord2f(u1, v0); GL11.glVertex3f(x + 9f, y, z);
		GL11.glEnd();
	}

	private static boolean shouldShowHealth(HealthIndicator h, EntityLivingBase entity) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) {
			return false;
		}
		if (entity == mc.thePlayer) {
			if (!h.self.on()) {
				return false;
			}
		} else if (entity instanceof EntityPlayer) {
			if (!h.players.on()) {
				return false;
			}
		} else if (!h.mobs.on()) {
			return false;
		}
		if (entity != mc.thePlayer && entity.isInvisibleToPlayer(mc.thePlayer)) {
			return false;
		}
		Entity view = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.thePlayer;
		double dSq = entity.getDistanceSqToEntity(view);
		double max = h.distance.v();
		if (dSq > max * max) {
			return false;
		}
		if (h.hideFull.on() && entity.getHealth() >= entity.getMaxHealth() && (!h.absorption.on() || entity.getAbsorptionAmount() <= 0f)) {
			return false;
		}
		return true;
	}

	public static void drawTooltipPreview(ItemStack stack, int tipX, int tipY, int tipW, int tipH, FontRenderer fr) {
		ItemPreviews mod = ItemPreviews.active();
		if (mod == null || stack == null) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (stack.getItem() instanceof ItemMap && mod.maps.on()) {
			int size = mod.mapSize.i();
			int px = tipX;
			int py = tipY + tipH + 4;
			GlStateManager.pushMatrix();
			GlStateManager.translate(0f, 0f, 400f);
			GlStateManager.disableDepth();
			if (mod.mapFrame.on()) {
				Gui.drawRect(px, py, px + size + 4, py + size + 4, 0xFF5B4632);
				Gui.drawRect(px + 1, py + 1, px + size + 3, py + size + 3, 0xFFD7C69E);
			}
			MapData data = mc.theWorld == null ? null : ((ItemMap) stack.getItem()).getMapData(stack, mc.theWorld);
			if (data == null) {
				String text = "Map not loaded yet";
				fr.drawString(text, px + 2 + (size - fr.getStringWidth(text)) / 2, py + 2 + size / 2 - 4, 0xFF5B4632);
			} else {
				GlStateManager.pushMatrix();
				GlStateManager.translate(px + 2, py + 2, 1f);
				GlStateManager.scale(size / 128f, size / 128f, 1f);
				mc.entityRenderer.getMapItemRenderer().renderMap(data, false);
				GlStateManager.popMatrix();
			}
			GlStateManager.enableDepth();
			GlStateManager.popMatrix();
			return;
		}
		if (!mod.containers.on()) {
			return;
		}
		NBTTagList list = findContainerNbt(stack);
		if (list == null) {
			return;
		}
		ItemStack[] items = new ItemStack[27];
		int last = -1;
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound tag = list.getCompoundTagAt(i);
			int slot = tag.getByte("Slot") & 255;
			ItemStack entry = ItemStack.loadItemStackFromNBT(tag);
			if (entry == null || slot >= 27) {
				continue;
			}
			items[slot] = entry;
			last = Math.max(last, slot);
		}
		if (last < 0 && mod.hideEmpty.on()) {
			return;
		}
		List<ItemStack> display = new ArrayList<>();
		int cols;
		int rows;
		boolean compact = mod.compact.on();
		if (compact) {
			for (ItemStack it : items) {
				if (it == null) {
					continue;
				}
				boolean merged = false;
				for (ItemStack cur : display) {
					if (cur.isItemEqual(it) && ItemStack.areItemStackTagsEqual(cur, it)) {
						cur.stackSize += it.stackSize;
						merged = true;
						break;
					}
				}
				if (!merged) {
					display.add(it.copy());
				}
			}
			Collections.sort(display, (a, b) -> Integer.compare(b.stackSize, a.stackSize));
			cols = Math.max(1, Math.min(9, display.size()));
			rows = Math.max(1, (display.size() + 8) / 9);
		} else {
			cols = 9;
			rows = Math.max(1, (last + 9) / 9);
			for (int i = 0; i < rows * 9; i++) {
				display.add(i < items.length ? items[i] : null);
			}
		}
		int slotPx = 18;
		int w = cols * slotPx + 4;
		int h = rows * slotPx + 4;
		int px = tipX;
		int py = tipY + tipH + 4;
		boolean boxes = !compact && mod.slots.is("Boxes");
		RenderItem itemRenderer = mc.getRenderItem();
		GlStateManager.pushMatrix();
		GlStateManager.translate(0f, 0f, 400f);
		GlStateManager.disableDepth();
		Gui.drawRect(px, py, px + w, py + h, mod.background.argb());
		for (int i = 0; i < display.size(); i++) {
			int sx = px + 2 + (i % cols) * slotPx;
			int sy = py + 2 + (i / cols) * slotPx;
			if (boxes) {
				Gui.drawRect(sx + 1, sy + 1, sx + slotPx - 1, sy + slotPx - 1, mod.slotColor.argb());
			}
			ItemStack entry = display.get(i);
			if (entry == null) {
				continue;
			}
			GlStateManager.enableDepth();
			RenderHelper.enableGUIStandardItemLighting();
			itemRenderer.zLevel = 420f;
			itemRenderer.renderItemAndEffectIntoGUI(entry, sx + 1, sy + 1);
			String count = compact && entry.stackSize > entry.getMaxStackSize()
				? (entry.stackSize >= 10000 ? (entry.stackSize / 1000) + "k" : String.valueOf(entry.stackSize))
				: null;
			itemRenderer.renderItemOverlayIntoGUI(fr, entry, sx + 1, sy + 1, count);
			itemRenderer.zLevel = 0f;
			RenderHelper.disableStandardItemLighting();
			GlStateManager.disableDepth();
		}
		GlStateManager.enableDepth();
		GlStateManager.popMatrix();
	}

	private static NBTTagList findContainerNbt(ItemStack stack) {
		if (!stack.hasTagCompound()) {
			return null;
		}
		NBTTagCompound root = stack.getTagCompound();
		int type = LegacyAccessors.nbtCompoundType();
		if (root.hasKey("BlockEntityTag", type)) {
			NBTTagCompound be = root.getCompoundTag("BlockEntityTag");
			if (be.hasKey("Items", 9)) {
				return be.getTagList("Items", type);
			}
		}
		if (root.hasKey("Items", 9)) {
			return root.getTagList("Items", type);
		}
		if (root.hasKey("Inventory", 9)) {
			return root.getTagList("Inventory", type);
		}
		return null;
	}

	public static String applyNametagText(Entity entity, String vanilla) {
		return NameProtect.apply(vanilla);
	}

	public static boolean isRustyNametag(Entity entity) {
		if (!(entity instanceof EntityPlayer)) {
			return false;
		}
		EntityPlayer player = (EntityPlayer) entity;
		int flags = player.getDataWatcher().getWatchableObjectByte(10) & 0xFF;
		boolean mark = (flags & RustyUsers.MARK) != 0;
		RustyUsers.setRemote(player.getUniqueID(), mark);
		return mark || RustyUsers.uses(player.getUniqueID());
	}

	public static float billboardWidth(Fonts.Style style, String text) {
		if (text == null || text.isEmpty()) {
			return 0f;
		}
		FontAtlas atlas = Fonts.atlas(style, 18);
		float w = 0f;
		for (int i = 0; i < text.length(); ) {
			char ch = text.charAt(i);
			if (ch == '\u00a7' && i + 1 < text.length()) {
				i += 2;
				continue;
			}
			int cp = text.codePointAt(i);
			w += atlas.glyph(cp).advance * 0.5f;
			i += Character.charCount(cp);
		}
		return w;
	}

	public static void drawBillboardText(Fonts.Style style, String text, float x, float baselineY, int argb, boolean shadow) {
		if (text == null || text.isEmpty()) {
			return;
		}
		FontAtlas atlas = Fonts.atlas(style, 18);
		if (shadow) {
			drawBillboardPass(atlas, text, x + 0.5f, baselineY + 0.5f, argb, true);
		}
		drawBillboardPass(atlas, text, x, baselineY, argb, false);
	}

	private static void drawBillboardPass(FontAtlas atlas, String text, float x, float baselineY, int argb, boolean dark) {
		int cur = argb & 0xFFFFFF;
		int alpha = (argb >>> 24) & 255;
		float inv = 1f / atlas.size();
		float cx = x;
		GlStateManager.bindTexture(atlas.texture().glId);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
		GL11.glBegin(GL11.GL_QUADS);
		for (int i = 0; i < text.length(); ) {
			char ch = text.charAt(i);
			if (ch == '\u00a7' && i + 1 < text.length()) {
				char code = Character.toLowerCase(text.charAt(i + 1));
				int idx = "0123456789abcdef".indexOf(code);
				if (idx >= 0) {
					cur = MC_COLORS[idx];
				} else if (code == 'r') {
					cur = argb & 0xFFFFFF;
				}
				i += 2;
				continue;
			}
			int cp = text.codePointAt(i);
			FontAtlas.Glyph g = atlas.glyph(cp);
			if (g.w > 0 && g.h > 0) {
				int col = dark ? ((cur & 0xFCFCFC) >> 2) : cur;
				GlStateManager.color(((col >> 16) & 255) / 255f, ((col >> 8) & 255) / 255f, (col & 255) / 255f, alpha / 255f);
				float gx = cx + g.ox * 0.5f;
				float gy = baselineY + g.oy * 0.5f;
				float gw = g.w * 0.5f;
				float gh = g.h * 0.5f;
				float u0 = g.u * inv, v0 = g.v * inv, u1 = (g.u + g.w) * inv, v1 = (g.v + g.h) * inv;
				GL11.glTexCoord2f(u0, v0); GL11.glVertex3f(gx, gy, 0f);
				GL11.glTexCoord2f(u0, v1); GL11.glVertex3f(gx, gy + gh, 0f);
				GL11.glTexCoord2f(u1, v1); GL11.glVertex3f(gx + gw, gy + gh, 0f);
				GL11.glTexCoord2f(u1, v0); GL11.glVertex3f(gx + gw, gy, 0f);
			}
			cx += g.advance * 0.5f;
			i += Character.charCount(cp);
		}
		GL11.glEnd();
		GlStateManager.color(1f, 1f, 1f, 1f);
	}
}
