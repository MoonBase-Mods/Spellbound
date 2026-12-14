package com.ombremoon.spellbound.common.world.spell.ruin.shock;

import com.ombremoon.spellbound.common.init.SBDataTypes;
import com.ombremoon.spellbound.common.init.SBEntities;
import com.ombremoon.spellbound.common.init.SBSkills;
import com.ombremoon.spellbound.common.init.SBSpells;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.AnimatedSpell;
import com.ombremoon.spellbound.common.magic.sync.SpellDataKey;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.entity.spell.ElectricOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ElectricOrbSpell extends AnimatedSpell {
    private static final SpellDataKey<Integer> ORB_ID = SyncedSpellData.registerDataKey(ElectricOrbSpell.class, SBDataTypes.INT.get());
    private float damage;
    private int shockTick;
    private int numShocks;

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
    protected void onSpellStart(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide) {
            if (context.hasSkill(SBSkills.DISCHARGE) && context.isRecast() && context.getTarget() instanceof ElectricOrb orb && orb.getOwner() == caster) {
                orb.detonate(this);
            } else {
                this.summonEntity(context, SBEntities.ELECTRIC_ORB.get(), caster.getBoundingBox().getCenter(), orb -> {
                    this.setOrb(orb);
                });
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
                var list = this.getNearbyEntities(orb, this.getDetectionRadius(context));
                for (LivingEntity livingEntity : list) {
                    if (this.canAttack(livingEntity)) {
                        if (this.shockTick <= 0 && this.hurt(livingEntity, this.damage)) {
                            this.shockTick = 20;
                            this.numShocks++;
                        }
                    } else if (this.isCaster(livingEntity)) {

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

    }

    @Override
    protected int getDuration(SpellContext context) {
        return context.hasSkill(SBSkills.PROLONGED_CHARGE) ? 300 : super.getDuration(context);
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
    public boolean inTestingPhase() {
        return true;
    }
}
