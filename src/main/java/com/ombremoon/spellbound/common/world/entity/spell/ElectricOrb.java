package com.ombremoon.spellbound.common.world.entity.spell;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.ombremoon.spellbound.client.photon.EffectBuilder;
import com.ombremoon.spellbound.client.photon.effects.FireballEffect;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.buff.BuffCategory;
import com.ombremoon.spellbound.common.magic.api.buff.SkillBuff;
import com.ombremoon.spellbound.common.magic.api.buff.SpellModifier;
import com.ombremoon.spellbound.common.world.entity.VFXSpellProjectile;
import com.ombremoon.spellbound.common.world.spell.divine.SmiteSpell;
import com.ombremoon.spellbound.common.world.spell.ruin.shock.ElectricOrbSpell;
import com.ombremoon.spellbound.main.CommonClass;
import com.ombremoon.spellbound.util.math.SplineController;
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
import net.tslat.smartbrainlib.util.RandomUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ElectricOrb extends VFXSpellProjectile<ElectricOrbSpell> {
    private static final EntityDataAccessor<Integer> ANIMATION_TICKS = SynchedEntityData.defineId(ElectricOrb.class, EntityDataSerializers.INT);
    public static final ResourceLocation VFX = CommonClass.customLocation("electric_orb");
    @Nullable
    private Vec3 startPos;
    @Nullable
    private Vec3 targetPos;
    private int primeTick;
    private boolean isPrimed;

    public ElectricOrb(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected EffectBuilder<?> getEffect() {
        //double size = #is choice expanding field > everything but cubes
        return EffectBuilder.Entity.of(VFX, this.getId(), EntityEffectExecutor.AutoRotate.NONE);
    }

    @Override
    protected ResourceLocation getEffectLocation() {
        return VFX;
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

        ElectricOrbSpell spell = this.getOrCreateSpell();
        if (this.targetPos != null && this.getAnimationTicks() <= 15) {
            this.updateEasedPosition();
            this.incrementAnimationTicks();
        }

        if (spell != null) {
            SpellContext context = spell.getContext();
            if (context.hasSkill(SBSkills.FLOWING_CURRENT) && this.getAnimationTicks() >= 15 && this.getHomingTarget() == null) {
                this.findTarget(spell);
            }
        }

        super.tick();

        if (!this.level().isClientSide) {
            if (this.primeTick > 0) {
                this.primeTick--;
            } else if (this.isPrimed && spell != null) {
                spell.detonate(spell.getContext());
            }
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return super.canBeCollidedWith();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        if (!this.level().isClientSide) {
            ElectricOrbSpell orb = this.getOrCreateSpell();
            if (orb != null) {
                SpellContext context = orb.getContext();
                if (context.hasSkill(SBSkills.SHOCK_MINE) && target instanceof LivingEntity livingentity && orb.canAttack(livingentity)) {
                    orb.detonate(context);
                }

                if (context.hasSkill(SBSkills.ELECTRIC_ATTRACTION) && target instanceof ElectricOrb electricOrb && electricOrb.getOwner() == this.getOwner() && this.getSpellId() < electricOrb.getSpellId()) {
                    orb.detonate(context);
                    electricOrb.setDeltaMovement(Vec3.ZERO);
                    electricOrb.hurtMarked = true;
                }
            }
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected float getHomingSpeed() {
        return 0.1F;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return true;
    }

    private void findTarget(ElectricOrbSpell spell) {
        float radius = spell.getDetectionRadius(spell.getContext()) * 2;
        var list = spell.getAttackableEntities(this, radius);
        if (!list.isEmpty()) {
            LivingEntity target = list.get(this.random.nextInt(list.size()));
            this.setHomingTarget(target);
        }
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

    public void primeOrb() {
        this.isPrimed = true;
        this.primeTick = 10;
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
