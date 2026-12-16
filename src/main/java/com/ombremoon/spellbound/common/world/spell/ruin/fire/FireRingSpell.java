package com.ombremoon.spellbound.common.world.spell.ruin.fire;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.DamageInstance;
import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.AnimatedSpell;
import com.ombremoon.spellbound.common.magic.api.RadialSpell;
import com.ombremoon.spellbound.common.magic.api.buff.*;
import com.ombremoon.spellbound.common.magic.sync.SpellDataKey;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.entity.spell.FireRing;
import com.ombremoon.spellbound.main.CommonClass;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FireRingSpell extends AnimatedSpell implements RadialSpell {
    public static final ResourceLocation SEARING_CRUCIBLE = CommonClass.customLocation("searing_crucible");
    public static final ResourceLocation VOLCANIC_RIPOSTE = CommonClass.customLocation("volcanic_riposte");
    public static double size = 1;
    public static String vfx = "fire_ring";
    private static final SpellDataKey<Integer> RING_ID = SyncedSpellData.registerDataKey(FireRingSpell.class, SBDataTypes.INT.get());
    private Vec3 ringCenter;
    private boolean hasShard;

    public static Builder<FireRingSpell> createFireRingBuilder() {
        return createSimpleSpellBuilder(FireRingSpell.class)
                .duration(1200)
                .baseDamage(4.0F)
                .fullRecast(true)
                .castCondition((context, spell) -> context.getCaster().onGround());
    }

    public FireRingSpell() {
        super(SBSpells.FIRE_RING.get(), createFireRingBuilder());
    }

    @Override
    public void registerSkillTooltips() {

    }

    @Override
    protected void defineSpellData(SyncedSpellData.Builder builder) {
        super.defineSpellData(builder);
        builder.define(RING_ID, 0);
    }

    @Override
    protected void onSpellStart(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            if (this.ringCenter == null) {
                if (context.isChoice(SBSkills.DIRECTED_BLAZE)) {
                    Vec3 vec3 = this.getSpawnVec();
                    this.ringCenter = vec3 == null ? caster.position() : vec3;
                } else {
                    this.ringCenter = caster.position();
                }
            }

            this.summonEntity(context, SBEntities.FIRE_RING.get(), this.ringCenter, ring -> {
                if (context.hasSkill(SBSkills.EXPANDING_PYRE)) {
                    ring.setExpanded(true);
                    vfx = "blessing_cast_closing";
                    size = 1.7;
                }


                this.setRing(ring);
            });

            if (context.useCatalyst(SBItems.SMOLDERING_SHARD.get())) {
                this.hasShard = true;
            }

            level.playSound(null, BlockPos.containing(this.ringCenter), SoundEvents.FIRECHARGE_USE,
                    SoundSource.PLAYERS, 0.6F, 0.6F);
            this.triggerSpellFX(EffectData.Block.of(CommonClass.customLocation(vfx), BlockPos.containing(this.ringCenter)).setScale(size,size,size).setOffset(0, 0.1, 0));
        }
    }

    @Override
    protected void onSpellStop(SpellContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            FireRing ring = this.getRing(level);
            if (ring == null)
                return;

            for (int i : ring.getEntitiesInRing()) {
                Entity entity = level.getEntity(i);
                if (entity instanceof LivingEntity living) {
                    this.removeRingEffects(context, living);
                }
            }

            ring.discard();
            removeSpellFX(CommonClass.customLocation("fire_ring"));
        }
    }

    @Override
    protected int getDuration(SpellContext context) {
        return this.isChoice(SBSkills.CONVERGING_INFERNO) ? 60 : super.getDuration(context);
    }

    public void addRingEffects(SpellContext context, LivingEntity entity, FireRing ring) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            if (this.isCaster(entity) && context.hasSkillReady(SBSkills.REKINDLED_FLAMES)) {
                this.setRemainingTicks(this.getDuration());
                this.addCooldown(SBSkills.REKINDLED_FLAMES.value(), 400);
            }

            if (this.isAllied(entity)) {
                this.addSkillBuff(
                        entity,
                        SBSkills.FIRE_RING,
                        BuffCategory.BENEFICIAL,
                        SkillBuff.SPELL_MODIFIER,
                        SpellModifier.FIRE_RING
                );

                if (this.hasShard && context.hasSkill(SBSkills.VOLCANIC_RIPOSTE)) {
                    this.addEventBuff(
                            entity,
                            SBSkills.VOLCANIC_RIPOSTE,
                            BuffCategory.BENEFICIAL,
                            SpellEventListener.Events.PLAYER_SWING,
                            VOLCANIC_RIPOSTE,
                            swing -> {
                                Vec3 viewVector = entity.getViewVector(1.0F);
                                viewVector = viewVector.subtract(0, viewVector.y, 0).normalize();
                                Vec3 toCenter = this.ringCenter.subtract(entity.position()).normalize();
                                if (ring.entityInRing(entity) && ring.entityNearRing(entity) && toCenter.dot(viewVector) < -0.35D) {
                                    FireballSpell spell = SBSpells.FIREBALL.get().createSpellWithData(entity);
                                    spell.addDamageInstance(DamageInstance.of(SBDamageTypes.RUIN_FIRE, (float) swing.getPlayer().getAttributeValue(Attributes.ATTACK_DAMAGE)));
                                    spell.shootProjectile(context, SBEntities.FIREBALL.get(), 1.5F, 1.0F);
                                }
                            }
                    );
                }
            } else if (this.canAttack(entity)) {
                if (context.hasSkill(SBSkills.SEARING_CRUCIBLE)) {
                    this.addSkillBuff(
                            entity,
                            SBSkills.SEARING_CRUCIBLE,
                            BuffCategory.HARMFUL,
                            SkillBuff.ATTRIBUTE_MODIFIER,
                            new ModifierData(SBAttributes.FIRE_SPELL_RESIST, new AttributeModifier(SEARING_CRUCIBLE, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL))
                    );
                }
            }
        }
    }

    public void removeRingEffects(SpellContext context, LivingEntity entity) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            if (this.isAllied(entity)) {
                this.removeSkillBuff(entity, SBSkills.FIRE_RING);
                this.removeSkillBuff(entity, SBSkills.VOLCANIC_RIPOSTE);
            } else if (this.canAttack(entity)) {
                this.removeSkillBuff(entity, SBSkills.SEARING_CRUCIBLE);
            }
        }
    }

    public void setRing(FireRing ring) {
        this.spellData.set(RING_ID, ring.getId());
    }

    public FireRing getRing(Level level) {
        if (this.spellData.get(RING_ID) == null) return null;
        return (FireRing) level.getEntity(this.spellData.get(RING_ID));
    }

    @Override
    public boolean inTestingPhase() {
        return true;
    }
}
