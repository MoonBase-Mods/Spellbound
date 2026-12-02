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
import java.util.Optional;

public record AnimProperties(List<FrameData> data, RuleSet rules, Optional<List<LifecycleDefinition>> lifecycle) {
    public static final Codec<AnimProperties> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    FrameData.CODEC.listOf().fieldOf("data").forGetter(AnimProperties::data),
                    RuleSet.CODEC.fieldOf("rules").forGetter(AnimProperties::rules),
                    LifecycleDefinition.CODEC.listOf().optionalFieldOf("lifecycle").forGetter(AnimProperties::lifecycle)
            ).apply(instance, AnimProperties::new)
    );
    public static final StreamCodec<FriendlyByteBuf, AnimProperties> STREAM_CODEC = StreamCodec.composite(
            FrameData.STREAM_CODEC.apply(ByteBufCodecs.list()), AnimProperties::data,
            RuleSet.STREAM_CODEC, AnimProperties::rules,
            ByteBufCodecs.optional(LifecycleDefinition.STREAM_CODEC.apply(ByteBufCodecs.list())), AnimProperties::lifecycle,
            AnimProperties::new
    );
    public static final AnimProperties EMPTY = new AnimProperties(List.of(), new RuleSet(new ArrayList<>()), Optional.empty());
    public static final AnimProperties DEFAULT = AnimProperties.withProperties()
            .frameData(0, 1, 2, 3, Integer.MAX_VALUE)
            .defineRules(AnimationRuleSets.ATTACK)
            .lifecycle(LifecycleDefinitions.ATTACK);

    public static AnimProperties withProperties() {
        return EMPTY.copy();
    }

    public AnimProperties frameData(int startTick, int anticipationTick, int preDelayTick, int attackTick, int recoveryTick, int endTick) {
        List<FrameData> dataSet = new ArrayList<>(this.data);
        dataSet.add(new FrameData(startTick, anticipationTick, preDelayTick, attackTick, recoveryTick, endTick));
        return new AnimProperties(dataSet, this.rules, this.lifecycle);
    }

    public AnimProperties frameData(int startTick, int anticipationTick, int preDelayTick, int attackTick, int recoveryTick) {
        return frameData(startTick, anticipationTick, preDelayTick, attackTick, recoveryTick, Integer.MAX_VALUE);
    }

    public AnimProperties frameData(int startTick, int anticipationTick, int attackTick, int recoveryTick) {
        return frameData(startTick, anticipationTick, anticipationTick, attackTick, recoveryTick);
    }

    public AnimProperties defineRules(RuleSetSupplier supplier) {
        RuleSet rules = new RuleSet(new ArrayList<>());
        for (var entry : supplier.build()) {
            rules.defineRule(this.data, entry);
        }

        return new AnimProperties(this.data, rules, this.lifecycle);
    }

    public AnimProperties lifecycle(LifecycleSupplier lifecycle) {
        List<LifecycleDefinition> list = new ArrayList<>();
        for (var entry : lifecycle.build()) {
            for (FrameData data : this.data) {
                int startTick = entry.start().getTick(data);
                int endTick = entry.end().getTick(data);
                list.add(new LifecycleDefinition(entry.lifecycle(), startTick, endTick));
            }
        }

        return new AnimProperties(this.data, this.rules, Optional.of(list));
    }

    private AnimProperties copy() {
        return new AnimProperties(this.data, this.rules, this.lifecycle);
    }

    protected record RuleDefinition(AnimationRule rule, boolean value, int startTick, int endTick) {
        public static final Codec<RuleDefinition> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        AnimationRule.CODEC.fieldOf("rule").forGetter(RuleDefinition::rule),
                        Codec.BOOL.fieldOf("value").forGetter(RuleDefinition::value),
                        Codec.INT.fieldOf("startTick").forGetter(RuleDefinition::startTick),
                        Codec.INT.fieldOf("endTick").forGetter(RuleDefinition::endTick)
                ).apply(instance, RuleDefinition::new)
        );
        public static final StreamCodec<FriendlyByteBuf, RuleDefinition> STREAM_CODEC = StreamCodec.composite(
                NeoForgeStreamCodecs.enumCodec(AnimationRule.class), RuleDefinition::rule,
                ByteBufCodecs.BOOL, RuleDefinition::value,
                ByteBufCodecs.VAR_INT, RuleDefinition::startTick,
                ByteBufCodecs.VAR_INT, RuleDefinition::endTick,
                RuleDefinition::new
        );

        public boolean withinTickRange(float tick) {
            return tick >= this.startTick && tick <= this.endTick;
        }
    }

    protected record LifecycleDefinition(AnimationLifecycle lifecycle, int startTick, int endTick) {
        public static final Codec<LifecycleDefinition> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        AnimationLifecycle.CODEC.fieldOf("lifecycle").forGetter(LifecycleDefinition::lifecycle),
                        Codec.INT.fieldOf("startTick").forGetter(LifecycleDefinition::startTick),
                        Codec.INT.fieldOf("endTick").forGetter(LifecycleDefinition::endTick)
                ).apply(instance, LifecycleDefinition::new)
        );
        public static final StreamCodec<FriendlyByteBuf, LifecycleDefinition> STREAM_CODEC = StreamCodec.composite(
                NeoForgeStreamCodecs.enumCodec(AnimationLifecycle.class), LifecycleDefinition::lifecycle,
                ByteBufCodecs.VAR_INT, LifecycleDefinition::startTick,
                ByteBufCodecs.VAR_INT, LifecycleDefinition::endTick,
                LifecycleDefinition::new
        );

        public boolean withinTickRange(float tick) {
            return tick >= this.startTick && tick <= this.endTick;
        }
    }

    protected record RuleSet(List<RuleDefinition> rules) {
        public static final Codec<RuleSet> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        RuleDefinition.CODEC.listOf().fieldOf("rules").forGetter(RuleSet::rules)
                ).apply(instance, RuleSet::new)
        );
        public static final StreamCodec<FriendlyByteBuf, RuleSet> STREAM_CODEC = StreamCodec.composite(
                RuleDefinition.STREAM_CODEC.apply(ByteBufCodecs.list()), RuleSet::rules,
                RuleSet::new
        );

        private void defineRule(List<FrameData> dataSet, RuleSetSupplier.RuleEntry entry) {
            for (FrameData data : dataSet) {
                int startTick = entry.getStartTick(data);
                int endTick = entry.getEndTick(data);
                this.rules.add(new RuleDefinition(entry.rule(), entry.value(), startTick, endTick));
            }
        }
    }
}
