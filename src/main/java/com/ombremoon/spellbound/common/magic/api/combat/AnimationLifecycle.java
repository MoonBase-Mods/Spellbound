package com.ombremoon.spellbound.common.magic.api.combat;

import net.minecraft.util.StringRepresentable;

public enum AnimationLifecycle implements StringRepresentable {
    START("start", 1),
    MIDDLE("middle", 2),
    END("end", 3);

    public static final StringRepresentableCodec<AnimationLifecycle> CODEC = StringRepresentable.fromEnum(AnimationLifecycle::values);
    private final String name;
    private final int order;

    AnimationLifecycle(String name, int order) {
        this.name = name;
        this.order = order;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public int getOrder() {
        return this.order;
    }
}
