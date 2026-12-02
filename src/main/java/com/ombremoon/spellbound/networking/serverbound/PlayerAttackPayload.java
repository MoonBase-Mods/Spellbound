package com.ombremoon.spellbound.networking.serverbound;

import com.ombremoon.spellbound.main.CommonClass;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PlayerAttackPayload() implements CustomPacketPayload {
    public static final Type<PlayerAttackPayload> TYPE = new Type<>(CommonClass.customLocation("player_attack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAttackPayload> STREAM_CODEC = StreamCodec.unit(new PlayerAttackPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
