package com.ombremoon.spellbound.common.magic.api.combat;

public class LifecycleDefinitions {
    public static final LifecycleSupplier ATTACK = LifecycleSupplier.withLifecycle()
            .defineLifecycle(AnimationLifecycle.START, AnimationPhase.START, AnimationPhase.DELAY)
            .defineLifecycle(AnimationLifecycle.MIDDLE, AnimationPhase.DELAY, AnimationPhase.ATTACK)
            .defineLifecycle(AnimationLifecycle.END, AnimationPhase.ATTACK, AnimationPhase.END);
}
