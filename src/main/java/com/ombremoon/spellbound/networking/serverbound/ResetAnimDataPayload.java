package com.ombremoon.spellbound.networking.serverbound;

import com.ombremoon.spellbound.main.CommonClass;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ResetAnimDataPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ResetAnimDataPayload> TYPE = new CustomPacketPayload.Type<>(CommonClass.customLocation("reset_anim_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResetAnimDataPayload> STREAM_CODEC = StreamCodec.unit(new ResetAnimDataPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
