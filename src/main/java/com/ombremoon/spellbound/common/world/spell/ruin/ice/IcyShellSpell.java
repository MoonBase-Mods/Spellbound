package com.ombremoon.spellbound.common.world.spell.ruin.ice;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.BuildUpEffect;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.api.AnimatedSpell;
import com.ombremoon.spellbound.common.magic.api.RadialSpell;
import com.ombremoon.spellbound.common.magic.api.buff.*;
import com.ombremoon.spellbound.common.magic.sync.SpellDataKey;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.sound.SpellboundSounds;
import com.ombremoon.spellbound.main.CommonClass;
import com.ombremoon.spellbound.util.EntityUtil;
import com.ombremoon.spellbound.util.SpellUtil;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.UnknownNullability;

public class IcyShellSpell extends AnimatedSpell implements RadialSpell {
    public static final ResourceLocation ICY_SHELL_PRE = CommonClass.customLocation("icy_shell_pre");
    public static final ResourceLocation ICY_SHELL_POST = CommonClass.customLocation("icy_shell_post");
    public static final ResourceLocation ICY_SHELL_SLOW = CommonClass.customLocation("icy_shell_slow");
    public static final ResourceLocation DISPLAY_CASE_BREAK = CommonClass.customLocation("display_case_break");
    public static final ResourceLocation CRYSTAL_BASTION_ATTACK = CommonClass.customLocation("crystal_bastion_attack");
    public static final ResourceLocation CRYSTAL_BASTION_CAST = CommonClass.customLocation("crystal_bastion_cast");
    public static final ResourceLocation COLD_SHROUD_MANA = CommonClass.customLocation("cold_shroud_mana");
    public static final ResourceLocation COLD_SHROUD_POTENCY = CommonClass.customLocation("cold_shroud_potency");
    public static final ResourceLocation SHATTER_STEP = CommonClass.customLocation("shatter_step");
    private static final SpellDataKey<Integer> TARGET_ID = SyncedSpellData.registerDataKey(IcyShellSpell.class, SBDataTypes.INT.get());
    public static Builder<IcyShellSpell> createIcyShellBuilder() {
        return createSimpleSpellBuilder(IcyShellSpell.class)
                .duration(400)
                .fullRecast(true)
                .skipEndOnRecast((context, spell) -> context.isChoice(SBSkills.SHATTER_STEP));
    }

    private int shellCharges = 1;
    private float shellHealth = 20.0F;
    private boolean isShattered;
    private boolean displayCase;
    private boolean crystalBastion;

    public IcyShellSpell() {
        super(SBSpells.ICY_SHELL.get(), createIcyShellBuilder());
    }

    @Override
    public void registerSkillTooltips() {

    }

    @Override
    protected void defineSpellData(SyncedSpellData.Builder builder) {
        super.defineSpellData(builder);
        builder.define(TARGET_ID, 0);
    }

