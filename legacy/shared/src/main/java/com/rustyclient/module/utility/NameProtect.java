package com.rustyclient.module.utility;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.TextSetting;
import com.rustyclient.platform.Compat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NameProtect extends Module {
	private static final String OTHERS = "Other players";
	private static final String SERVER = "Server";
	private static final int CACHE_LIMIT = 4096;

	private final TextSetting ownName = text("Your name shows as", GENERAL, "You", 24);
	private final BoolSetting hideOthers = bool("Hide other players' names", GENERAL, false);
	private final BoolSetting hideServer = bool("Hide server address", GENERAL, true);
	private final TextSetting otherName = text("Other players show as", OTHERS, "Player", 24);
	private final BoolSetting numbered = bool("Number other players", OTHERS, true);
	private final TextSetting serverName = text("Server address shows as", SERVER, "Hidden server", 32);

	private static volatile Pattern pattern;
	private static volatile Map<String, String> replacements = Collections.emptyMap();
	private static final Map<String, String> CACHE = new ConcurrentHashMap<>();
	private static final ThreadLocal<Boolean> BUSY = new ThreadLocal<Boolean>() {
		@Override
		protected Boolean initialValue() {
			return Boolean.FALSE;
		}
	};
	private static volatile List<String> onlineNames = Collections.emptyList();
	private final Map<String, Integer> numbers = new HashMap<>();
	private String signature = "";
	private int timer;

	public NameProtect() {
		super("Name Protect", "venetian-mask", Category.UTILITY, false);
		otherName.visibleWhen(hideOthers::on);
		numbered.visibleWhen(hideOthers::on);
		serverName.visibleWhen(hideServer::on);
	}

	public static void setOnlineNames(List<String> names) {
		onlineNames = names == null ? Collections.<String>emptyList() : names;
	}

	public static String apply(String text) {
		Pattern current = pattern;
		if (current == null || text == null || text.isEmpty() || Boolean.TRUE.equals(BUSY.get())) {
			return text;
		}
		String cached = CACHE.get(text);
		if (cached != null) {
			return cached;
		}
		BUSY.set(Boolean.TRUE);
		try {
			Matcher matcher = current.matcher(text);
			String result = text;
			if (matcher.find()) {
				Map<String, String> map = replacements;
				StringBuffer out = new StringBuffer(text.length() + 16);
				do {
					String replacement = map.get(matcher.group().toLowerCase(Locale.ROOT));
					matcher.appendReplacement(out, Matcher.quoteReplacement(replacement == null ? matcher.group() : replacement));
				} while (matcher.find());
				matcher.appendTail(out);
				result = out.toString();
			}
			if (CACHE.size() > CACHE_LIMIT) {
				CACHE.clear();
			}
			CACHE.put(text, result);
			return result;
		} finally {
			BUSY.set(Boolean.FALSE);
		}
	}

	public static boolean active() {
		return pattern != null;
	}

	@Override
	protected void onDisable() {
		clear();
	}

	private void clear() {
		pattern = null;
		replacements = Collections.emptyMap();
		signature = "";
		CACHE.clear();
	}

	@Override
	public void alwaysTick() {
		if (!enabled()) {
			if (pattern != null) {
				clear();
			}
			return;
		}
		if (timer-- > 0) {
			return;
		}
		timer = 10;
		rebuild();
	}

	private void rebuild() {
		Map<String, String> map = new LinkedHashMap<>();
		String own = Compat.bridge.username();
		String shown = ownName.get().trim().isEmpty() ? "You" : ownName.get();
		if (own != null && !own.isEmpty()) {
			map.put(own.toLowerCase(Locale.ROOT), shown);
		}
		if (hideOthers.on()) {
			if (Compat.game != null) {
				onlineNames = Compat.game.onlinePlayerNames();
			}
			String base = otherName.get().trim().isEmpty() ? "Player" : otherName.get();
			for (String name : onlineNames) {
				if (name == null || name.isEmpty()) {
					continue;
				}
				String key = name.toLowerCase(Locale.ROOT);
				if (map.containsKey(key)) {
					continue;
				}
				String replacement = base;
				if (numbered.on()) {
					Integer existing = numbers.get(key);
					if (existing == null) {
						existing = numbers.size() + 1;
						numbers.put(key, existing);
					}
					replacement = base + " " + existing;
				}
				map.put(key, replacement);
			}
		}
		if (hideServer.on()) {
			String server = Compat.bridge.serverIp();
			if (server != null && !server.trim().isEmpty()) {
				String ip = server.trim();
				String shownServer = serverName.get().trim().isEmpty() ? "Hidden server" : serverName.get();
				map.put(ip.toLowerCase(Locale.ROOT), shownServer);
				int colon = ip.lastIndexOf(':');
				if (colon > 0) {
					map.put(ip.substring(0, colon).toLowerCase(Locale.ROOT), shownServer);
				}
			}
		}
		StringBuilder sig = new StringBuilder();
		for (Map.Entry<String, String> e : map.entrySet()) {
			sig.append(e.getKey()).append('\u0000').append(e.getValue()).append('\u0001');
		}
		if (sig.toString().equals(signature)) {
			return;
		}
		signature = sig.toString();
		if (map.isEmpty()) {
			pattern = null;
			replacements = Collections.emptyMap();
			CACHE.clear();
			return;
		}
		List<String> keys = new ArrayList<>(map.keySet());
		Collections.sort(keys, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				return Integer.compare(b.length(), a.length());
			}
		});
		StringBuilder regex = new StringBuilder("(?<![A-Za-z0-9_])(?:");
		for (int i = 0; i < keys.size(); i++) {
			if (i > 0) {
				regex.append('|');
			}
			regex.append(Pattern.quote(keys.get(i)));
		}
		regex.append(")(?![A-Za-z0-9_])");
		replacements = Collections.unmodifiableMap(new LinkedHashMap<>(map));
		pattern = Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE);
		CACHE.clear();
	}

	public static NameProtect get() {
		return Modules.get(NameProtect.class);
	}
}
