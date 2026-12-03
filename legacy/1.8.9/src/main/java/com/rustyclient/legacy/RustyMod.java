package com.rustyclient.legacy;

import com.rustyclient.RustyClient;
import com.rustyclient.core.Combat;
import com.rustyclient.core.Modules;
import com.rustyclient.module.hud.Saturation;
import com.rustyclient.module.hud.Tablist;
import com.rustyclient.module.hud.VanillaHuds;
import com.rustyclient.module.utility.Utilities;
import com.rustyclient.module.visual.Visuals;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemFood;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

@Mod(modid = "rustyclient", name = "Rusty Client", version = "1.0.5", clientSideOnly = true)
public class RustyMod {
	private boolean wasInWorld;

	@Mod.EventHandler
	public void onInit(FMLInitializationEvent event) {
		RustyClient.init(new LegacyBridgeImpl(), new LegacyGameImpl());
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			Utilities.HotbarLock lock = Modules.get(Utilities.HotbarLock.class);
			if (lock != null && lock.enabled()) {
				lock.beforeInput();
			}
			LegacyGameImpl.trackSprintSneak();
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		boolean inWorld = mc.thePlayer != null && mc.theWorld != null;
		if (!inWorld && wasInWorld) {
			Visuals.Freelook look = Visuals.Freelook.look();
			if (look != null) {
				look.stop();
			}
		}
		wasInWorld = inWorld;
		LegacyWorldRender.tickParticleBursts();
	}

	@SubscribeEvent
	public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
		if (event.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS) {
			Visuals.Crosshair ch = Modules.get(Visuals.Crosshair.class);
			if (ch != null && ch.enabled()) {
				event.setCanceled(true);
				if (ch.shouldDraw() && !Minecraft.getMinecraft().gameSettings.showDebugInfo) {
					com.rustyclient.render.Draw d = new com.rustyclient.render.Draw(com.rustyclient.render.Draw.guiScale());
					try {
						ch.draw(d, com.rustyclient.render.Draw.windowWidth() / 2f / d.s, com.rustyclient.render.Draw.windowHeight() / 2f / d.s);
					} finally {
						d.end();
					}
				}
			}
		} else if (event.type == RenderGameOverlayEvent.ElementType.BOSSHEALTH) {
			if (Modules.on(VanillaHuds.BossBar.class)) {
				event.setCanceled(true);
			}
		} else if (event.type == RenderGameOverlayEvent.ElementType.PLAYER_LIST) {
			if (Tablist.renderTab()) {
				event.setCanceled(true);
			}
		} else if (event.type == RenderGameOverlayEvent.ElementType.FOOD) {
			Saturation s = Saturation.active();
			if (s != null) {
				s.drawUnderlay();
			}
		}
	}

	@SubscribeEvent
	public void onRenderOverlayPost(RenderGameOverlayEvent.Post event) {
		if (event.type == RenderGameOverlayEvent.ElementType.FOOD) {
			Saturation s = Saturation.active();
			if (s != null) {
				s.drawFoodAndHealth();
			}
			return;
		}
		if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
			return;
		}
		LegacyWorldRender.drawWaypointLabels();
		Minecraft mc = Minecraft.getMinecraft();
		boolean menuOpen = mc.currentScreen instanceof LegacyGuiScreen && ((LegacyGuiScreen) mc.currentScreen).controller instanceof com.rustyclient.gui.RustyScreen;
		RustyClient.renderHud(menuOpen);
	}

	@SubscribeEvent
	public void onDebugText(RenderGameOverlayEvent.Text event) {
		if (!Minecraft.getMinecraft().gameSettings.showDebugInfo) {
			return;
		}
		Saturation s = Saturation.active();
		if (s != null) {
			String line = s.debugLine();
			if (line != null && !line.isEmpty()) {
				event.left.add(line);
			}
		}
	}

	@SubscribeEvent
	public void onTooltip(ItemTooltipEvent event) {
		Saturation s = Modules.get(Saturation.class);
		if (s == null || event.itemStack == null || !(event.itemStack.getItem() instanceof ItemFood)) {
			return;
		}
		ItemFood food = (ItemFood) event.itemStack.getItem();
		int heal = food.getHealAmount(event.itemStack);
		float satMod = food.getSaturationModifier(event.itemStack);
		s.addTooltip(new float[]{heal, heal * satMod * 2.0f}, event.toolTip);
	}

	@SubscribeEvent
	public void onRenderWorldLast(RenderWorldLastEvent event) {
		LegacyWorldRender.renderWorldLast(event.partialTicks);
	}

	@SubscribeEvent
	public void onBlockHighlight(DrawBlockHighlightEvent event) {
		if (LegacyWorldRender.drawBlockOverlay(event.target, event.partialTicks)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public void onFogDensity(EntityViewRenderEvent.FogDensity event) {
		Visuals.ClearFluids clear = Visuals.ClearFluids.active();
		if (clear == null || event.block == null) {
			return;
		}
		Material m = event.block.getMaterial();
		if ((m == Material.water && clear.water.on()) || (m == Material.lava && clear.lava.on())) {
			event.density = 0.0001f;
			GL11.glFogf(GL11.GL_FOG_START, Math.max(4f, clear.distance.f() * 0.25f));
			GL11.glFogf(GL11.GL_FOG_END, clear.distance.f());
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public void onChat(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) {
			return;
		}
		Utilities.AutoGG gg = Modules.get(Utilities.AutoGG.class);
		if (gg != null) {
			gg.onMessage(event.message.getUnformattedText());
		}
	}

	@SubscribeEvent
	public void onAttack(AttackEntityEvent event) {
		Minecraft mc = Minecraft.getMinecraft();
		if (event.entityPlayer != mc.thePlayer || mc.theWorld == null || event.target == null) {
			return;
		}
		double dist = -1;
		if (mc.objectMouseOver != null && mc.objectMouseOver.entityHit == event.target && mc.objectMouseOver.hitVec != null) {
			Vec3 eye = mc.thePlayer.getPositionEyes(1.0f);
			dist = eye.distanceTo(mc.objectMouseOver.hitVec);
		}
		Combat.onAttack(event.target, dist, event.target instanceof EntityLivingBase);
		Saturation s = Saturation.active();
		if (s != null) {
			s.onAttack();
		}
		LegacyWorldRender.onAttackEntity(event.target);
	}

	@SubscribeEvent
	public void onMouse(MouseEvent event) {
		if (event.dwheel == 0 || Minecraft.getMinecraft().currentScreen != null) {
			return;
		}
		Visuals.Zoom z = Modules.get(Visuals.Zoom.class);
		if (z != null && z.scroll(event.dwheel > 0 ? 1.0 : -1.0)) {
			event.setCanceled(true);
			return;
		}
		Utilities.HotbarLock lock = Modules.get(Utilities.HotbarLock.class);
		if (lock != null && lock.blocksScroll()) {
			event.setCanceled(true);
		}
	}
}