    @Override
    protected void onSpellStart(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        float volume = 0.6F + level.random.nextFloat() * 0.3F;
        float pitch = 1.0F + level.random.nextFloat() * 0.2F;
        if (!level.isClientSide) {
            LivingEntity target = null;
            Entity prevTarget = this.getTarget(level);
            if ((context.isChoice(SBSkills.SHATTER_STEP) || (context.isChoice(SBSkills.CRYSTAL_BASTION) && !this.crystalBastion)) && prevTarget instanceof LivingEntity livingEntity) {
                target = livingEntity;
            } else if (context.isChoice(SBSkills.DISPLAY_CASE) && context.getTarget() instanceof LivingEntity livingEntity) {
                var targetHandler = SpellUtil.getSpellHandler(livingEntity);
                if (!targetHandler.hasSkillBuff(SBSkills.ICY_SHELL.value()) && !targetHandler.hasSkillBuff(SBSkills.DISPLAY_CASE.value())) {
                    target = livingEntity;
                    this.displayCase = true;
                }
            }

            boolean allyFlag = this.isAllied(target);
            boolean enemyFlag = this.canAttack(target);
            LivingEntity allyTarget = allyFlag ? target : caster;
            if (context.isChoice(SBSkills.SHATTER_STEP) && context.isRecast()) {
                LivingEntity source = enemyFlag ? target : allyTarget;
                if (!enemyFlag) {
                    this.addSkillBuff(
                            source,
                            SBSkills.SHATTER_STEP,
                            BuffCategory.BENEFICIAL,
                            SkillBuff.ATTRIBUTE_MODIFIER,
                            new ModifierData(SBAttributes.FROST_SPELL_RESIST, new AttributeModifier(SHATTER_STEP, this.crystalBastion ? 0.4 : 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
                            100
                    );
                }

                var list = this.getAttackableEntities(source, 3);
                for (LivingEntity entity : list) {
                    this.hurt(entity, this.crystalBastion ? 4.0F : 6.0F);
                }
                level.playSound(null, context.getTarget().blockPosition(), SoundEvents.GLASS_BREAK,
                        SoundSource.PLAYERS, volume, pitch);
                this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("shattering_crystal_explosion"),
                        target.getId(), EntityEffectExecutor.AutoRotate.NONE).setOffset(0, -0.5, 0));

                this.endSpell();
                return;
            }

            if (context.isChoice(SBSkills.CRYSTAL_BASTION) && !this.crystalBastion) {
                this.crystalBastion = true;
                if (!(this.getTarget(level) instanceof LivingEntity livingEntity && this.canAttack(livingEntity))) {
                    this.setRemainingTicks(this.getDuration() / 2);
                }
            }

            if (enemyFlag) {
                this.addSkillBuff(
                        target,
                        SBSkills.DISPLAY_CASE,
                        BuffCategory.HARMFUL,
                        SkillBuff.MOB_EFFECT,
                        new MobEffectInstance(SBEffects.ROOTED, 60, 0, false, false),
                        60
                );

                if (target instanceof Player) {
                    this.addEventBuff(
                            target,
                            SBSkills.DISPLAY_CASE,
                            BuffCategory.HARMFUL,
                            SpellEventListener.Events.PLAYER_SWING,
                            DISPLAY_CASE_BREAK,
                            swing -> {
                                Player player = swing.getPlayer();
                                float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                                float f = player.getAttackStrengthScale(0.5F);
                                this.shellHealth -= damage * f;
                                if (this.shellHealth <= 0.0F) {
                                    this.endSpell();
                                }
                            }

                    );
                }

                if (context.hasSkill(SBSkills.BRITTLE_SHELL)) {
                    this.addEventBuff(
                            target,
                            SBSkills.BRITTLE_SHELL,
                            BuffCategory.HARMFUL,
                            SpellEventListener.Events.PRE_DAMAGE,
                            ICY_SHELL_PRE,
                            pre -> pre.setNewDamage(pre.getOriginalDamage() * 1.25F)
                    );
                }
            } else {
                if (context.hasSkill(SBSkills.RIME_FORTIFICATION) && !this.crystalBastion) {
                    int spellLevel = context.getSpellLevel();
                    if (spellLevel == 5) {
                        this.shellCharges = 3;
                    } else if (spellLevel >= 3) {
                        this.shellCharges = 2;
                    }
                }

                this.addEventBuff(
                        allyTarget,
                        SBSkills.ICY_SHELL,
                        BuffCategory.BENEFICIAL,
                        SpellEventListener.Events.PRE_DAMAGE,
                        ICY_SHELL_PRE,
                        pre -> {
                            float reduction = 0.75F;
                            if (this.crystalBastion) {
                                reduction = 0.85F;
                            }

                            if (context.hasSkill(SBSkills.HOT_AND_COLD)) {
                                Holder<Biome> biome = level.getBiome(allyTarget.blockPosition());
                                if (biome.is(Tags.Biomes.IS_COLD)) {
                                    reduction += 0.1F;
                                } else if (biome.is(Tags.Biomes.IS_HOT)) {
                                    reduction -= 0.2F;
                                }
                            }

                            if (allyFlag) {
                                reduction *= 0.5F;
                            }

                            if (this.isShattered) {
                                reduction *= 0.5F;
                            }

                            pre.setNewDamage(pre.getOriginalDamage() * reduction);
                        }
                );

                this.addEventBuff(
                        allyTarget,
                        SBSkills.ICY_SHELL,
                        BuffCategory.BENEFICIAL,
                        SpellEventListener.Events.POST_DAMAGE,
                        ICY_SHELL_POST,
                        post -> {
                            this.shellCharges--;

                            if (context.hasSkill(SBSkills.FROST_TRAP)) {
                                Entity entity = post.getSource().getDirectEntity();
                                if (entity instanceof LivingEntity livingEntity) {
                                    livingEntity.knockback(0.4, allyTarget.getX() - livingEntity.getX(), allyTarget.getZ() - livingEntity.getZ());
                                    this.incrementEffect(livingEntity, BuildUpEffect.FROST, this.potency(5.0F));
                                }
                            }

                            if (this.shellCharges <= 0) {
                                var list = this.getAttackableEntities(allyTarget, 3);
                                for (LivingEntity entity : list) {
                                    this.addSkillBuff(
                                            entity,
                                            SBSkills.ICY_SHELL,
                                            ICY_SHELL_SLOW,
                                            BuffCategory.BENEFICIAL,
                                            SkillBuff.ATTRIBUTE_MODIFIER,
                                            new ModifierData(Attributes.MOVEMENT_SPEED, new AttributeModifier(ICY_SHELL_SLOW, -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
                                            60
                                    );
                                }
                                this.endSpell();
                            }
                        }
                );

                if (context.hasSkill(SBSkills.SHATTERING_SHELL)) {
                    this.addEventBuff(
                            allyTarget,
                            SBSkills.SHATTERING_SHELL,
                            BuffCategory.BENEFICIAL,
                            SpellEventListener.Events.INCOMING_DAMAGE,
                            incomingDamageEvent -> {
                                Entity direct = incomingDamageEvent.getSource().getDirectEntity();
                                if (context.hasSkill(SBSkills.SHATTERING_SHELL) && direct instanceof Projectile projectile) {
                                    EntityUtil.reflectProjectile(allyTarget, projectile);
                                    this.isShattered = true;
                                    incomingDamageEvent.cancelEvent();
                                    this.removeSkillBuff(allyTarget, SBSkills.SHATTERING_SHELL);
                                }
                            }
                    );
                }

                if (context.hasSkill(SBSkills.COLD_SHROUD)) {
                    this.addSkillBuff(
                            allyTarget,
                            SBSkills.COLD_SHROUD,
                            COLD_SHROUD_MANA,
                            BuffCategory.BENEFICIAL,
                            SkillBuff.SPELL_MODIFIER,
                            allyFlag ? SpellModifier.ALLIED_COLD_SHROUD_MANA : SpellModifier.COLD_SHROUD_MANA
                    );
                    this.addSkillBuff(
                            allyTarget,
                            SBSkills.COLD_SHROUD,
                            COLD_SHROUD_POTENCY,
                            BuffCategory.BENEFICIAL,
                            SkillBuff.SPELL_MODIFIER,
                            allyFlag ? SpellModifier.ALLIED_COLD_SHROUD_POTENCY : SpellModifier.COLD_SHROUD_POTENCY
                    );
                }
            }

            if (enemyFlag || allyFlag) {
                this.spellData.set(TARGET_ID, target.getId());
            }

            level.playSound(null, context.getTarget().blockPosition(), SoundEvents.GLASS_PLACE,
                    SoundSource.PLAYERS, volume, pitch);
            this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("icy_shell"),
                    target.getId(), EntityEffectExecutor.AutoRotate.NONE).setOffset(0, -0.5, 0));
        }
    }

