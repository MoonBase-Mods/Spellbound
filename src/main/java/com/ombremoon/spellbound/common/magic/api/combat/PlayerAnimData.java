package com.ombremoon.spellbound.common.magic.api.combat;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class PlayerAnimData implements AnimData {
    protected final Player player;
    protected final Multimap<AnimationRule, AnimProperties.RuleDefinition> rules = ArrayListMultimap.create();
    protected final List<AnimProperties.LifecycleDefinition> lifecycles = new ObjectArrayList<>();
    protected SBAnimation currentAnimation;
    protected float currentAnimationTick;
    protected float prevAnimationTick;
    protected boolean animationActive;
    protected final List<FrameData> frames = new ObjectArrayList<>();

    protected PlayerAnimData(Player player) {
        this.player = player;
    }

    public void initializeAnimData(SBAnimation animation) {
        this.resetAnimDataInternal();
        this.currentAnimation = animation;
        this.currentAnimationTick = 0;
        this.animationActive = true;

        AnimProperties properties = animation.properties();
        this.frames.addAll(properties.data());
        for (var definition : properties.rules().rules()) {
            this.rules.put(definition.rule(), definition);
        }

        var optional = properties.lifecycle();
        if (optional.isPresent()) {
            var list = optional.get();
            this.lifecycles.addAll(list);
        }
    }

    public void resetAnimData() {
        this.resetAnimDataInternal();
    }

    private void resetAnimDataInternal() {
        this.currentAnimation = null;
        this.currentAnimationTick = 0;
        this.animationActive = false;
        this.frames.clear();
        this.rules.clear();
        this.lifecycles.clear();
    }

    public boolean checkAnimationRule(AnimationRule rule) {
        return this.checkAnimationRule(rule, this.currentAnimationTick);
    }

    public boolean checkPrevAnimationRule(AnimationRule rule) {
        return this.checkAnimationRule(rule, this.prevAnimationTick);
    }

    private boolean checkAnimationRule(AnimationRule rule, float tick) {
        var definitions = this.rules.get(rule);
        for (var definition : definitions) {
            if (this.isActive() && definition.withinTickRange(tick)) {
                return definition.value();
            }
        }

        return rule.defaultRule();
    }

    protected FrameData getFrame(float tick) {
        FrameData frame = null;
        for (var frameData : this.frames) {
            frame = frameData;

            if (frameData.recoveryTick() > tick) {
                break;
            }
        }

        return frame;
    }

    protected int getLifecycleOrder(float tick) {
        AnimationLifecycle lifecycle = this.getLifecycle(tick);
        return lifecycle != null ? lifecycle.getOrder() : 0;
    }

    @Nullable
    protected AnimationLifecycle getLifecycle(float tick) {
        for (var definition : this.lifecycles) {
            if (definition.withinTickRange(tick)) {
                return definition.lifecycle();
            }
        }

        return null;
    }

    public boolean isActive() {
        return this.currentAnimation != null && this.animationActive;
    }

    public Player getPlayer() {
        return this.player;
    }
}
