package com.ombremoon.spellbound.common.world.entity;

import com.ombremoon.spellbound.common.init.SBDamageTypes;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.common.world.SpellDamageSource;
import com.ombremoon.spellbound.util.Loggable;
import com.ombremoon.spellbound.util.SpellUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public interface ISpellEntity<T extends AbstractSpell> extends IVFXEntity, Loggable {

    default Entity getEntity() {
        return (Entity) this;
    }

    default EntityType<?> entityType() {
        return this.getEntity().getType();
    }

    void setSpell(@NotNull AbstractSpell spell);

    T getOrCreateSpell();

    Entity getSummoner();

    boolean isSpellCast();

    default boolean requiresSpellToPersist() {
        return true;
    }

    default SpellDamageSource spellDamageSource(Level level) {
        return SpellUtil.damageSource(level, SBDamageTypes.SB_GENERIC, this.getSummoner(), this.getEntity());
    }

    default boolean hurt(Entity entity, DamageSource source, float amount) {
        T spell = this.getOrCreateSpell();
        return spell != null && entity instanceof LivingEntity living ? spell.hurt(this.getEntity(), living, source, amount) : entity.hurt(source, amount);
    }

    default float easeOutQuad(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t);
    }
}
