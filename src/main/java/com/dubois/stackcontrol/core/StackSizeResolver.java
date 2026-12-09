package com.dubois.stackcontrol.core;

import com.dubois.stackcontrol.config.StackControlConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.component.UseRemainder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class StackSizeResolver {
	private static final ConcurrentHashMap<Item, Integer> CACHE = new ConcurrentHashMap<>();
	private static volatile List<TagRule> compiledTagRules = List.of();

	private record TagRule(TagKey<Item> tag, int stackSize) {
	}

	private StackSizeResolver() {
	}

	public static void rebuildCache() {
		CACHE.clear();
		StackControlConfig cfg = StackControlConfig.get();
		List<TagRule> rules = new ArrayList<>();
		for (Map.Entry<String, Integer> entry : cfg.tagOverrides.entrySet()) {
			Integer value = entry.getValue();
			if (value == null || value <= 0) {
				continue;
			}
			String rawKey = entry.getKey();
			if (rawKey == null || rawKey.isBlank()) {
				continue;
			}
			String normalized = rawKey.startsWith("#") ? rawKey.substring(1) : rawKey;
			Identifier id = Identifier.tryParse(normalized);
			if (id != null) {
				rules.add(new TagRule(TagKey.create(Registries.ITEM, id), value));
			}
		}
		compiledTagRules = List.copyOf(rules);
	}

	public static int getVanillaMaxStackSize(Item item) {
		return item.components().getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
	}

	public static int getMaxStackSize(Item item) {
		if (item == null || item == Items.AIR) {
			return 1;
		}
		Integer cached = CACHE.get(item);
		if (cached != null) {
			return cached;
		}
		int computed = computeMaxStackSize(item, BuiltInRegistries.ITEM.wrapAsHolder(item));
		CACHE.put(item, computed);
		return computed;
	}

	public static int getMaxStackSize(Holder<Item> holder) {
		if (holder == null) {
			return 1;
		}
		Item item = holder.value();
		if (item == null || item == Items.AIR) {
			return 1;
		}
		Integer cached = CACHE.get(item);
		if (cached != null) {
			return cached;
		}
		int computed = computeMaxStackSize(item, holder);
		CACHE.put(item, computed);
		return computed;
	}

	public static String describeResolution(Holder<Item> holder) {
		Item item = holder.value();
		int vanilla = getVanillaMaxStackSize(item);
		int effective = getMaxStackSize(holder);
		Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
		boolean damageable = item.components().has(DataComponents.MAX_DAMAGE);
		boolean container = item.components().has(DataComponents.CONTAINER)
				|| item.components().has(DataComponents.BUNDLE_CONTENTS);
		return "Item: " + itemId
				+ " | Vanilla: " + vanilla
				+ " | Actual: " + effective
				+ (damageable ? " | Durabilidad: si" : "")
				+ (container ? " | Contenedor: protegido en 1" : "");
	}

	private static int computeMaxStackSize(Item item, Holder<Item> holder) {
		StackControlConfig cfg = StackControlConfig.get();
		int vanilla = getVanillaMaxStackSize(item);

		if (!cfg.enabled) {
			return vanilla;
		}

		// Keep tools, weapons, armor, and any damageable item at 1 when enabled
		if (cfg.keepDamageableItemsAtOne && item.components().has(DataComponents.MAX_DAMAGE)) {
			return 1;
		}

		// Keep container items (shulker boxes, bundles) at 1 when enabled
		if (cfg.keepContainerItemsAtOne
				&& (item.components().has(DataComponents.CONTAINER) || item.components().has(DataComponents.BUNDLE_CONTENTS))) {
			return 1;
		}

		int maxLimit = cfg.getEffectiveMaxLimit();

		// 1. Exact item ID override (highest priority)
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		Integer exactOverride = cfg.itemOverrides.get(id.toString());
		if (exactOverride != null && exactOverride > 0) {
			return Math.clamp(exactOverride, 1, maxLimit);
		}

		// 2. Tag overrides (#minecraft:beds, #c:ingots, etc.)
		for (TagRule rule : compiledTagRules) {
			if (holder.is(rule.tag())) {
				return Math.clamp(rule.stackSize(), 1, maxLimit);
			}
		}

		// 3. Built-in category overrides
		Integer categoryOverride = matchCategoryOverride(item, holder, cfg.categoryOverrides);
		if (categoryOverride != null && categoryOverride > 0) {
			return Math.clamp(categoryOverride, 1, maxLimit);
		}

		// 4. Rule by vanilla's original stack size ("64", "16", "1")
		Integer vanillaRule = cfg.rulesByVanillaStackSize.get(String.valueOf(vanilla));
		if (vanillaRule != null && vanillaRule > 0) {
			return Math.clamp(vanillaRule, 1, maxLimit);
		}

		return Math.clamp(vanilla, 1, maxLimit);
	}

	private static Integer matchCategoryOverride(Item item, Holder<Item> holder, Map<String, Integer> categories) {
		if (categories.isEmpty()) {
			return null;
		}

		if (item instanceof PotionItem) {
			return positiveOrNull(categories.get("potions"));
		}
		if (isStewOrSoup(item)) {
			return positiveOrNull(categories.get("stewsAndSoups"));
		}
		if (item instanceof BucketItem || item == Items.MILK_BUCKET || item == Items.POWDER_SNOW_BUCKET) {
			return positiveOrNull(categories.get("buckets"));
		}
		if (holder.is(ItemTags.BEDS)) {
			return positiveOrNull(categories.get("beds"));
		}
		if (item instanceof BoatItem || holder.is(ItemTags.BOATS)) {
			return positiveOrNull(categories.get("boatsAndRafts"));
		}
		if (item instanceof MinecartItem) {
			return positiveOrNull(categories.get("minecarts"));
		}
		if (item == Items.SADDLE) {
			return positiveOrNull(categories.get("saddles"));
		}
		if (item == Items.ENCHANTED_BOOK) {
			return positiveOrNull(categories.get("enchantedBooks"));
		}
		if (item.components().has(DataComponents.JUKEBOX_PLAYABLE)) {
			return positiveOrNull(categories.get("musicDiscs"));
		}
		if (item instanceof BannerItem || holder.is(ItemTags.BANNERS)) {
			return positiveOrNull(categories.get("banners"));
		}
		if (item instanceof HangingSignItem || holder.is(ItemTags.SIGNS) || holder.is(ItemTags.HANGING_SIGNS)) {
			return positiveOrNull(categories.get("signs"));
		}

		return null;
	}

	private static boolean isStewOrSoup(Item item) {
		if (item == Items.MUSHROOM_STEW
				|| item == Items.RABBIT_STEW
				|| item == Items.BEETROOT_SOUP
				|| item == Items.SUSPICIOUS_STEW) {
			return true;
		}
		UseRemainder remainder = item.components().get(DataComponents.USE_REMAINDER);
		return remainder != null && remainder.convertInto().is(Items.BOWL);
	}

	private static Integer positiveOrNull(Integer value) {
		return (value != null && value > 0) ? value : null;
	}
}
