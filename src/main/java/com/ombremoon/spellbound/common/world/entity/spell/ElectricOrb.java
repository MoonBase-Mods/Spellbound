package com.ombremoon.spellbound.common.world.entity.spell;

import com.ombremoon.spellbound.client.photon.EffectBuilder;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.world.entity.VFXSpellProjectile;
import com.ombremoon.spellbound.common.world.spell.divine.SmiteSpell;
import com.ombremoon.spellbound.common.world.spell.ruin.shock.ElectricOrbSpell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ElectricOrb extends VFXSpellProjectile<ElectricOrbSpell> {
    private static final EntityDataAccessor<Integer> ANIMATION_TICKS = SynchedEntityData.defineId(ElectricOrb.class, EntityDataSerializers.INT);
    @Nullable
    private Vec3 startPos;
    @Nullable
    private Vec3 targetPos;

    public ElectricOrb(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected EffectBuilder<?> getEffect() {
        return null;
    }

    @Override
    protected ResourceLocation getEffectLocation() {
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_TICKS, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("animationTicks", this.getAnimationTicks());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setAnimationTicks(compound.getInt("animationTicks"));
    }

    @Override
    public void tick() {
        if (this.startPos == null) {
            this.initializeAnimation();
        }

        if (this.targetPos != null && this.getAnimationTicks() <= 15) {
            this.updateEasedPosition();
            this.incrementAnimationTicks();
        }

        super.tick();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        if (!this.level().isClientSide && target instanceof LivingEntity livingentity) {
            ElectricOrbSpell orb = this.getOrCreateSpell();
            if (orb != null) {
                SpellContext context = orb.getContext();
                if (context.hasSkill(SBSkills.SHOCK_MINE) && orb.canAttack(livingentity)) {
                    this.detonate(orb);
                }
            }

            this.discard();
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    public void detonate(ElectricOrbSpell orb) {
        SpellContext context = orb.getContext();
        var list = orb.getAttackableEntities(this, orb.getDetectionRadius(context));
        for (LivingEntity entity : list) {
            orb.hurt(entity);
        }

        orb.endSpell();
    }

    private void initializeAnimation() {
        Entity owner = this.getSummoner();
        if (owner != null) {
            this.startPos = owner.getBoundingBox().getCenter();
            float yaw = owner.getYRot() * Mth.DEG_TO_RAD;
            Vec3 horizontalForward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            this.targetPos = this.startPos.add(horizontalForward.scale(2.0));
        }
    }

    private void updateEasedPosition() {
        if (this.startPos == null || this.targetPos == null) {
            return;
        }

        float progress = Math.min((float) this.getAnimationTicks() / 15, 1.0F);
        float easedProgress = this.easeOutQuad(progress);

        Vec3 easedPos = this.startPos.lerp(this.targetPos, easedProgress);
        this.setPos(easedPos);
    }

    private int getAnimationTicks() {
        return this.entityData.get(ANIMATION_TICKS);
    }

    private void setAnimationTicks(int ticks) {
        this.entityData.set(ANIMATION_TICKS, ticks);
    }

    private void incrementAnimationTicks() {
        this.setAnimationTicks(this.getAnimationTicks() + 1);
    }
}
