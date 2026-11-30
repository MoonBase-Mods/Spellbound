package com.ombremoon.spellbound.common.magic.api.combat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.ArrayList;
import java.util.List;

public record AnimProperties(FrameData data, RuleSet rules) {
    public static final Codec<AnimProperties> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    FrameData.CODEC.fieldOf("data").forGetter(AnimProperties::data),
                    RuleSet.CODEC.fieldOf("rules").forGetter(AnimProperties::rules)
            ).apply(instance, AnimProperties::new)
    );
    public static final StreamCodec<FriendlyByteBuf, AnimProperties> STREAM_CODEC = StreamCodec.composite(
            FrameData.STREAM_CODEC, AnimProperties::data,
            RuleSet.STREAM_CODEC, AnimProperties::rules,
            AnimProperties::new
    );
    public static final AnimProperties EMPTY = new AnimProperties(FrameData.ZERO, new RuleSet(new ArrayList<>()));

    public static AnimProperties withProperties() {
        return EMPTY;
    }

    public AnimProperties frameData(int startTick, int anticipationTick, int preDelayTick, int attackTick, int recoveryTick) {
        FrameData data = new FrameData(startTick, anticipationTick, preDelayTick, attackTick, recoveryTick);
        return new AnimProperties(data, this.rules);
    }

    public AnimProperties frameData(int startTick, int anticipationTick, int attackTick, int recoveryTick) {
        return frameData(startTick, anticipationTick, anticipationTick, attackTick, recoveryTick);
    }

    public AnimProperties defineRules(RuleSetSupplier supplier) {
        for (var entry : supplier.build()) {
            this.defineRule(entry.rule(), entry.value(), entry.start(), entry.end());
        }

        return this;
    }

    private AnimProperties defineRule(AnimationRule rule, boolean value, AnimationPhase start, AnimationPhase end) {
        this.rules.defineRule(this.data, rule, value, start, end);
        return this;
    }

    public record FrameData(int startTick, int anticipationTick, int preDelayTick, int attackTick, int recoveryTick) {
        public static final Codec<FrameData> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        Codec.INT.fieldOf("startTick").forGetter(FrameData::startTick),
                        Codec.INT.fieldOf("anticipationTick").forGetter(FrameData::anticipationTick),
                        Codec.INT.fieldOf("preDelayTick").forGetter(FrameData::preDelayTick),
                        Codec.INT.fieldOf("attackTick").forGetter(FrameData::attackTick),
                        Codec.INT.fieldOf("recoveryTick").forGetter(FrameData::recoveryTick)
                ).apply(instance, FrameData::new)
        );
        public static final StreamCodec<ByteBuf, FrameData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FrameData::startTick,
                ByteBufCodecs.VAR_INT, FrameData::anticipationTick,
                ByteBufCodecs.VAR_INT, FrameData::preDelayTick,
                ByteBufCodecs.VAR_INT, FrameData::attackTick,
                ByteBufCodecs.VAR_INT, FrameData::recoveryTick,
                FrameData::new
        );
        public static FrameData ZERO = new FrameData(0, 0, 0, 0, 0);
    }

    public record RuleDefinition(AnimationRule rule, boolean value, int startTick, int endTick) {
        public static final Codec<RuleDefinition> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        AnimationRule.CODEC.fieldOf("rule").forGetter(RuleDefinition::rule),
                        Codec.BOOL.fieldOf("value").forGetter(RuleDefinition::value),
                        Codec.INT.fieldOf("startTick").forGetter(RuleDefinition::startTick),
                        Codec.INT.fieldOf("value").forGetter(RuleDefinition::endTick)
                ).apply(instance, RuleDefinition::new)
        );
        public static final StreamCodec<FriendlyByteBuf, RuleDefinition> STREAM_CODEC = StreamCodec.composite(
                NeoForgeStreamCodecs.enumCodec(AnimationRule.class), RuleDefinition::rule,
                ByteBufCodecs.BOOL, RuleDefinition::value,
                ByteBufCodecs.VAR_INT, RuleDefinition::startTick,
                ByteBufCodecs.VAR_INT, RuleDefinition::endTick,
                RuleDefinition::new
        );

        public boolean withinTickRange(int tick) {
            return tick >= this.startTick && tick <= this.endTick;
        }
    }

    private record RuleSet(List<RuleDefinition> rules) {
        public static final Codec<RuleSet> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        RuleDefinition.CODEC.listOf().fieldOf("rules").forGetter(RuleSet::rules)
                ).apply(instance, RuleSet::new)
        );
        public static final StreamCodec<FriendlyByteBuf, RuleSet> STREAM_CODEC = StreamCodec.composite(
                RuleDefinition.STREAM_CODEC.apply(ByteBufCodecs.list()), RuleSet::rules,
                RuleSet::new
        );

        private void defineRule(FrameData data, AnimationRule rule, boolean value, AnimationPhase start, AnimationPhase end) {
            int startTick = start.getTick(data);
            int endTick = end.getTick(data);
            this.rules.add(new RuleDefinition(rule, value, startTick, endTick));
        }
    }
}
