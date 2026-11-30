package com.ombremoon.spellbound.common.magic.api.combat;

import net.minecraft.util.StringRepresentable;

public enum AnimationRule implements StringRepresentable {
    CAN_PERFORM_ACTION("can_perform_action", false),
    SPELL_CAST("spell_cast", true),
    CAN_ATTACK("can_attack", true),
    CAN_MOVE("can_move", true),
    CAN_TURN("can_turn", true),
    INPUT_LOCK("input_lock", false),
    IS_ATTACKING("is_attacking", false);

    public static final StringRepresentableCodec<AnimationRule> CODEC = StringRepresentable.fromEnum(AnimationRule::values);

    private final String name;
    private final boolean defaultRule;

    AnimationRule(String name, boolean defaultRule) {
        this.name = name;
        this.defaultRule = defaultRule;
    }

    public boolean defaultRule() {
        return this.defaultRule;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
