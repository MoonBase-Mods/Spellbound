package com.ombremoon.spellbound.common.magic.api.combat;

import java.util.function.Function;

public enum AnimationPhase {
    START(FrameData::startTick),
    ANTICIPATION(FrameData::anticipationTick),
    DELAY(FrameData::preDelayTick),
    ATTACK(FrameData::attackTick),
    RECOVERY(FrameData::recoveryTick),
    END(data -> Integer.MAX_VALUE);

    private final Function<FrameData, Integer> frame;

    AnimationPhase(Function<FrameData, Integer> frame) {
        this.frame = frame;
    }

    public int getTick(FrameData data) {
        return this.frame.apply(data);
    }
}
