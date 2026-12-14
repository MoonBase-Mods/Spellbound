package com.ombremoon.spellbound.common.magic.api.combat;

import com.ombremoon.spellbound.common.magic.api.Imbuement;
import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import com.ombremoon.spellbound.common.magic.api.buff.SpellEventListener;
import com.ombremoon.spellbound.common.magic.api.events.PlayerAttackEvent;
import com.ombremoon.spellbound.util.Loggable;
import com.ombremoon.spellbound.util.SpellUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import java.util.Optional;

public class PlayerAttackController implements Loggable {
    private final Player player;
    private final PlayerAnimData animData;
    private int comboCounter;
    private int ticksSinceLastAttack;

    public PlayerAttackController(Player player) {
        this.player = player;
        this.animData = player.level().isClientSide ? new ClientPlayerAnimData(player) : new ServerPlayerAnimData(player);
    }

    public boolean canExecuteAttack() {
        return !this.player.isSpectator() && this.animData.checkAnimationRule(AnimationRule.CAN_ATTACK);
    }

    public boolean attemptAttack() {
        if (this.canExecuteAttack()) {
            this.attack();
            return true;
        }

        return false;
    }

    private void attack() {
        Imbuement imbuement = Imbuement.getPriorityImbuement(this.player);
        if (this.player.isPassenger()) {

        } else {
            Optional<AttackMoveset> optional = imbuement.moveset();
            if (optional.isEmpty()) {
//                log("No moveset found for imbuement: " + imbuement.glint() + ", using default attack.");
                return;
            }

            AttackMoveset moveset = optional.get();
            int size = moveset.size();
            SBAnimation animation = moveset.getAnimation(Math.abs(comboCounter) % size);
            this.comboCounter = (this.comboCounter + 1) % size;

            if (animation != null) {
                this.animData.playAnimation(animation, 1.0F);
                this.ticksSinceLastAttack = 0;
            }
        }
    }

    public void tick() {
        this.animData.tick();

        if (!this.player.level().isClientSide) {
            if (this.animData.checkAnimationRule(AnimationRule.CAN_ATTACK)) {
                this.ticksSinceLastAttack++;
            }
        }

        if (this.ticksSinceLastAttack > 16 && this.comboCounter > 0) {
            this.comboCounter = 0;
        }
    }

    public PlayerAnimData getAnimData() {
        return this.animData;
    }
}
