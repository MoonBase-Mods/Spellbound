package com.ombremoon.spellbound.common.magic.api.combat;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.List;

public class RuleSetSupplier {
    private final List<RuleEntry> rules = new ObjectArrayList<>();

    private RuleSetSupplier() {}

    public static RuleSetSupplier withRules() {
        return new RuleSetSupplier();
    }

    public RuleSetSupplier defineRule(AnimationRule rule, boolean value, AnimationPhase start, AnimationPhase end) {
        RuleEntry entry = new PhaseEntry(rule, value, start, end);
        this.rules.add(entry);
        return this;
    }

    public RuleSetSupplier defineRule(AnimationRule rule, boolean value, int startTick, int endTick) {
        RuleEntry entry = new TickEntry(rule, value, startTick, endTick);
        this.rules.add(entry);
        return this;
    }

    protected List<RuleEntry> build() {
        return this.rules;
    }

    private record TickEntry(AnimationRule rule, boolean value, int startTick, int endTick) implements RuleEntry {
        @Override
        public int getStartTick(FrameData data) {
            return this.startTick;
        }

        @Override
        public int getEndTick(FrameData data) {
            return this.endTick;
        }
    }

    private record PhaseEntry(AnimationRule rule, boolean value, AnimationPhase start, AnimationPhase end) implements RuleEntry {
        @Override
        public int getStartTick(FrameData data) {
            return this.start.getTick(data);
        }

        @Override
        public int getEndTick(FrameData data) {
            return this.end.getTick(data);
        }
    }

    protected interface RuleEntry {
        AnimationRule rule();

        boolean value();

        int getStartTick(FrameData data);

        int getEndTick(FrameData data);
    }
}
