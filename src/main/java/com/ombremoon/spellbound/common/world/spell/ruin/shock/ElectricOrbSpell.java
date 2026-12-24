package com.ombremoon.spellbound.common.world.spell.ruin.shock;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.init.SBDataTypes;
import com.ombremoon.spellbound.common.init.SBEntities;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.init.SBSpells;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.AnimatedSpell;
import com.ombremoon.spellbound.common.magic.api.ChargeableSpell;
import com.ombremoon.spellbound.common.magic.api.buff.BuffCategory;
import com.ombremoon.spellbound.common.magic.api.buff.SkillBuff;
import com.ombremoon.spellbound.common.magic.api.buff.SpellModifier;
import com.ombremoon.spellbound.common.magic.sync.SpellDataKey;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.entity.spell.ElectricOrb;
import com.ombremoon.spellbound.common.world.entity.spell.FireRing;
import com.ombremoon.spellbound.main.CommonClass;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public class ElectricOrbSpell extends AnimatedSpell implements ChargeableSpell {
    private static final SpellDataKey<Integer> ORB_ID = SyncedSpellData.registerDataKey(ElectricOrbSpell.class, SBDataTypes.INT.get());
    private float damage;
    private int shockTick;
    private int numShocks;
    private boolean hasResonance;

    public static Builder<ElectricOrbSpell> createElectricOrbBuilder() {
        return createSimpleSpellBuilder(ElectricOrbSpell.class)
                .duration(200);
    }

    public ElectricOrbSpell() {
        super(SBSpells.ELECTRIC_ORB.get(), createElectricOrbBuilder());
    }

    @Override
    public void registerSkillTooltips() {

    }

    @Override
    protected void defineSpellData(SyncedSpellData.Builder builder) {
        super.defineSpellData(builder);
        builder.define(ORB_ID, 0);
    }

    @Override
    protected void onSpellStart(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide) {

            if (context.hasSkill(SBSkills.DISCHARGE) && context.isRecast() && context.getTarget() instanceof ElectricOrb orb && orb.getOwner() == caster) {
                this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("stormstrike_impact"), orb.getId(), EntityEffectExecutor.AutoRotate.NONE)
                        .setOffset(0, 0.1, 0).setScale(1.5,1.5,1.5));
                orb.primeOrb();
                return;
            } else {
                this.summonEntity(context, SBEntities.ELECTRIC_ORB.get(), caster.getBoundingBox().getCenter(), this::setOrb);
            }

            this.damage = this.getBaseDamage();
        }
    }


    @Override
    protected void onSpellTick(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide) {
            ElectricOrb orb = this.getOrb(level);
            if (orb != null) {
                float radius = this.getDetectionRadius(context);
                List<Entity> list = level.getEntities(orb, this.getInflatedBB(orb, radius));
                for (Entity entity : list) {
                    if (entity instanceof LivingEntity livingEntity && this.canAttack(livingEntity)) {
                        if (this.shockTick <= 0 && this.hurt(livingEntity, this.damage)) {
                            if (context.hasSkill(SBSkills.CONDUCTORS_DIVIDEND)) {
                                this.giveMana(caster, this.potency(3));
                                this.addSkillBuff(
                                        caster,
                                        SBSkills.CONDUCTORS_DIVIDEND,
                                        BuffCategory.BENEFICIAL,
                                        SkillBuff.SPELL_MODIFIER,
                                        SpellModifier.ELECTRIC_ORB
                                );
                            }

                            this.shockTick = 20;
                            this.numShocks++;
                        }
                    }

                    if (context.hasSkill(SBSkills.ELECTRIC_ATTRACTION)
                            && entity instanceof ElectricOrb electricOrb
                            && electricOrb.getOwner() == orb.getOwner()
                            && electricOrb.getHomingTarget() == null
                            && orb.getHomingTarget() == null
                            && electricOrb.tickCount >= 15
                            && orb.tickCount >= 15) {
                        orb.setHomingTarget(electricOrb);
                        electricOrb.setHomingTarget(orb);
                    }
                }

                if (context.hasSkill(SBSkills.RESONANCE)) {
                    if (orb.distanceToSqr(caster) <= radius * radius) {
                        this.addSkillBuff(
                                caster,
                                SBSkills.RESONANCE,
                                BuffCategory.BENEFICIAL,
                                SkillBuff.SPELL_MODIFIER,
                                SpellModifier.ELECTRIC_ORB
                        );
                        this.hasResonance = true;
                    } else if (this.hasResonance) {
                        this.removeSkillBuff(caster, SBSkills.RESONANCE);
                        this.hasResonance = false;
                    }

                }
            }

            if (this.shockTick > 0) {
                this.shockTick--;
            }

            int maxShocks = context.hasSkill(SBSkills.PROLONGED_CHARGE) ? 5 : 3;
            if (this.numShocks >= maxShocks) {
                this.endSpell();;
            }
        }
    }

    @Override
    protected void onSpellStop(SpellContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            ElectricOrb orb = this.getOrb(level);
            if (orb == null)
                return;

            orb.discard();
        }
    }

    @Override
    protected int getDuration(SpellContext context) {
        return context.hasSkill(SBSkills.PROLONGED_CHARGE) ? 300 : super.getDuration(context);
    }

    public void detonate(SpellContext context) {
        Level level = context.getLevel();
        ElectricOrb orb = this.getOrb(level);
        if (orb != null) {
            List<Entity> list = level.getEntities(orb, this.getInflatedBB(orb, this.getDetectionRadius(context)));
            for (Entity entity : list) {
                if (entity instanceof LivingEntity living && this.canAttack(living)) {
                    this.hurt(living, this.damage * 0.25F);
                }

                if (context.hasSkill(SBSkills.CHAIN_ARC) && entity instanceof ElectricOrb electricOrb && electricOrb.getOwner() == orb.getOwner()) {
                    this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("stormstrike_impact"), entity.getId(), EntityEffectExecutor.AutoRotate.NONE)
                            .setOffset(0, 0.1, 0).setScale(1.5,1.5,1.5));
                    electricOrb.primeOrb();
                }
            }

            this.endSpell();
        }
    }

    public int getDetectionRadius(SpellContext context) {
        return context.hasSkill(SBSkills.EXPANDING_FIELD) ? 5 : 3;
    }

    public void setOrb(ElectricOrb orb) {
        this.spellData.set(ORB_ID, orb.getId());
    }

    public ElectricOrb getOrb(Level level) {
        if (this.spellData.get(ORB_ID) == null) return null;
        return (ElectricOrb) level.getEntity(this.spellData.get(ORB_ID));
    }

    @Override
    public int getCastTime(SpellContext context) {
        return context.hasSkill(SBSkills.PLASMA_BALL) ? 60 : super.getCastTime(context);
    }

    @Override
    public int maxCharges(SpellContext context) {
        return 3;
    }

    @Override
    public boolean canCharge(SpellContext context) {
        return context.hasSkill(SBSkills.PLASMA_BALL);
    }

    @Override
    public boolean inTestingPhase() {
        return true;
    }
}
