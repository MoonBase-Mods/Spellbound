package com.ombremoon.spellbound.common.magic.api.combat;


import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record FrameData(int startTick, int anticipationTick, int preDelayTick, int attackTick, int recoveryTick, int endTick) {
    public static final Codec<FrameData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.INT.fieldOf("startTick").forGetter(FrameData::startTick),
                    Codec.INT.fieldOf("anticipationTick").forGetter(FrameData::anticipationTick),
                    Codec.INT.fieldOf("preDelayTick").forGetter(FrameData::preDelayTick),
                    Codec.INT.fieldOf("attackTick").forGetter(FrameData::attackTick),
                    Codec.INT.fieldOf("recoveryTick").forGetter(FrameData::recoveryTick),
                    Codec.INT.fieldOf("endTick").forGetter(FrameData::recoveryTick)
            ).apply(instance, FrameData::new)
    );
    public static final StreamCodec<ByteBuf, FrameData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FrameData::startTick,
            ByteBufCodecs.VAR_INT, FrameData::anticipationTick,
            ByteBufCodecs.VAR_INT, FrameData::preDelayTick,
            ByteBufCodecs.VAR_INT, FrameData::attackTick,
            ByteBufCodecs.VAR_INT, FrameData::recoveryTick,
            ByteBufCodecs.VAR_INT, FrameData::endTick,
            FrameData::new
    );
    public static FrameData ZERO = new FrameData(0, 0, 0, 0, 0, 0);
}