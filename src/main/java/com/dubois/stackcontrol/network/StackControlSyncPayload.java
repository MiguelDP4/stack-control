package com.dubois.stackcontrol.network;

import com.dubois.stackcontrol.StackControlMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record StackControlSyncPayload(String configJson) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<StackControlSyncPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(StackControlMod.MOD_ID, "config_sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, StackControlSyncPayload> STREAM_CODEC =
			StreamCodec.composite(
					ByteBufCodecs.STRING_UTF8,
					StackControlSyncPayload::configJson,
					StackControlSyncPayload::new
			);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
