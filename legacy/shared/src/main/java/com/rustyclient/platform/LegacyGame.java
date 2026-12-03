package com.rustyclient.platform;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

public interface LegacyGame {
	final class PotionEntry {
		public final String name;
		public final int duration;
		public final boolean beneficial;
		public final boolean hasIcon;
		public final int iconIndex;

		public PotionEntry(String name, int duration, boolean beneficial, boolean hasIcon, int iconIndex) {
			this.name = name;
			this.duration = duration;
			this.beneficial = beneficial;
			this.hasIcon = hasIcon;
			this.iconIndex = iconIndex;
		}
	}

	final class PackEntry {
		public final String id;
		public final String title;
		public final String description;
		public final BufferedImage icon;
		public final boolean vanilla;

		public PackEntry(String id, String title, String description, BufferedImage icon, boolean vanilla) {
			this.id = id;
			this.title = title;
			this.description = description;
			this.icon = icon;
			this.vanilla = vanilla;
		}
	}

	final class ScoreboardData {
		public final String title;
		public final List<String[]> lines;

		public ScoreboardData(String title, List<String[]> lines) {
			this.title = title;
			this.lines = lines;
		}
	}

	final class BossData {
		public final String name;
		public final float progress;

		public BossData(String name, float progress) {
			this.name = name;
			this.progress = progress;
		}
	}

	final class TabEntry {
		public final Object handle;
		public final String id;
		public final String formattedName;
		public final String sortName;
		public final String teamName;
		public final int ping;
		public final boolean spectator;
		public final boolean self;
		public final boolean rustyUser;
		public final int score;
		public final boolean hasScore;

		public TabEntry(Object handle, String id, String formattedName, String sortName, String teamName, int ping, boolean spectator, boolean self, boolean rustyUser, int score, boolean hasScore) {
			this.handle = handle;
			this.id = id;
			this.formattedName = formattedName;
			this.sortName = sortName;
			this.teamName = teamName;
			this.ping = ping;
			this.spectator = spectator;
			this.self = self;
			this.rustyUser = rustyUser;
			this.score = score;
			this.hasScore = hasScore;
		}
	}

	final class TabData {
		public final List<TabEntry> entries;
		public final String header;
		public final String footer;
		public final boolean hasScoreboard;
		public final boolean canShowHeads;

		public TabData(List<TabEntry> entries, String header, String footer, boolean hasScoreboard, boolean canShowHeads) {
			this.entries = entries;
			this.header = header;
			this.footer = footer;
			this.hasScoreboard = hasScoreboard;
			this.canShowHeads = canShowHeads;
		}
	}

	long worldTime();

	boolean hardcore();

	double[] playerMotion();

	float playerYaw();

	float playerPitch();

	int thirdPersonView();

	void setThirdPersonView(int mode);

	boolean smoothCamera();

	void setSmoothCamera(boolean on);

	boolean isPlayerSneaking();

	boolean isPlayerSprinting();

	boolean isPlayerCreative();

	boolean isPlayerSpectator();

	int playerHurtTime();

	float playerHealth();

	float playerMaxHealth();

	float playerAbsorption();

	boolean canShowFoodBar();

	int foodLevel();

	float saturationLevel();

	float exhaustionLevel();

	boolean hasExactExhaustion();

	boolean hasHungerEffect();

	int hungerEffectAmplifier();

	boolean hasRegenEffect();

	boolean isUnderWater();

	boolean isInWater();

	boolean isOnGround();

	boolean isInvulnerable();

	boolean isRiding();

	void setSprinting(boolean on);

	void setKeyDown(String which, boolean down);

	boolean consumeSprintClick();

	boolean consumeSneakClick();

	void clearSprintSneakClicks();

	void consumeDropClicks();

	String keyBindingLabel(String which);

	boolean keyBindingDown(String which);

	String screenshotKeyName();

	boolean isContainerScreen(Object screen);

	Object currentScreen();

	String facingName();

	char facingAxis();

	int facingStep();

	String biomeName();

	int selectedHotbarSlot();

	Object mainHandStack();

	Object[] armorStacks();

	Object[] mainInventoryStacks();

	boolean isItemEmpty(Object stack);

	int itemCount(Object stack);

	int itemMaxStack(Object stack);

	boolean itemDamageable(Object stack);

	int itemDamage(Object stack);

	int itemMaxDamage(Object stack);

	int itemBarColor(Object stack);

	Object sampleStack(String id);

	int countInventoryItem(String kind);

	float[] heldFoodValues();

	void playWarningSound();

	String serverName();

	int selfPing();

	boolean isCrosshairOverEntity();

	List<PotionEntry> activePotions(boolean editing);

	List<PackEntry> activePacks();

	List<String> onlinePlayerNames();

	ScoreboardData scoreboard();

	BossData bossBar();

	TabData tabData();

	void sendChatMessage(String msg);

	void notifyScreenshot(Path file, Path dir, boolean copied);

	InputStream openResource(String path);

	String resourcePackKey(String path);

	int entityHurtTime(Object entity);

	boolean entityAlive(Object entity);
}
