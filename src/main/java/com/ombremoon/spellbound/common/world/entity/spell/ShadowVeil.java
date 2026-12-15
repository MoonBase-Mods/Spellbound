package com.ombremoon.spellbound.common.world.entity.spell;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Box;
import com.ombremoon.spellbound.client.photon.EffectBuilder;
import com.ombremoon.spellbound.client.photon.converter.ConfigBuilder;
import com.ombremoon.spellbound.client.photon.data.EmissionBuilder;
import com.ombremoon.spellbound.client.photon.data.NumberFunctionBuilder;
import com.ombremoon.spellbound.client.photon.data.ShapeBuilder;
import com.ombremoon.spellbound.client.photon.data.ShapeSettingBuilder;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.skills.SkillHolder;
import com.ombremoon.spellbound.common.world.entity.VFXSpellEntity;
import com.ombremoon.spellbound.common.world.spell.deception.ShadowVeilSpell;
import com.ombremoon.spellbound.main.CommonClass;
import com.ombremoon.spellbound.util.SpellUtil;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShadowVeil extends VFXSpellEntity<ShadowVeilSpell> {
    public static final ResourceLocation VFX = CommonClass.customLocation("shadow_veil");
    public static final EntityDataAccessor<Boolean> EXPANDING_SHADOWS = SynchedEntityData.defineId(ShadowVeil.class, EntityDataSerializers.BOOLEAN);
    private final Int2IntArrayMap entitiesInVeil = new Int2IntArrayMap();
    private final IntOpenHashSet fearedEntities = new IntOpenHashSet();
    private final IntOpenHashSet projectilesInVeil = new IntOpenHashSet();

    public ShadowVeil(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EXPANDING_SHADOWS, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            ShadowVeilSpell spell = this.getOrCreateSpell();
            if (spell != null) {
                AABB veilBox = this.getBoundingBox();
                SpellContext context = spell.getContext();
                LivingEntity caster = context.getCaster();
                List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, veilBox);
                for (LivingEntity living : list) {
                    int id = living.getId();
                    if (this.entitiesInVeil.containsKey(id) && spell.canAttack(living)) {
                        if (context.hasSkill(SBSkills.SAPPING_FEAR) && !this.fearedEntities.contains(id) && living.tickCount >= this.entitiesInVeil.get(id) + spell.getDuration() / 2) {
                            var handler = context.getSpellHandler();
                            handler.applyFearEffect(living, 40);
                            this.fearedEntities.add(id);
                        }
                    } else {
                        this.entitiesInVeil.put(living.getId(), living.tickCount);
                        spell.addVeilEffects(context, living);
                    }
                }

                if (context.hasSkill(SBSkills.WEIGHTED_VEIL)) {
                    List<Projectile> projectiles = this.level().getEntitiesOfClass(Projectile.class, veilBox, projectile -> {
                        Entity source = projectile.getOwner();
                        return source == null || !SpellUtil.IS_ALLIED.test(caster, source);
                    });
                    for (Projectile projectile : projectiles) {
                        int projectileId = projectile.getId();
                        if (!this.projectilesInVeil.contains(projectileId)) {
                            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(0.25F));
                            this.projectilesInVeil.add(projectileId);
                        }
                    }
                }

                Set<Integer> toRemove = new HashSet<>();
                for (int i : this.entitiesInVeil.keySet()) {
                    Entity entity = this.level().getEntity(i);
                    if (entity == null || !entity.isAlive() || !veilBox.intersects(entity.getBoundingBox())) {
                        toRemove.add(i);
                        if (entity instanceof LivingEntity living) {
                            spell.removeVeilEffects(context, living);
                        }
                    }

                    if (entity instanceof LivingEntity living && !toRemove.contains(i)) {
                        spell.tickVeilEffects(context, living);

                        if (context.hasSkill(SBSkills.SHADOW_DOMAIN) && entity instanceof LivingEntity) {
                            this.containEntityInside(living);
                        }
                    }
                }

                toRemove.forEach(this.entitiesInVeil::remove);
            }
        }
    }

    private void containEntityInside(LivingEntity entity) {
        AABB veilBox = this.getBoundingBox();
        AABB entityBox = entity.getBoundingBox();
        double edgeThreshold = 0.5;

        double distToMinX = entityBox.minX - veilBox.minX;
        double distToMaxX = veilBox.maxX - entityBox.maxX;
        double distToMinZ = entityBox.minZ - veilBox.minZ;
        double distToMaxZ = veilBox.maxZ - entityBox.maxZ;

        boolean nearEdge = (distToMinX >= -edgeThreshold && distToMinX <= edgeThreshold) ||
                           (distToMaxX >= -edgeThreshold && distToMaxX <= edgeThreshold) ||
                           (distToMinZ >= -edgeThreshold && distToMinZ <= edgeThreshold) ||
                           (distToMaxZ >= -edgeThreshold && distToMaxZ <= edgeThreshold);

        if (!nearEdge) return;
        
        Vec3 entityPos = entity.position();
        Vec3 veilCenter = veilBox.getCenter();
        
        double distX = entityPos.x - veilCenter.x;
        double distZ = entityPos.z - veilCenter.z;
        double distance = Math.sqrt(distX * distX + distZ * distZ);
        
        if (distance > 1.0E-7) {
            double knockbackStrength = 0.5;
            double knockbackX = (-distX / distance) * knockbackStrength;
            double knockbackZ = (-distZ / distance) * knockbackStrength;
            
            entity.push(knockbackX, 0, knockbackZ);
            entity.hurtMarked = true;
        }
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        if (this.isExpanded()) {
            if (this.customDimensions == null) {
                this.customDimensions = EntityDimensions.scalable(10.8f, 11.8f);
            }

            return this.customDimensions.makeBoundingBox(this.position());
        }

        return super.makeBoundingBox();
    }

    @Override
    protected EffectBuilder<?> getEffect() {
        int scale = this.isExpanded() ? 2 : 1;
        double offsetY = this.isExpanded() ? -3 : -4;
        var builder = EffectBuilder.Entity.of(VFX, this.getId(), EntityEffectExecutor.AutoRotate.NONE)
                .setOffset(0, offsetY, 0)
                .setScale(scale, scale, scale)
                .defineConfig(ConfigBuilder.Particle.of("particle_emitter", this.level().registryAccess())
                        .shape(ShapeSettingBuilder.of()
                                .shape(ShapeBuilder.Cube.create()
                                        .emitFrom(Box.Type.Volume))));

        if (this.isExpanded()) {
            builder.defineConfig(ConfigBuilder.Particle.of("particle_emitter", this.level().registryAccess())
                    .emission(EmissionBuilder.of()
                            .emissionRate(NumberFunctionBuilder.Constant.of().number(2.64F))));
        }

        return builder;
    }

    @Override
    protected ResourceLocation getEffectLocation() {
        return VFX;
    }

    public Set<Integer> getEntitiesInVeil() {
        return this.entitiesInVeil.keySet();
    }

    public boolean isExpanded() {
        return this.getEntityData().get(EXPANDING_SHADOWS);
    }

    public void setExpanded(boolean expanded) {
        this.getEntityData().set(EXPANDING_SHADOWS, expanded);
    }
}
