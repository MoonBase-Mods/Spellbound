package com.ombremoon.spellbound.common.magic.api.combat;

import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import com.ombremoon.spellbound.util.Loggable;

public interface AnimData extends Loggable {

    void tick();

    boolean playAnimation(SBAnimation animation, float animationSpeed);

    void stopAnimation(SBAnimation animation);

    boolean isAnimationPlaying(SBAnimation animation);
}
