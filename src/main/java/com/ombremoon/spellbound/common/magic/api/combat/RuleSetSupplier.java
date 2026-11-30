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
        RuleEntry entry = new RuleEntry(rule, value, start, end);
        this.rules.add(entry);
        return this;
    }

    protected List<RuleEntry> build() {
        return this.rules;
    }

    protected record RuleEntry(AnimationRule rule, boolean value, AnimationPhase start, AnimationPhase end) {}
}
