package com.ombremoon.spellbound.common.world.spell.ruin.shock;

import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.AnimatedSpell;
import com.ombremoon.spellbound.common.magic.api.ChargeableSpell;
import com.ombremoon.spellbound.common.magic.api.buff.BuffCategory;
import com.ombremoon.spellbound.common.magic.api.buff.ModifierData;
import com.ombremoon.spellbound.common.magic.api.buff.SkillBuff;
import com.ombremoon.spellbound.common.magic.api.buff.SpellModifier;
import com.ombremoon.spellbound.common.magic.sync.SpellDataKey;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.spell.ruin.fire.FireRingSpell;
import com.ombremoon.spellbound.main.CommonClass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class ThunderclapSpell extends AnimatedSpell implements ChargeableSpell {
    public static final ResourceLocation POWERED_BOOTS_SPEED = CommonClass.customLocation("powered_boots_speed");
    public static final ResourceLocation POWERED_BOOTS_POTENCY = CommonClass.customLocation("powered_boots_potency");
    private static final SpellDataKey<Boolean> HAS_SHARD = SyncedSpellData.registerDataKey(ThunderclapSpell.class, SBDataTypes.BOOLEAN.get());
    private final List<Vec3> chainLocations = new ArrayList<>();
    private Vec3 dashLocation;
    private float damage;
    private int chainTicks;
    private int chainIndex;

    public static Builder<ThunderclapSpell> createThunderclapBuilder() {
        return createSimpleSpellBuilder(ThunderclapSpell.class)
                .duration(5)
                .manaCost(27)
                .castTime(5)
                .baseDamage(4.0F)
                .castCondition((context, thunderclapSpell) -> {
                    LivingEntity caster = context.getCaster();
                    Level level = context.getLevel();
                    double range = 15.0;
                    if (!context.hasSkill(SBSkills.LONG_SURGE))
                        range = 10.0;

                    if (context.hasSkill(SBSkills.CHARGED_PARTICLE))
                        range += thunderclapSpell.getCharges() * 3.3F;

                    Vec3 vec3 = null;
                    if (context.hasSkill(SBSkills.CHAIN_LIGHTNING) && context.useCatalyst(SBItems.STORM_SHARD.get())) {
                        var list = thunderclapSpell.getAttackableEntities(range);
                        if (!list.isEmpty()) {
                            thunderclapSpell.spellData.set(HAS_SHARD, true);
                            for (int i = 0; i < Math.min(list.size(), 3); i++) {
                                LivingEntity chainTarget = list.get(i);
                                Vec3 chainPos = thunderclapSpell.findTeleportLocation(level, caster, chainTarget);
                                thunderclapSpell.chainLocations.add(chainPos);
                            }
                        }
                    } else {
                        Entity target = context.getTarget();
                        if (context.hasSkill(SBSkills.LIGHTNING_ROD) && target != null) {
                            vec3 = thunderclapSpell.findTeleportLocation(level, caster, target);
                        } else {
                            vec3 = thunderclapSpell.findTeleportLocation(level, caster, (float) range, context.hasSkill(SBSkills.FREE_FLOWING));
                        }
                    }

                    if (vec3 != null || !thunderclapSpell.chainLocations.isEmpty()) {
                        thunderclapSpell.dashLocation = vec3;
                        return true;
                    }
                    return false;
                })
                .fullRecast(true);
    }

    public ThunderclapSpell() {
        super(SBSpells.THUNDERCLAP.get(), createThunderclapBuilder());
    }

    @Override
    public void registerSkillTooltips() {

    }

    @Override
    protected void defineSpellData(SyncedSpellData.Builder builder) {
        super.defineSpellData(builder);
        builder.define(HAS_SHARD, false);
    }

    @Override
    protected void onSpellStart(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide) {
            if (!this.chainLocations.isEmpty()) {
                this.dashLocation = this.chainLocations.getFirst();
            }

            this.hurtEntitiesAlongPath(context);
            caster.teleportTo(this.dashLocation.x, this.dashLocation.y, this.dashLocation.z);

            if (this.chainLocations.size() > 1) {
                this.chainTicks = 10;
                this.chainIndex++;
            } else {
                if (context.hasSkill(SBSkills.POWERED_BOOTS)) {
                    this.addSkillBuff(
                            caster,
                            SBSkills.POWERED_BOOTS,
                            POWERED_BOOTS_SPEED,
                            BuffCategory.BENEFICIAL,
                            SkillBuff.ATTRIBUTE_MODIFIER,
                            new ModifierData(Attributes.MOVEMENT_SPEED, new AttributeModifier(POWERED_BOOTS_SPEED, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
                            60
                    );
                    this.addSkillBuff(
                            caster,
                            SBSkills.POWERED_BOOTS,
                            POWERED_BOOTS_POTENCY,
                            BuffCategory.BENEFICIAL,
                            SkillBuff.SPELL_MODIFIER,
                            SpellModifier.POWERED_BOOTS,
                            60
                    );
                }
            }

            var list = this.getAttackableEntities(1.5);
            for (LivingEntity living : list) {
                if (context.hasSkill(SBSkills.OVERLOAD)) {
                    this.hurt(living, this.damage * 1.25F);
                }

                if (context.hasSkill(SBSkills.IONIZED_WAKE)) {
                    this.addSkillBuff(
                            living,
                            SBSkills.IONIZED_WAKE,
                            BuffCategory.HARMFUL,
                            SkillBuff.MOB_EFFECT,
                            new MobEffectInstance(SBEffects.STUNNED, 20),
                            20
                    );
                }
            }
        }
    }

    @Override
    protected void onSpellTick(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide && this.spellData.get(HAS_SHARD)) {
            if (this.chainTicks > 0) {
                this.chainTicks--;
            } else {
                this.dashLocation = this.chainLocations.get(this.chainIndex);
                this.hurtEntitiesAlongPath(context);
                caster.teleportTo(this.dashLocation.x, this.dashLocation.y, this.dashLocation.z);
                this.chainTicks = 10;
                this.chainIndex++;
            }

            if (this.chainLocations.size() <= this.chainIndex) {
                this.endSpell();
            }
        }
    }

    private void hurtEntitiesAlongPath(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        Vec3 origin = caster.position();
        Vec3 destination = this.dashLocation;
        Vec3 movement = destination.subtract(origin);
        AABB sweptBounds = caster.getBoundingBox().expandTowards(movement).inflate(3);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweptBounds)) {
            if (target == caster || !target.isAlive())
                continue;

            double halfWidth = caster.getBbWidth() / 2.0;
            double height = caster.getBbHeight();
            AABB targetBounds = target.getBoundingBox();
            if (context.hasSkill(SBSkills.MAGNETIC_PULL)) {
                Vec3 targetCenter = targetBounds.getCenter();
                double pathLengthSqr = movement.lengthSqr();
                double pathProgress = pathLengthSqr == 0 ? 0 : Mth.clamp(targetCenter.subtract(origin).dot(movement) / pathLengthSqr, 0, 1);
                Vec3 closestPathPoint = origin.add(movement.scale(pathProgress));
                Vec3 pullDirection = closestPathPoint.subtract(targetCenter);
                if (pullDirection.lengthSqr() <= 9 && pullDirection.lengthSqr() > 0) {
                    target.knockback(0.4, targetCenter.x - closestPathPoint.x, targetCenter.z - closestPathPoint.z);
                }
            }

            AABB expandedTargetBounds = new AABB(
                    targetBounds.minX - halfWidth,
                    targetBounds.minY - height,
                    targetBounds.minZ - halfWidth,
                    targetBounds.maxX + halfWidth,
                    targetBounds.maxY,
                    targetBounds.maxZ + halfWidth
            );

            if (expandedTargetBounds.clip(origin, destination).isPresent()) {
                this.damage = this.getBaseDamage();
                if (context.hasSkill(SBSkills.CHARGED_PARTICLE)) {
                    this.damage += this.getCharges() * 1.3F;
                }

                if (context.hasSkill(SBSkills.HYDROCHARGE) && target.isInWaterRainOrBubble()) {
                    this.damage *= 1.25F;
                }

                log(this.damage);
                this.hurt(target, this.damage);
            }
        }
    }

    @Override
    protected void onSpellStop(SpellContext context) {

    }

    @Override
    protected int getDuration(SpellContext context) {
        return this.spellData.get(HAS_SHARD) ? 60 : super.getDuration(context);
    }

    @Override
    public int getCastTime(SpellContext context) {
        return context.hasSkill(SBSkills.CHARGED_PARTICLE) ? 60 : super.getCastTime(context);
    }

    @Override
    public int maxCharges(SpellContext context) {
        return 3;
    }

    @Override
    public boolean canCharge(SpellContext context) {
        return context.hasSkill(SBSkills.CHARGED_PARTICLE);
    }

    @Override
    public boolean inTestingPhase() {
        return true;
    }
}
