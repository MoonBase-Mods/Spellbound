package com.ombremoon.spellbound.common.magic.api.combat;

import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import com.ombremoon.spellbound.networking.PayloadHandler;
import com.ombremoon.spellbound.util.SpellUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class ServerPlayerAnimData extends PlayerAnimData {

    public ServerPlayerAnimData(Player player) {
        super(player);
    }

    public Player getPlayer() {
        return this.player;
    }

    @Override
    public void tick() {
        if (this.isActive()) {
//            this.tryAttack();
            this.prevAnimationTick = this.currentAnimationTick;
            this.currentAnimationTick++;
        }
    }

    private void tryAttack() {
        boolean wasAttacking = this.checkPrevAnimationRule(AnimationRule.IS_ATTACKING);
        boolean isAttacking = this.checkAnimationRule(AnimationRule.IS_ATTACKING);
        int lastOrder = this.getLifecycleOrder(this.prevAnimationTick);
        int currentOrder = this.getLifecycleOrder(this.currentAnimationTick);
        FrameData data = this.getFrame(this.currentAnimationTick);
        if (wasAttacking || isAttacking || (lastOrder <= 2 && currentOrder > 2)) {
            if (!wasAttacking || (data != this.getFrame(this.prevAnimationTick) && (isAttacking || (lastOrder <= 2 && currentOrder > 2)))) {
//                log("Test");
            }

            //hurt entities
            var handler = SpellUtil.getSpellHandler(player);
            Entity entity = handler.getTargetEntity();
            if (entity != null)
                player.attack(handler.getTargetEntity());
        }
    }



    @Override
    public boolean playAnimation(SBAnimation animation, float animationSpeed) {
        this.initializeAnimData(animation);
        PayloadHandler.handleAnimation(this.player, animation, animationSpeed, false);
        return true;
    }

    @Override
    public void stopAnimation(SBAnimation animation) {
        this.resetAnimData();
        PayloadHandler.handleAnimation(this.player, animation, 0.0F, true);
    }

    @Override
    public boolean isAnimationPlaying(SBAnimation animation) {
        return this.currentAnimation != null && this.currentAnimation.equals(animation) && this.animationActive;
    }
}
