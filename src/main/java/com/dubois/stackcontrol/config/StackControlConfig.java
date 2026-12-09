package com.dubois.stackcontrol.config;

import com.dubois.stackcontrol.StackControlMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class StackControlConfig {
	public static final int ABSOLUTE_LIMIT = 1_000_000;
	public static final int HARD_LIMIT = ABSOLUTE_LIMIT;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("stack-control.json");

	private static volatile StackControlConfig localInstance = createDefault();
	private static volatile StackControlConfig serverOverride = null;

	public boolean enabled = true;
	public int maxAllowedStackSize = ABSOLUTE_LIMIT;
	public boolean keepDamageableItemsAtOne = true;
	public boolean keepContainerItemsAtOne = true;
	public boolean formatLargeNumbersInGui = true;
	public boolean showExactCountInTooltip = true;

	public Map<String, Integer> rulesByVanillaStackSize = new LinkedHashMap<>();
	public Map<String, Integer> categoryOverrides = new LinkedHashMap<>();
	public Map<String, Integer> tagOverrides = new LinkedHashMap<>();
	public Map<String, Integer> itemOverrides = new LinkedHashMap<>();

	public static StackControlConfig get() {
		StackControlConfig remote = serverOverride;
		return remote != null ? remote : localInstance;
	}

	public static StackControlConfig getLocal() {
		return localInstance;
	}

	public static boolean isUsingServerOverride() {
		return serverOverride != null;
	}

	public static String toSyncJson() {
		return GSON.toJson(localInstance);
	}

	public static synchronized void applyServerOverrideFromJson(String json) {
		try {
			StackControlConfig remote = GSON.fromJson(json, StackControlConfig.class);
			if (remote == null) {
				return;
			}
			remote.sanitize();
			// Preserve client-side visual preferences from local config
			remote.formatLargeNumbersInGui = localInstance.formatLargeNumbersInGui;
			remote.showExactCountInTooltip = localInstance.showExactCountInTooltip;
			serverOverride = remote;
			StackControlMod.LOGGER.info("Applied Stack Control config synced from server (enabled={}, maxLimit={})",
					remote.enabled, remote.getEffectiveMaxLimit());
		} catch (JsonParseException e) {
			StackControlMod.LOGGER.error("Failed to parse Stack Control config synced from server", e);
		}
	}

	public static synchronized void clearServerOverride() {
		if (serverOverride != null) {
			serverOverride = null;
			StackControlMod.LOGGER.info("Cleared server-synced Stack Control config; restored local config.");
		}
	}

	public static Path getConfigPath() {
		return CONFIG_PATH;
	}

	public int getEffectiveMaxLimit() {
		return Math.clamp(maxAllowedStackSize, 1, ABSOLUTE_LIMIT);
	}

	public int clampStackSize(int value) {
		return Math.clamp(value, 1, getEffectiveMaxLimit());
	}

	public static StackControlConfig createDefault() {
		StackControlConfig cfg = new StackControlConfig();

		cfg.rulesByVanillaStackSize.put("64", 64);
		cfg.rulesByVanillaStackSize.put("16", 64);
		cfg.rulesByVanillaStackSize.put("1", 1);

		cfg.categoryOverrides.put("potions", 16);
		cfg.categoryOverrides.put("stewsAndSoups", 16);
		cfg.categoryOverrides.put("buckets", 16);
		cfg.categoryOverrides.put("boatsAndMinecarts", 16);
		cfg.categoryOverrides.put("beds", 16);
		cfg.categoryOverrides.put("enchantedBooks", 16);
		cfg.categoryOverrides.put("musicDiscs", 16);
		cfg.categoryOverrides.put("saddlesAndHorseArmor", 16);
		cfg.categoryOverrides.put("snowballsAndEggs", 64);
		cfg.categoryOverrides.put("enderPearls", 64);
		cfg.categoryOverrides.put("signs", 64);
		cfg.categoryOverrides.put("banners", 64);

		cfg.tagOverrides.put("#minecraft:beds", 16);

		cfg.itemOverrides.put("minecraft:ender_pearl", 64);
		cfg.itemOverrides.put("minecraft:totem_of_undying", 1);

		return cfg;
	}

	public static synchronized StackControlConfig load() {
		if (!Files.exists(CONFIG_PATH)) {
			StackControlConfig defaults = createDefault();
			save(defaults);
			localInstance = defaults;
			StackControlMod.LOGGER.info("Created default Stack Control config at {}", CONFIG_PATH);
			return defaults;
		}

		try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
			StackControlConfig loaded = GSON.fromJson(reader, StackControlConfig.class);
			if (loaded == null) {
				loaded = createDefault();
			}
			loaded.sanitize();
			localInstance = loaded;
			StackControlMod.LOGGER.info("Loaded Stack Control config from {} (limit: {})", CONFIG_PATH, loaded.getEffectiveMaxLimit());
			return loaded;
		} catch (IOException | JsonParseException e) {
			StackControlMod.LOGGER.error("Failed to load Stack Control config from {}, using defaults", CONFIG_PATH, e);
			StackControlConfig defaults = createDefault();
			localInstance = defaults;
			return defaults;
		}
	}

	public static synchronized void save(StackControlConfig config) {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			StackControlMod.LOGGER.error("Failed to save Stack Control config to {}", CONFIG_PATH, e);
		}
	}

	public static synchronized void applyAndSave(StackControlConfig updated) {
		updated.sanitize();
		localInstance = updated;
		save(updated);
	}

	public StackControlConfig copy() {
		StackControlConfig clone = new StackControlConfig();
		clone.enabled = this.enabled;
		clone.maxAllowedStackSize = this.maxAllowedStackSize;
		clone.keepDamageableItemsAtOne = this.keepDamageableItemsAtOne;
		clone.keepContainerItemsAtOne = this.keepContainerItemsAtOne;
		clone.formatLargeNumbersInGui = this.formatLargeNumbersInGui;
		clone.showExactCountInTooltip = this.showExactCountInTooltip;
		clone.rulesByVanillaStackSize = new LinkedHashMap<>(this.rulesByVanillaStackSize);
		clone.categoryOverrides = new LinkedHashMap<>(this.categoryOverrides);
		clone.tagOverrides = new LinkedHashMap<>(this.tagOverrides);
		clone.itemOverrides = new LinkedHashMap<>(this.itemOverrides);
		return clone;
	}

	private void sanitize() {
		maxAllowedStackSize = Math.clamp(maxAllowedStackSize, 1, ABSOLUTE_LIMIT);
		if (rulesByVanillaStackSize == null) {
			rulesByVanillaStackSize = new LinkedHashMap<>();
		}
		if (categoryOverrides == null) {
			categoryOverrides = new LinkedHashMap<>();
		}
		if (tagOverrides == null) {
			tagOverrides = new LinkedHashMap<>();
		}
		if (itemOverrides == null) {
			itemOverrides = new LinkedHashMap<>();
		}
	}
}
