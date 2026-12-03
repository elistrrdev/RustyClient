package com.rustyclient.legacy;

import com.rustyclient.core.RustyUsers;
import com.rustyclient.platform.Compat;
import com.rustyclient.platform.LegacyGame;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LegacyGameImpl implements LegacyGame {
	private static final Map<String, ItemStack> SAMPLES = new HashMap<>();
	private static int sprintClicks;
	private static int sneakClicks;
	private static boolean sprintWasDown;
	private static boolean sneakWasDown;

	public static void trackSprintSneak() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.gameSettings == null) {
			return;
		}
		boolean sprintDown = Compat.isMcKeyDown(mc.gameSettings.keyBindSprint.getKeyCode());
		boolean sneakDown = Compat.isMcKeyDown(mc.gameSettings.keyBindSneak.getKeyCode());
		if (sprintDown && !sprintWasDown && mc.currentScreen == null) {
			sprintClicks++;
		}
		if (sneakDown && !sneakWasDown && mc.currentScreen == null) {
			sneakClicks++;
		}
		sprintWasDown = sprintDown;
		sneakWasDown = sneakDown;
	}

	@Override
	public long worldTime() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.theWorld == null ? 0L : mc.theWorld.getWorldInfo().getWorldTime();
	}

	@Override
	public boolean hardcore() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.theWorld != null && mc.theWorld.getWorldInfo().isHardcoreModeEnabled();
	}

	@Override
	public double[] playerMotion() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return null;
		}
		return new double[]{p.posX, p.posY, p.posZ, p.prevPosX, p.prevPosY, p.prevPosZ};
	}

	@Override
	public float playerYaw() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0f : p.rotationYaw;
	}

	@Override
	public float playerPitch() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0f : p.rotationPitch;
	}

	@Override
	public int thirdPersonView() {
		return Minecraft.getMinecraft().gameSettings.thirdPersonView;
	}

	@Override
	public void setThirdPersonView(int mode) {
		Minecraft.getMinecraft().gameSettings.thirdPersonView = mode;
	}

	@Override
	public boolean smoothCamera() {
		return Minecraft.getMinecraft().gameSettings.smoothCamera;
	}

	@Override
	public void setSmoothCamera(boolean on) {
		Minecraft.getMinecraft().gameSettings.smoothCamera = on;
	}

	@Override
	public boolean isPlayerSneaking() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isSneaking();
	}

	@Override
	public boolean isPlayerSprinting() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isSprinting();
	}

	@Override
	public boolean isPlayerCreative() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.capabilities.isCreativeMode;
	}

	@Override
	public boolean isPlayerSpectator() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isSpectator();
	}

	@Override
	public int playerHurtTime() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0 : p.hurtTime;
	}

	@Override
	public float playerHealth() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0f : p.getHealth();
	}

	@Override
	public float playerMaxHealth() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 20f : p.getMaxHealth();
	}

	@Override
	public float playerAbsorption() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0f : p.getAbsorptionAmount();
	}

	@Override
	public boolean canShowFoodBar() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer != null && mc.playerController != null && mc.playerController.shouldDrawHUD() && !(mc.thePlayer.ridingEntity instanceof EntityLivingBase);
	}

	@Override
	public int foodLevel() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 20 : p.getFoodStats().getFoodLevel();
	}

	@Override
	public float saturationLevel() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 5f : p.getFoodStats().getSaturationLevel();
	}

	@Override
	public float exhaustionLevel() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.isSingleplayer() && mc.getIntegratedServer() != null && mc.thePlayer != null) {
			IntegratedServer srv = mc.getIntegratedServer();
			EntityPlayerMP mp = srv.getConfigurationManager().getPlayerByUsername(mc.thePlayer.getName());
			if (mp != null) {
				return LegacyAccessors.playerExhaustion(mp);
			}
		}
		return LegacyAccessors.playerExhaustion(mc.thePlayer);
	}

	@Override
	public boolean hasExactExhaustion() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.isSingleplayer() && mc.getIntegratedServer() != null;
	}

	@Override
	public boolean hasHungerEffect() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isPotionActive(Potion.hunger);
	}

	@Override
	public int hungerEffectAmplifier() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		PotionEffect eff = p == null ? null : p.getActivePotionEffect(Potion.hunger);
		return eff == null ? 0 : eff.getAmplifier();
	}

	@Override
	public boolean hasRegenEffect() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isPotionActive(Potion.regeneration);
	}

	@Override
	public boolean isUnderWater() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isInsideOfMaterial(Material.water);
	}

	@Override
	public boolean isInWater() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isInWater();
	}

	@Override
	public boolean isOnGround() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.onGround;
	}

	@Override
	public boolean isInvulnerable() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.capabilities.disableDamage;
	}

	@Override
	public boolean isRiding() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.isRiding();
	}

	@Override
	public void setSprinting(boolean on) {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p != null) {
			p.setSprinting(on);
		}
	}

	@Override
	public void setKeyDown(String which, boolean down) {
		KeyBinding kb = resolveKey(which);
		if (kb != null) {
			KeyBinding.setKeyBindState(kb.getKeyCode(), down);
		}
	}

	@Override
	public boolean consumeSprintClick() {
		if (sprintClicks > 0) {
			sprintClicks--;
			return true;
		}
		return false;
	}

	@Override
	public boolean consumeSneakClick() {
		if (sneakClicks > 0) {
			sneakClicks--;
			return true;
		}
		return false;
	}

	@Override
	public void clearSprintSneakClicks() {
		sprintClicks = 0;
		sneakClicks = 0;
	}

	@Override
	public void consumeDropClicks() {
		KeyBinding drop = Minecraft.getMinecraft().gameSettings.keyBindDrop;
		while (drop.isPressed()) {
		}
	}

	@Override
	public String keyBindingLabel(String which) {
		KeyBinding kb = resolveKey(which);
		return kb == null ? "?" : GameSettings.getKeyDisplayString(kb.getKeyCode());
	}

	@Override
	public boolean keyBindingDown(String which) {
		KeyBinding kb = resolveKey(which);
		return kb != null && Compat.isMcKeyDown(kb.getKeyCode());
	}

	@Override
	public String screenshotKeyName() {
		return Compat.keyName(Minecraft.getMinecraft().gameSettings.keyBindScreenshot.getKeyCode());
	}

	private static KeyBinding resolveKey(String which) {
		GameSettings gs = Minecraft.getMinecraft().gameSettings;
		if (gs == null || which == null) {
			return null;
		}
		if ("up".equals(which) || "forward".equals(which)) {
			return gs.keyBindForward;
		}
		if ("left".equals(which)) {
			return gs.keyBindLeft;
		}
		if ("down".equals(which) || "back".equals(which)) {
			return gs.keyBindBack;
		}
		if ("right".equals(which)) {
			return gs.keyBindRight;
		}
		if ("jump".equals(which)) {
			return gs.keyBindJump;
		}
		if ("sneak".equals(which)) {
			return gs.keyBindSneak;
		}
		if ("sprint".equals(which)) {
			return gs.keyBindSprint;
		}
		if ("attack".equals(which)) {
			return gs.keyBindAttack;
		}
		if ("use".equals(which)) {
			return gs.keyBindUseItem;
		}
		if ("drop".equals(which)) {
			return gs.keyBindDrop;
		}
		return null;
	}

	@Override
	public boolean isContainerScreen(Object screen) {
		return screen instanceof GuiContainer;
	}

	@Override
	public Object currentScreen() {
		return Minecraft.getMinecraft().currentScreen;
	}

	@Override
	public String facingName() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return "South";
		}
		int dir = MathHelper.floor_double((p.rotationYaw * 4.0f / 360.0f) + 0.5) & 3;
		if (dir == 0) {
			return "South";
		}
		if (dir == 1) {
			return "West";
		}
		if (dir == 2) {
			return "North";
		}
		return "East";
	}

	@Override
	public char facingAxis() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return 'z';
		}
		int dir = MathHelper.floor_double((p.rotationYaw * 4.0f / 360.0f) + 0.5) & 3;
		return (dir == 1 || dir == 3) ? 'x' : 'z';
	}

	@Override
	public int facingStep() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return 1;
		}
		int dir = MathHelper.floor_double((p.rotationYaw * 4.0f / 360.0f) + 0.5) & 3;
		return (dir == 0 || dir == 3) ? 1 : -1;
	}

	@Override
	public String biomeName() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null) {
			return "Plains";
		}
		BlockPos pos = new BlockPos(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
		if (!mc.theWorld.isBlockLoaded(pos)) {
			return "";
		}
		return mc.theWorld.getBiomeGenForCoords(pos).biomeName;
	}

	@Override
	public int selectedHotbarSlot() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? 0 : p.inventory.currentItem;
	}

	@Override
	public Object mainHandStack() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		return p == null ? null : p.inventory.getCurrentItem();
	}

	@Override
	public Object[] armorStacks() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return new Object[4];
		}
		Object[] out = new Object[4];
		for (int i = 0; i < 4; i++) {
			out[i] = p.inventory.armorInventory[3 - i];
		}
		return out;
	}

	@Override
	public Object[] mainInventoryStacks() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		Object[] out = new Object[36];
		if (p == null) {
			return out;
		}
		for (int i = 0; i < 27; i++) {
			out[i] = p.inventory.mainInventory[9 + i];
		}
		for (int i = 0; i < 9; i++) {
			out[27 + i] = p.inventory.mainInventory[i];
		}
		return out;
	}

	@Override
	public boolean isItemEmpty(Object stack) {
		return !(stack instanceof ItemStack) || ((ItemStack) stack).stackSize <= 0;
	}

	@Override
	public int itemCount(Object stack) {
		return stack instanceof ItemStack ? ((ItemStack) stack).stackSize : 0;
	}

	@Override
	public int itemMaxStack(Object stack) {
		return stack instanceof ItemStack ? ((ItemStack) stack).getMaxStackSize() : 64;
	}

	@Override
	public boolean itemDamageable(Object stack) {
		return stack instanceof ItemStack && ((ItemStack) stack).isItemStackDamageable();
	}

	@Override
	public int itemDamage(Object stack) {
		return stack instanceof ItemStack ? ((ItemStack) stack).getItemDamage() : 0;
	}

	@Override
	public int itemMaxDamage(Object stack) {
		return stack instanceof ItemStack ? ((ItemStack) stack).getMaxDamage() : 0;
	}

	@Override
	public int itemBarColor(Object stack) {
		if (!(stack instanceof ItemStack)) {
			return 0xFF00FF00;
		}
		ItemStack item = (ItemStack) stack;
		double max = Math.max(1, item.getMaxDamage());
		double frac = Math.max(0.0, (max - item.getItemDamage()) / max);
		int rgb = java.awt.Color.HSBtoRGB((float) (frac / 3.0), 1.0f, 1.0f);
		return 0xFF000000 | (rgb & 0xFFFFFF);
	}

	@Override
	public Object sampleStack(String id) {
		ItemStack cached = SAMPLES.get(id);
		if (cached != null) {
			return cached;
		}
		ItemStack built = null;
		if ("ender_pearl".equals(id)) {
			built = new ItemStack(Items.ender_pearl);
		} else if ("golden_apple".equals(id)) {
			built = new ItemStack(Items.golden_apple);
		} else if ("cobblestone".equals(id)) {
			built = new ItemStack(Blocks.cobblestone);
		} else if ("diamond_pickaxe".equals(id)) {
			built = new ItemStack(Items.diamond_pickaxe);
		} else if ("arrow".equals(id)) {
			built = new ItemStack(Items.arrow);
		} else if ("cooked_beef".equals(id)) {
			built = new ItemStack(Items.cooked_beef);
		} else if ("water_bucket".equals(id)) {
			built = new ItemStack(Items.water_bucket);
		} else if ("oak_log".equals(id)) {
			built = new ItemStack(Blocks.log);
		} else if ("diamond_helmet".equals(id)) {
			built = new ItemStack(Items.diamond_helmet);
		} else if ("diamond_chestplate".equals(id)) {
			built = new ItemStack(Items.diamond_chestplate);
		} else if ("diamond_leggings".equals(id)) {
			built = new ItemStack(Items.diamond_leggings);
		} else if ("diamond_boots".equals(id)) {
			built = new ItemStack(Items.diamond_boots);
		}
		if (built != null) {
			SAMPLES.put(id, built);
		}
		return built;
	}

	@Override
	public int countInventoryItem(String kind) {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return 0;
		}
		Item target = null;
		if ("arrow".equals(kind)) {
			target = Items.arrow;
		} else if ("ender_pearl".equals(kind)) {
			target = Items.ender_pearl;
		} else if ("golden_apple".equals(kind)) {
			target = Items.golden_apple;
		}
		if (target == null) {
			return 0;
		}
		int total = 0;
		for (ItemStack s : p.inventory.mainInventory) {
			if (s != null && s.getItem() == target) {
				total += s.stackSize;
			}
		}
		return total;
	}

	@Override
	public float[] heldFoodValues() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null) {
			return null;
		}
		ItemStack held = p.inventory.getCurrentItem();
		if (held == null || !(held.getItem() instanceof ItemFood)) {
			return null;
		}
		ItemFood food = (ItemFood) held.getItem();
		int heal = food.getHealAmount(held);
		float satMod = food.getSaturationModifier(held);
		return new float[]{heal, heal * satMod * 2.0f};
	}

	@Override
	public void playWarningSound() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p != null) {
			p.playSound("note.pling", 0.5f, 1.5f);
		}
	}

	@Override
	public String serverName() {
		Minecraft mc = Minecraft.getMinecraft();
		ServerData data = mc.getCurrentServerData();
		if (data != null && data.serverName != null && !data.serverName.isEmpty()) {
			return data.serverName;
		}
		return data == null ? "Singleplayer" : data.serverIP;
	}

	@Override
	public int selfPing() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.isSingleplayer() || mc.thePlayer == null || mc.thePlayer.sendQueue == null) {
			return 0;
		}
		NetworkPlayerInfo info = mc.thePlayer.sendQueue.getPlayerInfo(mc.thePlayer.getUniqueID());
		return info == null ? 0 : info.getResponseTime();
	}

	@Override
	public boolean isCrosshairOverEntity() {
		MovingObjectPosition hit = Minecraft.getMinecraft().objectMouseOver;
		return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY;
	}

	@Override
	public List<PotionEntry> activePotions(boolean editing) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) {
			return Collections.emptyList();
		}
		List<PotionEntry> out = new ArrayList<>();
		for (PotionEffect eff : mc.thePlayer.getActivePotionEffects()) {
			Potion potion = Potion.potionTypes[eff.getPotionID()];
			if (potion == null) {
				continue;
			}
			String name = I18n.format(eff.getEffectName());
			if (eff.getAmplifier() == 1) {
				name += " II";
			} else if (eff.getAmplifier() == 2) {
				name += " III";
			} else if (eff.getAmplifier() > 2) {
				name += " " + (eff.getAmplifier() + 1);
			}
			out.add(new PotionEntry(name, eff.getDuration(), !potion.isBadEffect(), potion.hasStatusIcon(), potion.getStatusIconIndex()));
		}
		if (out.isEmpty() && editing) {
			Potion spd = Potion.moveSpeed;
			Potion str = Potion.damageBoost;
			out.add(new PotionEntry(I18n.format(spd.getName()) + " II", 1600, true, spd.hasStatusIcon(), spd.getStatusIconIndex()));
			out.add(new PotionEntry(I18n.format(str.getName()), 3200, true, str.hasStatusIcon(), str.getStatusIconIndex()));
		}
		return out;
	}

	@Override
	public List<PackEntry> activePacks() {
		ResourcePackRepository repo = Minecraft.getMinecraft().getResourcePackRepository();
		List<PackEntry> out = new ArrayList<>();
		if (repo == null) {
			return out;
		}
		IResourcePack def = repo.rprDefaultResourcePack;
		if (def != null) {
			BufferedImage icon = null;
			try {
				icon = def.getPackImage();
			} catch (Exception ignored) {
			}
			out.add(new PackEntry("vanilla", "Default", "The default look and feel of Minecraft", icon, true));
		}
		for (ResourcePackRepository.Entry e : repo.getRepositoryEntries()) {
			BufferedImage icon = null;
			try {
				icon = e.getResourcePack().getPackImage();
			} catch (Exception ignored) {
			}
			String name = e.getResourcePackName();
			if (name != null && name.endsWith(".zip")) {
				name = name.substring(0, name.length() - 4);
			}
			out.add(new PackEntry("pack:" + e.getResourcePackName(), name, e.getTexturePackDescription(), icon, false));
		}
		return out;
	}

	@Override
	public List<String> onlinePlayerNames() {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p == null || p.sendQueue == null) {
			return Collections.emptyList();
		}
		List<String> out = new ArrayList<>();
		for (NetworkPlayerInfo info : p.sendQueue.getPlayerInfoMap()) {
			if (info != null && info.getGameProfile() != null && info.getGameProfile().getName() != null) {
				out.add(info.getGameProfile().getName());
			}
		}
		return out;
	}

	@Override
	public ScoreboardData scoreboard() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null) {
			return null;
		}
		Scoreboard sb = mc.theWorld.getScoreboard();
		ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
		if (obj == null) {
			return null;
		}
		Collection<Score> raw = sb.getSortedScores(obj);
		List<Score> filtered = new ArrayList<>();
		for (Score s : raw) {
			if (s.getPlayerName() != null && !s.getPlayerName().startsWith("#")) {
				filtered.add(s);
			}
		}
		int start = Math.max(0, filtered.size() - 15);
		List<String[]> lines = new ArrayList<>();
		for (int i = filtered.size() - 1; i >= start; i--) {
			Score s = filtered.get(i);
			ScorePlayerTeam team = sb.getPlayersTeam(s.getPlayerName());
			String name = ScorePlayerTeam.formatPlayerName(team, s.getPlayerName());
			lines.add(new String[]{name, String.valueOf(s.getScorePoints())});
		}
		return new ScoreboardData(obj.getDisplayName(), lines);
	}

	@Override
	public BossData bossBar() {
		if (BossStatus.bossName == null || BossStatus.statusBarTime <= 0) {
			return null;
		}
		return new BossData(BossStatus.bossName, BossStatus.healthScale);
	}

	@Override
	public TabData tabData() {
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.thePlayer;
		if (p == null || p.sendQueue == null || mc.ingameGUI == null) {
			return null;
		}
		Scoreboard sb = mc.theWorld != null ? mc.theWorld.getScoreboard() : null;
		ScoreObjective listObj = sb != null ? sb.getObjectiveInDisplaySlot(0) : null;
		GuiPlayerTabOverlay overlay = mc.ingameGUI.getTabList();
		List<TabEntry> entries = new ArrayList<>();
		for (NetworkPlayerInfo info : p.sendQueue.getPlayerInfoMap()) {
			if (info == null || info.getGameProfile() == null || info.getGameProfile().getName() == null) {
				continue;
			}
			String name = info.getGameProfile().getName();
			String id = info.getGameProfile().getId() != null ? info.getGameProfile().getId().toString() : name;
			ScorePlayerTeam team = info.getPlayerTeam();
			String teamName = team == null ? "" : team.getRegisteredName();
			String formatted = overlay.getPlayerName(info);
			int score = 0;
			boolean hasScore = listObj != null;
			if (listObj != null && sb != null) {
				score = sb.getValueFromObjective(name, listObj).getScorePoints();
			}
			boolean spectator = info.getGameType() == WorldSettings.GameType.SPECTATOR;
			boolean self = p.getUniqueID().equals(info.getGameProfile().getId());
			boolean rusty = isRustyPlayer(mc, info.getGameProfile().getId());
			entries.add(new TabEntry(info, id, formatted, name, teamName, info.getResponseTime(), spectator, self, rusty, score, hasScore));
		}
		String header = null;
		String footer = null;
		if ((Object) overlay instanceof LegacyAccessors.TabHeaderAccess) {
			LegacyAccessors.TabHeaderAccess th = (LegacyAccessors.TabHeaderAccess) (Object) overlay;
			IChatComponent hc = th.rusty$header();
			IChatComponent fc = th.rusty$footer();
			header = hc == null ? null : hc.getFormattedText();
			footer = fc == null ? null : fc.getFormattedText();
		}
		boolean encrypted = mc.isIntegratedServerRunning() || (p.sendQueue.getNetworkManager() != null && p.sendQueue.getNetworkManager().getIsencrypted());
		return new TabData(entries, header, footer, listObj != null, encrypted);
	}

	private static boolean isRustyPlayer(Minecraft mc, java.util.UUID uuid) {
		if (uuid == null) {
			return false;
		}
		if (mc.theWorld != null) {
			EntityPlayer player = mc.theWorld.getPlayerEntityByUUID(uuid);
			if (player != null) {
				int flags = player.getDataWatcher().getWatchableObjectByte(10) & 0xFF;
				RustyUsers.setRemote(uuid, (flags & RustyUsers.MARK) != 0);
			}
		}
		return RustyUsers.uses(uuid);
	}

	@Override
	public void sendChatMessage(String msg) {
		EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
		if (p != null && msg != null && !msg.isEmpty()) {
			p.sendChatMessage(msg);
		}
	}

	@Override
	public void notifyScreenshot(Path file, Path dir, boolean copied) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.ingameGUI == null) {
			return;
		}
		ChatComponentText openFile = new ChatComponentText("[Open]");
		openFile.setChatStyle(new ChatStyle()
			.setColor(EnumChatFormatting.AQUA)
			.setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.toAbsolutePath().toString()))
			.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText("Open " + file.getFileName()))));
		ChatComponentText openDir = new ChatComponentText("[Folder]");
		openDir.setChatStyle(new ChatStyle()
			.setColor(EnumChatFormatting.GRAY)
			.setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, dir.toAbsolutePath().toString()))
			.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText("Open screenshots folder"))));
		ChatComponentText msg = new ChatComponentText("Saved screenshot " + file.getFileName() + (copied ? " (copied) " : " "));
		msg.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE));
		msg.appendSibling(openFile);
		msg.appendSibling(new ChatComponentText(" "));
		msg.appendSibling(openDir);
		mc.ingameGUI.getChatGUI().printChatMessage(msg);
	}

	@Override
	public InputStream openResource(String path) {
		try {
			IResource res = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(path));
			return res == null ? null : res.getInputStream();
		} catch (Exception e) {
			return null;
		}
	}

	@Override
	public String resourcePackKey(String path) {
		StringBuilder sb = new StringBuilder();
		for (ResourcePackRepository.Entry o : Minecraft.getMinecraft().getResourcePackRepository().getRepositoryEntries()) {
			sb.append(o.getResourcePackName()).append('|');
		}
		return sb.toString() + path;
	}

	@Override
	public int entityHurtTime(Object entity) {
		return entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).hurtTime : 0;
	}

	@Override
	public boolean entityAlive(Object entity) {
		if (entity instanceof EntityLivingBase) {
			EntityLivingBase living = (EntityLivingBase) entity;
			return !living.isDead && living.getHealth() > 0f;
		}
		return entity instanceof net.minecraft.entity.Entity && !((net.minecraft.entity.Entity) entity).isDead;
	}
}
