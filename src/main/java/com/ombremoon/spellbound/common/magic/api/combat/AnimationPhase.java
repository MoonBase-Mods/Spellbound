package com.ombremoon.spellbound.common.magic.api.combat;

import java.util.function.Function;

public enum AnimationPhase {
    START(AnimProperties.FrameData::startTick),
    ANTICIPATION(AnimProperties.FrameData::anticipationTick),
    DELAY(AnimProperties.FrameData::preDelayTick),
    ATTACK(AnimProperties.FrameData::attackTick),
    RECOVERY(AnimProperties.FrameData::recoveryTick),
    END(data -> Integer.MAX_VALUE);

    private final Function<AnimProperties.FrameData, Integer> frame;

    AnimationPhase(Function<AnimProperties.FrameData, Integer> frame) {
        this.frame = frame;
    }

    public int getTick(AnimProperties.FrameData data) {
        return this.frame.apply(data);
    }
}
