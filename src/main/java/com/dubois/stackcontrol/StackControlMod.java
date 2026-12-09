package com.dubois.stackcontrol;

import com.dubois.stackcontrol.config.StackControlConfig;
import com.dubois.stackcontrol.core.StackSizeResolver;
import com.dubois.stackcontrol.network.StackControlSyncPayload;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StackControlMod implements ModInitializer {
	public static final String MOD_ID = "stack-control";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		StackControlConfig.load();
		StackSizeResolver.rebuildCache();

		// Register S2C config sync payload
		PayloadTypeRegistry.clientboundPlay().register(
				StackControlSyncPayload.TYPE,
				StackControlSyncPayload.STREAM_CODEC
		);

		// Sync server stack rules automatically when any player joins
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				sendConfigToPlayer(handler.player)
		);

		// Re-evaluate tag-based overrides whenever tags load or reload
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> StackSizeResolver.rebuildCache());

		// Register /stackcontrol reload and /stackcontrol inspect
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("stackcontrol")
					.then(Commands.literal("reload")
							.executes(ctx -> {
								StackControlConfig.load();
								StackSizeResolver.rebuildCache();
								broadcastConfig(ctx.getSource().getServer());
								ctx.getSource().sendSuccess(
										() -> Component.translatable(
												"command.stack-control.reloaded",
												StackControlConfig.getConfigPath().getFileName().toString()
										),
										true
								);
								return Command.SINGLE_SUCCESS;
							}))
					.then(Commands.literal("inspect")
							.executes(ctx -> {
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								ItemStack held = player.getMainHandItem();
								if (held.isEmpty()) {
									ctx.getSource().sendFailure(
											Component.translatable("command.stack-control.hold_item"));
									return 0;
								}
								String info = StackSizeResolver.describeResolution(held.typeHolder());
								ctx.getSource().sendSuccess(() -> Component.literal("[Stack Control] " + info), false);
								return Command.SINGLE_SUCCESS;
							}))
			);
		});

		LOGGER.info("Stack Control initialized (max limit: {})", StackControlConfig.get().getEffectiveMaxLimit());
	}

	public static void sendConfigToPlayer(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, StackControlSyncPayload.TYPE)) {
			ServerPlayNetworking.send(player, new StackControlSyncPayload(StackControlConfig.toSyncJson()));
		}
	}

	public static void broadcastConfig(MinecraftServer server) {
		if (server == null) {
			return;
		}
		StackControlSyncPayload payload = new StackControlSyncPayload(StackControlConfig.toSyncJson());
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(player, StackControlSyncPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