    @Override
    protected void onSpellTick(SpellContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            Entity entity = this.getTarget(level);
            if (this.displayCase && entity == null) {
                this.endSpell();
            }
        }
    }

    @Override
    protected void onSpellRecast(SpellContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            Entity target = this.getTarget(level);
            if (target instanceof LivingEntity livingEntity) {
                var handler = SpellUtil.getSpellHandler(livingEntity);
                if (this.crystalBastion && this.canAttack(livingEntity) && !handler.hasSkillBuff(SBSkills.CRYSTAL_BASTION.value())) {
                    this.addSkillBuff(
                            livingEntity,
                            SBSkills.CRYSTAL_BASTION,
                            CRYSTAL_BASTION_ATTACK,
                            BuffCategory.HARMFUL,
                            SkillBuff.ATTRIBUTE_MODIFIER,
                            new ModifierData(Attributes.ATTACK_SPEED, new AttributeModifier(CRYSTAL_BASTION_ATTACK, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
                            this.getDuration() * 2
                    );
                    this.addSkillBuff(
                            livingEntity,
                            SBSkills.CRYSTAL_BASTION,
                            CRYSTAL_BASTION_CAST,
                            BuffCategory.HARMFUL,
                            SkillBuff.ATTRIBUTE_MODIFIER,
                            new ModifierData(SBAttributes.CAST_SPEED, new AttributeModifier(CRYSTAL_BASTION_CAST, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
                            this.getDuration() * 2
                    );
                    this.triggerSpellFX(EffectData.Entity.of(CommonClass.customLocation("icy_shell_supercool"),
                            target.getId(), EntityEffectExecutor.AutoRotate.NONE).setOffset(0, -0.5, 0));
                    float volume = 0.6F + level.random.nextFloat() * 0.3F;
                    float pitch = 1.0F + level.random.nextFloat() * 0.2F;
                    level.playSound(null, context.getTarget().blockPosition(), SoundEvents.SNOW_BREAK,
                            SoundSource.PLAYERS, volume, pitch);
                }
            }
        }
    }

    @Override
    protected void onSpellStop(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        if (!level.isClientSide) {
            Entity target = this.getTarget(level);
            if (target instanceof LivingEntity living) {
                if (this.isAllied(target)) {
                    this.removeSkillBuff(living, SBSkills.ICY_SHELL);
                    this.removeSkillBuff(living, SBSkills.COLD_SHROUD);
                } else {
                    this.removeSkillBuff(living, SBSkills.DISPLAY_CASE);
                    this.removeSkillBuff(living, SBSkills.BRITTLE_SHELL);
                }
            } else {
                this.removeSkillBuff(caster, SBSkills.ICY_SHELL);
                this.removeSkillBuff(caster, SBSkills.COLD_SHROUD);
            }

            if (this.crystalBastion) {
                if (target != null) {
                    this.spellData.set(TARGET_ID, 0);
                    this.displayCase = false;
                }

                this.crystalBastion = false;
            }
            removeSpellFX(CommonClass.customLocation("icy_shell"));
        }
    }

    @Override
    protected int getDuration(SpellContext context) {
        LivingEntity caster = context.getCaster();
        Level level = context.getLevel();
        int duration = super.getDuration(context);

        Entity entity = this.getTarget(level);
        if (entity instanceof LivingEntity livingEntity && this.canAttack(livingEntity)) {
            return 60;
        }

        if (context.hasSkill(SBSkills.HOT_AND_COLD)) {
            Holder<Biome> biome = level.getBiome(caster.blockPosition());
            if (biome.is(Tags.Biomes.IS_COLD)) {
                duration = (int) (duration * 1.5F);
            } else if (biome.is(Tags.Biomes.IS_HOT)) {
                duration = (int) (duration * 0.75F);
            }
        }

        return context.hasSkill(SBSkills.EXTENDED_BARRIER) ? (int) (duration * 1.5) : duration;
    }

    private Entity getTarget(Level level) {
        return level.getEntity(this.spellData.get(TARGET_ID));
    }

    @Override
    public @UnknownNullability CompoundTag saveData(CompoundTag compoundTag) {
        CompoundTag nbt = super.saveData(compoundTag);
        nbt.putInt("targetID", this.spellData.get(TARGET_ID));
        nbt.putBoolean("displayCase", this.displayCase);
        nbt.putBoolean("crystalBastion", this.crystalBastion);
        return nbt;
    }

    @Override
    public void loadData(CompoundTag nbt) {
        super.loadData(nbt);
        this.spellData.set(TARGET_ID, nbt.getInt("targetID"));
        this.displayCase = nbt.getBoolean("displayCase");
        this.crystalBastion = nbt.getBoolean("crystalBastion");
    }

    @Override
    public boolean inTestingPhase() {
        return true;
    }
}
