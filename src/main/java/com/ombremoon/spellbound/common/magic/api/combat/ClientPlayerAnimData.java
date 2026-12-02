package com.ombremoon.spellbound.common.magic.api.combat;

import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import com.ombremoon.spellbound.networking.PayloadHandler;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public class ClientPlayerAnimData extends PlayerAnimData {

    public ClientPlayerAnimData(Player player) {
        super(player);
    }

    public Player getPlayer() {
        return this.player;
    }

    @Override
    public void tick() {
        if (this.currentAnimation != null && this.animationActive) {
            var controller = this.getController(this.currentAnimation);
            if (controller != null && controller.isActive()) {
                this.prevAnimationTick = this.currentAnimationTick;
                this.currentAnimationTick = controller.getAnimationTicks();
            } else {
                this.resetAnimData();
            }
        }

        PlayerAnimationController spellController = this.getController(SBAnimation.ACTION_ANIMATION);
        if (spellController != null) {
            if (!spellController.isActive() && spellController.getModifierCount() > 0) {
                spellController.removeAllModifiers();
            } else if (spellController.isActive()) {
                player.setYBodyRot(player.getYHeadRot());
                PayloadHandler.updateRotation(player.yBodyRot);
            }
        }
    }

    @Override
    public boolean playAnimation(SBAnimation animation, float animationSpeed) {
        PlayerAnimationController controller = this.getController(animation);
        if (controller != null) {
            if (!animation.canPlayAnotherAnimation() && controller.isPlayingTriggeredAnimation()) {
                return false;
            }

            this.initializeAnimData(animation);
            controller.addModifier(new SpeedModifier(animationSpeed), 0);
            controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, EasingType.EASE_IN_OUT_SINE), animation.animation(), !controller.isPlayingTriggeredAnimation());
            return true;
        }

        return false;
    }

    @Override
    public void stopAnimation(SBAnimation animation) {
        PlayerAnimationController controller = this.getController(animation);
        if (controller == null)
            return;

        if (isAnimationPlaying(animation)) {
            controller.stopTriggeredAnimation();
            this.resetAnimData();
        }
    }

    @Override
    public boolean isAnimationPlaying(SBAnimation animation) {
        PlayerAnimationController controller = this.getController(animation);
        return controller != null && controller.getCurrentAnimation() != null && controller.getCurrentAnimation().animation().getNameOrId().equals(animation.animation().getPath());
    }

    @Override
    public void resetAnimData() {
        super.resetAnimData();
        PayloadHandler.resetAnimData();
    }

    @Nullable
    private PlayerAnimationController getController(SBAnimation animation) {
        return this.getController(animation.type());
    }

    @Nullable
    private PlayerAnimationController getController(SBAnimation.Type type) {
        return this.getController(type.getAnimationLayer());
    }

    @Nullable
    private PlayerAnimationController getController(ResourceLocation layer) {
        return (PlayerAnimationController) PlayerAnimationAccess.getPlayerAnimationLayer((AbstractClientPlayer) this.player, layer);
    }
}
