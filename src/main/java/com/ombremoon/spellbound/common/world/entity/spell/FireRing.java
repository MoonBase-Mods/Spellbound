package com.ombremoon.spellbound.common.world.entity.spell;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.ombremoon.spellbound.client.photon.EffectBuilder;
import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.DamageInstance;
import com.ombremoon.spellbound.common.init.SBDamageTypes;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.SpellPath;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.common.world.entity.SpellProjectile;
import com.ombremoon.spellbound.common.world.entity.VFXSpellEntity;
import com.ombremoon.spellbound.common.world.sound.SpellboundSounds;
import com.ombremoon.spellbound.common.world.spell.ruin.fire.FireRingSpell;
import com.ombremoon.spellbound.main.CommonClass;
import com.ombremoon.spellbound.util.SpellUtil;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FireRing extends VFXSpellEntity<FireRingSpell> {
    public static final EntityDataAccessor<Boolean> EXPANDING_PYRE = SynchedEntityData.defineId(FireRing.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RING_SCALE = SynchedEntityData.defineId(FireRing.class, EntityDataSerializers.FLOAT);
    private final Int2IntArrayMap entitiesInRing = new Int2IntArrayMap();

    public FireRing(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EXPANDING_PYRE, false);
        builder.define(RING_SCALE, 1.0F);
    }

    @Override
    protected EffectBuilder<?> getEffect() {
        double scale = this.isExpanded() ? 1.7 : 1;
        return EffectBuilder.Entity.of(this.getEffectLocation(), this.getId(), EntityEffectExecutor.AutoRotate.NONE)
                .setScale(scale, scale, scale)
                .setOffset(0, -1.65, 0);
    }

    @Override
    protected ResourceLocation getEffectLocation() {
        String vfx = "fire_ring";
        if (spell.isChoice(SBSkills.CONVERGING_INFERNO))
            vfx = "fire_ring_closing";
        return CommonClass.customLocation(vfx);
    }

    @Override
    public void tick() {
        super.tick();

        FireRingSpell spell = this.getOrCreateSpell();
        if (spell != null) {
            AABB ringBox = this.getBoundingBox();
            SpellContext context = spell.getContext();
            LivingEntity caster = context.getCaster();
            if (spell.isChoice(SBSkills.MOBILE_INFERNO)) {
                this.setPos(caster.position());
            }

            if (!this.level().isClientSide && spell.isChoice(SBSkills.CONVERGING_INFERNO)) {
                float scale = Math.max(0.0F, 1.0F - (float) this.tickCount / spell.getDuration());
                this.getEntityData().set(RING_SCALE, scale);
                if (scale == 0.0F) {
                    var list = spell.getAttackableEntities(this, 4.0F);
                    for (LivingEntity entity : list) {
                        spell.hurt(entity);
                    }

                    this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 0.8F);
                    this.discard();
                    return;
                }
            }

            List<Entity> list = this.level().getEntitiesOfClass(Entity.class, ringBox, this::entityInRing);
            for (Entity entity : list) {
                int id = entity.getId();
                if (!this.entitiesInRing.containsKey(id)) {
                    this.entitiesInRing.put(entity.getId(), entity.tickCount);

                    if (entity instanceof LivingEntity living) {
                        spell.addRingEffects(context, living, this);
                    }

                    if (context.hasSkill(SBSkills.ASHEN_AEGIS) && entity instanceof Projectile projectile && !spell.isAllied(projectile.getOwner())) {
                        this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("ash"), entity.getId(), EntityEffectExecutor.AutoRotate.NONE));
                        projectile.discard();

                    }
                }
            }

            Set<Integer> toRemove = new HashSet<>();
            for (int i : this.entitiesInRing.keySet()) {
                Entity entity = this.level().getEntity(i);
                if (entity == null || !entity.isAlive() || !this.entityInRing(entity)) {
                    toRemove.add(i);
                    if (entity instanceof LivingEntity living) {
                        spell.removeRingEffects(context, living);
                    }

                    if (context.hasSkill(SBSkills.IGNITION_COATING) && entity instanceof Projectile projectile && spell.isAllied(projectile.getOwner())) {
                        projectile.igniteForSeconds(3);

                        if (projectile instanceof SpellProjectile<?> spellProjectile && spellProjectile.getSpellType().getIdentifiablePath() == SpellPath.FIRE) {
                            AbstractSpell fireSpell = spellProjectile.getOrCreateSpell();
                            fireSpell.addDamageInstance(DamageInstance.of(SBDamageTypes.RUIN_FIRE, fireSpell.getBaseDamage()));
                        }
                    }
                }

                if (context.hasSkill(SBSkills.BACKDRAFT) && entity instanceof LivingEntity living && !toRemove.contains(i) && spell.canAttack(living)) {
                    this.containEntityInside(spell, living);
                }
            }

            toRemove.forEach(this.entitiesInRing::remove);
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (this.isExpanded()) {
            return EntityDimensions.scalable(11.0F * this.getEntityData().get(RING_SCALE), 2.0F);
        }

        EntityDimensions dimensions = super.getDimensions(pose);
        return EntityDimensions.scalable(dimensions.width() * this.getEntityData().get(RING_SCALE), dimensions.height());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (EXPANDING_PYRE.equals(key) || RING_SCALE.equals(key)) {
            this.refreshDimensions();
        }
    }

    public boolean entityNearRing(Entity entity) {
        double distSqr = this.distanceToSqr(entity);
        double radius = this.getBoundingBox().getXsize() / 2.0 - 1.0;
        return distSqr >= Mth.square(radius);
    }

    public boolean entityInRing(Entity entity) {
        AABB ringBox = this.getBoundingBox();
        Vec3 center = this.position();
        Vec3 entityPos = entity.position();
        double distSqr = entityPos.distanceToSqr(center);
        double radius = ringBox.getXsize() / 2.0;
        return distSqr < radius * radius && Math.abs(center.y - entityPos.y) < 2.5;
    }

    private void containEntityInside(FireRingSpell spell, LivingEntity entity) {
        AABB ringBox = this.getBoundingBox();
        Vec3 center = this.position();
        Vec3 entityPos = entity.position();
        double radius = ringBox.getXsize() / 2.0;
        double edgeThreshold = 0.5;
        double distSqr = entityPos.distanceToSqr(center);
        double innerEdgeRadius = Math.max(0.0, radius - edgeThreshold);
        if (distSqr < Mth.square(innerEdgeRadius) || Math.abs(center.y - entityPos.y) > 2.5) {
            return;
        }

        if (distSqr > 1.0E-7) {
            entity.knockback(0.65, entityPos.x - center.x, entityPos.z - center.z);
            spell.hurt(entity);
        }
    }

    public Set<Integer> getEntitiesInRing() {
        return this.entitiesInRing.keySet();
    }

    public boolean isExpanded() {
        return this.getEntityData().get(EXPANDING_PYRE);
    }

    public void setExpanded(boolean expanded) {
        this.getEntityData().set(EXPANDING_PYRE, expanded);
    }
}
