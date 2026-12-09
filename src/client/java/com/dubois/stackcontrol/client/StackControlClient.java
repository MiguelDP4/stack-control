package com.dubois.stackcontrol.client;

import com.dubois.stackcontrol.config.StackControlConfig;
import com.dubois.stackcontrol.core.StackSizeResolver;
import com.dubois.stackcontrol.network.StackControlSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class StackControlClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Receive stack rules synced from server / LAN host
		ClientPlayNetworking.registerGlobalReceiver(StackControlSyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					StackControlConfig.applyServerOverrideFromJson(payload.configJson());
					StackSizeResolver.rebuildCache();
				})
		);

		// Restore local config when disconnecting from a server / LAN world
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			StackControlConfig.clearServerOverride();
			StackSizeResolver.rebuildCache();
		});

		ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
			StackControlConfig cfg = StackControlConfig.get();
			if (cfg.showExactCountInTooltip && stack.getCount() >= 1_000) {
				lines.add(Component.translatable(
						"tooltip.stack-control.exact_count",
						StackCountFormatter.formatExact(stack.getCount()),
						StackCountFormatter.formatExact(stack.getMaxStackSize())
				).withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
