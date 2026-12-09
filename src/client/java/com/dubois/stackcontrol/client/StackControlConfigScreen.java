package com.dubois.stackcontrol.client;

import com.dubois.stackcontrol.StackControlMod;
import com.dubois.stackcontrol.config.StackControlConfig;
import com.dubois.stackcontrol.core.StackSizeResolver;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class StackControlConfigScreen extends Screen {
	private enum Tab {
		GENERAL("screen.stack-control.tab.general"),
		CATEGORIES("screen.stack-control.tab.categories"),
		ITEMS("screen.stack-control.tab.items"),
		TAGS("screen.stack-control.tab.tags");

		final String translationKey;

		Tab(String translationKey) {
			this.translationKey = translationKey;
		}
	}

	private static final List<String> KNOWN_CATEGORIES = List.of(
			"potions",
			"stewsAndSoups",
			"buckets",
			"beds",
			"boatsAndRafts",
			"minecarts",
			"saddles",
			"enchantedBooks",
			"musicDiscs",
			"banners",
			"signs"
	);

	private final Screen parent;
	private StackControlConfig draft;
	private Tab currentTab = Tab.GENERAL;
	private ConfigList list;
	private Component statusMessage = Component.empty();
	private int statusColor = 0xFFAAAAAA;

	public StackControlConfigScreen(Screen parent) {
		super(Component.translatable("screen.stack-control.title"));
		this.parent = parent;
		this.draft = StackControlConfig.getLocal().copy();
	}

	@Override
	protected void init() {
		int topBarY = 26;
		int tabWidth = 86;
		int tabGap = 6;
		int totalTabWidth = Tab.values().length * tabWidth + (Tab.values().length - 1) * tabGap;
		int tabStartX = (this.width - totalTabWidth) / 2;

		for (int i = 0; i < Tab.values().length; i++) {
			Tab tab = Tab.values()[i];
			Button tabBtn = Button.builder(
							Component.translatable(tab.translationKey)
									.withStyle(tab == currentTab ? ChatFormatting.YELLOW : ChatFormatting.WHITE),
							btn -> {
								if (this.currentTab != tab) {
									this.currentTab = tab;
									this.statusMessage = Component.empty();
									this.rebuildWidgets();
								}
							})
					.bounds(tabStartX + i * (tabWidth + tabGap), topBarY, tabWidth, 20)
					.build();
			tabBtn.active = (tab != currentTab);
			this.addRenderableWidget(tabBtn);
		}

		int listTop = 54;
		int listBottom = this.height - 42;
		this.list = new ConfigList(this.minecraft, this.width, Math.max(40, listBottom - listTop), listTop, 26);
		this.populateList();
		this.addRenderableWidget(this.list);

		// Bottom action buttons
		int bottomY = this.height - 28;
		int btnGap = 6;
		int resetW = 84;
		int openW = 84;
		int cancelW = 76;
		int saveW = 114;
		int totalBottomW = resetW + openW + cancelW + saveW + btnGap * 3;
		int bx = (this.width - totalBottomW) / 2;

		this.addRenderableWidget(Button.builder(Component.translatable("screen.stack-control.button.reset"), btn -> {
			this.draft = StackControlConfig.createDefault();
			this.statusMessage = Component.translatable("screen.stack-control.status.reset");
			this.statusColor = 0xFFFFDD66;
			this.rebuildWidgets();
		}).bounds(bx, bottomY, resetW, 20).build());
		bx += resetW + btnGap;

		this.addRenderableWidget(Button.builder(Component.translatable("screen.stack-control.button.open_json"), btn -> {
			if (!Files.exists(StackControlConfig.getConfigPath())) {
				StackControlConfig.save(StackControlConfig.get());
			}
			openConfigFile(StackControlConfig.getConfigPath());
		}).bounds(bx, bottomY, openW, 20).build());
		bx += openW + btnGap;

		this.addRenderableWidget(Button.builder(Component.translatable("screen.stack-control.button.cancel"), btn -> this.onClose())
				.bounds(bx, bottomY, cancelW, 20).build());
		bx += cancelW + btnGap;

		this.addRenderableWidget(Button.builder(
						Component.translatable("screen.stack-control.button.save").withStyle(ChatFormatting.GREEN),
						btn -> {
							StackControlConfig.applyAndSave(this.draft.copy());
							StackSizeResolver.rebuildCache();
							if (this.minecraft != null && this.minecraft.getSingleplayerServer() != null) {
								StackControlMod.broadcastConfig(this.minecraft.getSingleplayerServer());
							}
							this.onClose();
						})
				.bounds(bx, bottomY, saveW, 20).build());
	}

	private void populateList() {
		this.list.clearAllEntries();
		switch (this.currentTab) {
			case GENERAL -> populateGeneral();
			case CATEGORIES -> populateCategories();
			case ITEMS -> populateMapOverrides(this.draft.itemOverrides, "minecraft:ender_pearl", 64,
					Component.translatable("screen.stack-control.section.items"));
			case TAGS -> populateMapOverrides(this.draft.tagOverrides, "#minecraft:planks", 256,
					Component.translatable("screen.stack-control.section.tags"));
		}
	}

	private void populateGeneral() {
		this.list.addConfigEntry(new SectionHeaderEntry(Component.translatable("screen.stack-control.section.presets")));
		this.list.addConfigEntry(new PresetsRowEntry());

		this.list.addConfigEntry(new SectionHeaderEntry(Component.translatable("screen.stack-control.section.general")));
		this.list.addConfigEntry(new ToggleEntry(Component.translatable("screen.stack-control.option.enabled"),
				() -> draft.enabled, v -> draft.enabled = v));
		this.list.addConfigEntry(new NumberEntry(Component.translatable("screen.stack-control.option.max_limit"),
				() -> draft.maxAllowedStackSize,
				v -> draft.maxAllowedStackSize = Math.clamp(v, 1, StackControlConfig.ABSOLUTE_LIMIT),
				1, StackControlConfig.ABSOLUTE_LIMIT));
		this.list.addConfigEntry(new ToggleEntry(Component.translatable("screen.stack-control.option.keep_damageable"),
				() -> draft.keepDamageableItemsAtOne, v -> draft.keepDamageableItemsAtOne = v));
		this.list.addConfigEntry(new ToggleEntry(Component.translatable("screen.stack-control.option.keep_containers"),
				() -> draft.keepContainerItemsAtOne, v -> draft.keepContainerItemsAtOne = v));
		this.list.addConfigEntry(new ToggleEntry(Component.translatable("screen.stack-control.option.compact_gui"),
				() -> draft.formatLargeNumbersInGui, v -> draft.formatLargeNumbersInGui = v));
		this.list.addConfigEntry(new ToggleEntry(Component.translatable("screen.stack-control.option.tooltip_exact"),
				() -> draft.showExactCountInTooltip, v -> draft.showExactCountInTooltip = v));

		this.list.addConfigEntry(new SectionHeaderEntry(Component.translatable("screen.stack-control.section.vanilla_rules")));
		this.list.addConfigEntry(new NumberEntry(Component.translatable("screen.stack-control.option.vanilla_64"),
				() -> draft.rulesByVanillaStackSize.getOrDefault("64", 64),
				v -> draft.rulesByVanillaStackSize.put("64", Math.clamp(v, 1, StackControlConfig.ABSOLUTE_LIMIT)),
				1, StackControlConfig.ABSOLUTE_LIMIT));
		this.list.addConfigEntry(new NumberEntry(Component.translatable("screen.stack-control.option.vanilla_16"),
				() -> draft.rulesByVanillaStackSize.getOrDefault("16", 64),
				v -> draft.rulesByVanillaStackSize.put("16", Math.clamp(v, 1, StackControlConfig.ABSOLUTE_LIMIT)),
				1, StackControlConfig.ABSOLUTE_LIMIT));
		this.list.addConfigEntry(new NumberEntry(Component.translatable("screen.stack-control.option.vanilla_1"),
				() -> draft.rulesByVanillaStackSize.getOrDefault("1", 1),
				v -> draft.rulesByVanillaStackSize.put("1", Math.clamp(v, 1, StackControlConfig.ABSOLUTE_LIMIT)),
				1, StackControlConfig.ABSOLUTE_LIMIT));
	}

	private void populateCategories() {
		this.list.addConfigEntry(new SectionHeaderEntry(Component.translatable("screen.stack-control.section.categories")));
		for (String key : KNOWN_CATEGORIES) {
			this.list.addConfigEntry(new NumberEntry(Component.translatable("screen.stack-control.category." + key),
					() -> draft.categoryOverrides.getOrDefault(key, 0),
					v -> {
						if (v <= 0) {
							draft.categoryOverrides.remove(key);
						} else {
							draft.categoryOverrides.put(key, Math.clamp(v, 1, StackControlConfig.ABSOLUTE_LIMIT));
						}
					},
					0, StackControlConfig.ABSOLUTE_LIMIT));
		}
	}

	private void populateMapOverrides(Map<String, Integer> map, String placeholderKey, int defaultVal, Component headerText) {
		this.list.addConfigEntry(new SectionHeaderEntry(headerText));
		this.list.addConfigEntry(new AddOverrideEntry(placeholderKey, defaultVal, (newKey, newVal) -> {
			String trimmed = newKey.trim();
			if (trimmed.isEmpty()) {
				this.statusMessage = Component.translatable("screen.stack-control.status.invalid_key");
				this.statusColor = 0xFFFF6666;
				return;
			}
			map.put(trimmed, Math.clamp(newVal, 1, StackControlConfig.ABSOLUTE_LIMIT));
			this.statusMessage = Component.translatable("screen.stack-control.status.added", trimmed, newVal);
			this.statusColor = 0xFF66FF66;
			this.rebuildWidgets();
		}));

		List<Map.Entry<String, Integer>> snapshot = new ArrayList<>(map.entrySet());
		for (Map.Entry<String, Integer> entry : snapshot) {
			String key = entry.getKey();
			int val = entry.getValue() == null ? 64 : entry.getValue();
			this.list.addConfigEntry(new MapOverrideRowEntry(key, val,
					updatedVal -> map.put(key, Math.clamp(updatedVal, 1, StackControlConfig.ABSOLUTE_LIMIT)),
					() -> {
						map.remove(key);
						this.statusMessage = Component.translatable("screen.stack-control.status.removed", key);
						this.statusColor = 0xFFFFAA66;
						this.rebuildWidgets();
					}));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
		if (!this.statusMessage.getString().isEmpty()) {
			graphics.centeredText(this.font, this.statusMessage, this.width / 2, this.height - 39, this.statusColor);
		}
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}

	private static void openConfigFile(Path path) {
		try {
			Util.OS os = Util.getPlatform();
			if (os == Util.OS.WINDOWS) {
				new ProcessBuilder("cmd", "/c", "start", "", path.toAbsolutePath().toString()).start();
			} else if (os == Util.OS.OSX) {
				new ProcessBuilder("open", path.toAbsolutePath().toString()).start();
			} else {
				new ProcessBuilder("xdg-open", path.toAbsolutePath().toString()).start();
			}
		} catch (Exception ignored) {
		}
	}

	private static int parseIntOrFallback(String text, int fallback) {
		if (text == null || text.isBlank()) {
			return fallback;
		}
		try {
			return Integer.parseInt(text.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	private final class ConfigList extends ContainerObjectSelectionList<ConfigEntry> {
		public ConfigList(Minecraft mc, int width, int height, int y, int itemHeight) {
			super(mc, width, height, y, itemHeight);
		}

		public void clearAllEntries() {
			this.clearEntries();
		}

		public void addConfigEntry(ConfigEntry entry) {
			this.addEntry(entry);
		}

		@Override
		public int getRowWidth() {
			return Math.min(340, this.width - 36);
		}
	}

	private abstract static class ConfigEntry extends ContainerObjectSelectionList.Entry<ConfigEntry> {
	}

	private void applyPreset(String presetName, int stack64, int stack16, int categorySize, int enderPearlSize) {
		this.draft.enabled = true;
		this.draft.maxAllowedStackSize = StackControlConfig.ABSOLUTE_LIMIT;
		this.draft.keepDamageableItemsAtOne = true;
		this.draft.keepContainerItemsAtOne = true;
		this.draft.rulesByVanillaStackSize.put("64", stack64);
		this.draft.rulesByVanillaStackSize.put("16", stack16);
		this.draft.rulesByVanillaStackSize.put("1", 1);

		for (String key : KNOWN_CATEGORIES) {
			if (key.equals("banners") || key.equals("signs")) {
				this.draft.categoryOverrides.put(key, Math.max(64, categorySize));
			} else {
				this.draft.categoryOverrides.put(key, categorySize);
			}
		}
		this.draft.itemOverrides.put("minecraft:ender_pearl", enderPearlSize);
		this.draft.itemOverrides.put("minecraft:totem_of_undying", 1);

		this.statusMessage = Component.translatable("screen.stack-control.status.preset_applied", presetName);
		this.statusColor = 0xFF66FFAA;
		this.rebuildWidgets();
	}

	private final class PresetsRowEntry extends ConfigEntry {
		private final List<Button> buttons;

		PresetsRowEntry() {
			Button vanillaPlus = Button.builder(Component.literal("Vanilla+"),
					btn -> applyPreset("Vanilla+", 64, 64, 16, 64)).bounds(0, 0, 76, 20).build();
			Button builder = Button.builder(Component.literal("Builder 256"),
					btn -> applyPreset("Builder (256)", 256, 64, 16, 64)).bounds(0, 0, 78, 20).build();
			Button mega = Button.builder(Component.literal("Mega 10K"),
					btn -> applyPreset("Mega (10K)", 10_000, 1_000, 64, 1_000)).bounds(0, 0, 76, 20).build();
			Button unlimited = Button.builder(Component.literal("Max 1M").withStyle(ChatFormatting.AQUA),
					btn -> applyPreset("Unlimited (1M)", 1_000_000, 1_000_000, 1_000, 1_000_000)).bounds(0, 0, 76, 20).build();
			this.buttons = List.of(vanillaPlus, builder, mega, unlimited);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int count = this.buttons.size();
			int gap = 4;
			int totalW = this.getContentWidth() - 4;
			int btnW = Math.max(52, (totalW - gap * (count - 1)) / count);
			int x = this.getContentX() + 2;
			int y = this.getContentY() + 1;
			for (Button btn : this.buttons) {
				btn.setWidth(btnW);
				btn.setPosition(x, y);
				btn.extractRenderState(graphics);
				x += btnW + gap;
			}
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return this.buttons;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return this.buttons;
		}
	}

	private final class SectionHeaderEntry extends ConfigEntry {
		private final Component text;

		SectionHeaderEntry(Component text) {
			this.text = text.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int y = this.getContentY() + (this.getContentHeight() - font.lineHeight) / 2 + 2;
			graphics.text(font, this.text, this.getContentX() + 2, y, 0xFFFFFFFF);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	private final class ToggleEntry extends ConfigEntry {
		private final Component label;
		private final Button toggleButton;

		ToggleEntry(Component label, BooleanSupplier getter, Consumer<Boolean> setter) {
			this.label = label;
			this.toggleButton = Button.builder(toggleText(getter.getAsBoolean()), btn -> {
				boolean next = !getter.getAsBoolean();
				setter.accept(next);
				btn.setMessage(toggleText(next));
			}).bounds(0, 0, 76, 20).build();
		}

		private Component toggleText(boolean value) {
			return Component.translatable(value ? "screen.stack-control.button.on" : "screen.stack-control.button.off")
					.withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int textY = this.getContentY() + (this.getContentHeight() - font.lineHeight) / 2;
			graphics.text(font, this.label, this.getContentX() + 4, textY, 0xFFFFFFFF);
			this.toggleButton.setPosition(this.getContentRight() - 80, this.getContentY() + 1);
			this.toggleButton.extractRenderState(graphics);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.toggleButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.toggleButton);
		}
	}

	private final class NumberEntry extends ConfigEntry {
		private final Component label;
		private final EditBox input;

		NumberEntry(Component label, IntSupplier getter, IntConsumer setter, int min, int max) {
			this.label = label;
			this.input = new EditBox(font, 0, 0, 76, 18, label);
			this.input.setMaxLength(7);
			this.input.setValue(Integer.toString(getter.getAsInt()));
			this.input.setResponder(text -> {
				if (text.isEmpty()) {
					return;
				}
				String digits = text.replaceAll("[^0-9]", "");
				if (!digits.equals(text)) {
					this.input.setValue(digits);
					return;
				}
				int parsed = parseIntOrFallback(digits, min);
				setter.accept(Math.clamp(parsed, min, max));
			});
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int textY = this.getContentY() + (this.getContentHeight() - font.lineHeight) / 2;
			graphics.text(font, this.label, this.getContentX() + 4, textY, 0xFFFFFFFF);
			this.input.setPosition(this.getContentRight() - 80, this.getContentY() + 2);
			this.input.extractRenderState(graphics);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.input);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.input);
		}
	}

	@FunctionalInterface
	private interface BiEntryAdder {
		void add(String key, int value);
	}

	private final class AddOverrideEntry extends ConfigEntry {
		private final EditBox keyBox;
		private final EditBox valBox;
		private final Button addButton;

		AddOverrideEntry(String placeholderKey, int defaultVal, BiEntryAdder onAdd) {
			this.keyBox = new EditBox(font, 0, 0, 175, 18, Component.literal("ID / Tag"));
			this.keyBox.setMaxLength(128);
			this.keyBox.setValue(placeholderKey);

			this.valBox = new EditBox(font, 0, 0, 56, 18, Component.literal("Stack"));
			this.valBox.setMaxLength(7);
			this.valBox.setValue(Integer.toString(defaultVal));
			this.valBox.setResponder(text -> {
				String digits = text.replaceAll("[^0-9]", "");
				if (!digits.equals(text)) {
					this.valBox.setValue(digits);
				}
			});

			this.addButton = Button.builder(
					Component.translatable("screen.stack-control.button.add").withStyle(ChatFormatting.GREEN),
					btn -> {
						int parsed = parseIntOrFallback(this.valBox.getValue(), defaultVal);
						onAdd.add(this.keyBox.getValue(), Math.clamp(parsed, 1, StackControlConfig.ABSOLUTE_LIMIT));
					}).bounds(0, 0, 68, 20).build();
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX() + 2;
			int y = this.getContentY() + 2;
			int right = this.getContentRight();
			int addW = 68;
			int valW = 56;
			int keyW = Math.max(80, right - x - addW - valW - 12);

			this.keyBox.setWidth(keyW);
			this.keyBox.setPosition(x, y);
			this.valBox.setPosition(x + keyW + 4, y);
			this.addButton.setPosition(right - addW - 2, y - 1);

			this.keyBox.extractRenderState(graphics);
			this.valBox.extractRenderState(graphics);
			this.addButton.extractRenderState(graphics);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.keyBox, this.valBox, this.addButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.keyBox, this.valBox, this.addButton);
		}
	}

	private final class MapOverrideRowEntry extends ConfigEntry {
		private final String key;
		private final EditBox valBox;
		private final Button deleteButton;

		MapOverrideRowEntry(String key, int initialVal, IntConsumer onChange, Runnable onDelete) {
			this.key = key;
			this.valBox = new EditBox(font, 0, 0, 60, 18, Component.literal(key));
			this.valBox.setMaxLength(7);
			this.valBox.setValue(Integer.toString(initialVal));
			this.valBox.setResponder(text -> {
				if (text.isEmpty()) {
					return;
				}
				String digits = text.replaceAll("[^0-9]", "");
				if (!digits.equals(text)) {
					this.valBox.setValue(digits);
					return;
				}
				int parsed = parseIntOrFallback(digits, 1);
				onChange.accept(Math.clamp(parsed, 1, StackControlConfig.ABSOLUTE_LIMIT));
			});

			this.deleteButton = Button.builder(Component.literal("X").withStyle(ChatFormatting.RED),
					btn -> onDelete.run()).bounds(0, 0, 22, 20).build();
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int textY = this.getContentY() + (this.getContentHeight() - font.lineHeight) / 2;
			int right = this.getContentRight();
			graphics.text(font, this.key, this.getContentX() + 4, textY, 0xFFDDDDDD);
			this.valBox.setPosition(right - 90, this.getContentY() + 2);
			this.deleteButton.setPosition(right - 26, this.getContentY() + 1);
			this.valBox.extractRenderState(graphics);
			this.deleteButton.extractRenderState(graphics);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.valBox, this.deleteButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.valBox, this.deleteButton);
		}
	}
}
