package com.ombremoon.spellbound.common.magic.api.combat;

public class AnimationRuleSets {
    public static final RuleSetSupplier ATTACK = RuleSetSupplier.withRules()
            .defineRule(AnimationRule.CAN_PERFORM_ACTION, false, AnimationPhase.START, AnimationPhase.ATTACK)
            .defineRule(AnimationRule.CAN_MOVE, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.CAN_ATTACK, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.SPELL_CAST, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.INPUT_LOCK, true, AnimationPhase.START, AnimationPhase.END)
            .defineRule(AnimationRule.IS_ATTACKING, true, AnimationPhase.DELAY, AnimationPhase.ATTACK)
            .defineRule(AnimationRule.CAN_TURN, false, AnimationPhase.ATTACK, AnimationPhase.END);

    public static final RuleSetSupplier SPECIAL_ATTACK = RuleSetSupplier.withRules()
            .defineRule(AnimationRule.CAN_PERFORM_ACTION, false, AnimationPhase.START, AnimationPhase.ATTACK)
            .defineRule(AnimationRule.CAN_MOVE, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.CAN_ATTACK, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.SPELL_CAST, false, AnimationPhase.START, AnimationPhase.RECOVERY)
            .defineRule(AnimationRule.INPUT_LOCK, true, AnimationPhase.START, AnimationPhase.END)
            .defineRule(AnimationRule.CAN_TURN, false, AnimationPhase.ANTICIPATION, AnimationPhase.END)
            .defineRule(AnimationRule.IS_ATTACKING, true, AnimationPhase.DELAY, AnimationPhase.ATTACK);
}
