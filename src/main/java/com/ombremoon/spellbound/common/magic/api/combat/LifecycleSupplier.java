package com.ombremoon.spellbound.common.magic.api.combat;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.List;

public class LifecycleSupplier {
    private final List<LifecycleEntry> lifecycles = new ObjectArrayList<>();

    private LifecycleSupplier() {
    }

    public static LifecycleSupplier withLifecycle() {
        return new LifecycleSupplier();
    }

    public LifecycleSupplier defineLifecycle(AnimationLifecycle rule, AnimationPhase start, AnimationPhase end) {
        LifecycleEntry entry = new LifecycleEntry(rule, start, end);
        this.lifecycles.add(entry);
        return this;
    }

    protected List<LifecycleEntry> build() {
        return this.lifecycles;
    }

    protected record LifecycleEntry(AnimationLifecycle lifecycle, AnimationPhase start, AnimationPhase end) { }
}