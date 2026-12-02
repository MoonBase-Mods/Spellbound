package com.ombremoon.spellbound.util;

import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.EffectManager;
import com.ombremoon.spellbound.common.magic.SpellHandler;
import com.ombremoon.spellbound.common.magic.acquisition.deception.RuleType;
import com.ombremoon.spellbound.common.magic.acquisition.deception.PuzzleDungeonData;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.common.magic.api.SpellType;
import com.ombremoon.spellbound.common.magic.api.combat.AnimationRule;
import com.ombremoon.spellbound.common.magic.api.combat.PlayerAnimData;
import com.ombremoon.spellbound.common.magic.familiars.FamiliarHandler;
import com.ombremoon.spellbound.common.magic.skills.Skill;
import com.ombremoon.spellbound.common.magic.skills.SkillHolder;
import com.ombremoon.spellbound.common.magic.skills.SkillProvider;
import com.ombremoon.spellbound.common.world.SpellDamageSource;
import com.ombremoon.spellbound.common.world.entity.ISpellEntity;
import com.ombremoon.spellbound.common.world.entity.SBLivingEntity;
import com.ombremoon.spellbound.common.world.entity.SBSummonable;
import com.ombremoon.spellbound.networking.PayloadHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.tslat.smartbrainlib.util.BrainUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiPredicate;

public class SpellUtil {
    public static final BiPredicate<Entity, Entity> IS_ALLIED = (target, attacker) -> target != null
            && (attacker.is(target)
            || attacker.isAlliedTo(target)
            || target instanceof OwnableEntity ownableTarget && ownableTarget.getOwner() == attacker
            || attacker instanceof OwnableEntity ownableAttacker && ownableAttacker.getOwner() == target
            || isAlliedToOwner(attacker, target)
            || isSummonOf(target, attacker));
    public static final BiPredicate<LivingEntity, LivingEntity> CAN_ATTACK_ENTITY = (attacker, target) -> !IS_ALLIED.test(target, attacker)
            && !target.is(attacker)
            && !target.hasEffect(SBEffects.COUNTER_MAGIC)
            && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target);

    public static SpellDamageSource spellDamageSource(Level level, ResourceKey<DamageType> damageType, AbstractSpell spell, Entity ownerEntity, Entity attackEntity) {
        return new SpellDamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(damageType), spell, attackEntity, ownerEntity);
    }

    public static SpellDamageSource damageSource(Level level, ResourceKey<DamageType> damageType, Entity ownerEntity, Entity attackEntity) {
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(damageType), attackEntity, ownerEntity);
        return SpellDamageSource.fromVanillaSource(source);
    }

    public static double getMaxMana(LivingEntity livingEntity) {
        return livingEntity.getAttribute(SBAttributes.MAX_MANA) != null ? livingEntity.getAttributeValue(SBAttributes.MAX_MANA) : 100.0D;
    }

    public static SpellHandler getSpellHandler(LivingEntity livingEntity) {
        var handler = livingEntity.getData(SBData.SPELL_HANDLER);
        if (!handler.isInitialized())
            handler.initData(livingEntity);
        
        return handler;
    }

    public static SkillHolder getSkills(LivingEntity livingEntity) {
        return livingEntity.getData(SBData.SKILL_HOLDER);
    }

    public static FamiliarHandler getFamiliarHandler(LivingEntity livingEntity) {
        return livingEntity.getData(SBData.FAMILIAR_HANDLER);
    }

    public static EffectManager getSpellEffects(LivingEntity livingEntity) {
        return livingEntity.getData(SBData.STATUS_EFFECTS);
    }

    public static CompoundTag storeSpell(SpellType<?> spellType) {
        CompoundTag compoundTag = new CompoundTag();
        return storeSpell(compoundTag, spellType);
    }

    private static CompoundTag storeSpell(CompoundTag compoundTag, SpellType<?> spellType) {
        compoundTag.putString("Spell", spellType.location().toString());
        return compoundTag;
    }

    public SpellType<?> parseSpellType(CompoundTag tag) {
        return SBSpells.REGISTRY.get(ResourceLocation.tryParse(tag.getString("Spell")));
    }

    public static ResourceLocation getSpellId(CompoundTag compoundTag, String tagKey) {
        return ResourceLocation.tryParse(compoundTag.getString(tagKey));
    }

    public static boolean canCastSpell(LivingEntity livingEntity, AbstractSpell spell) {
        var handler = getSpellHandler(livingEntity);
        Level level = livingEntity.level();
        if (!handler.inCastMode())
            return false;

        if (EffectManager.isSilenced(livingEntity))
            return false;

        if (livingEntity instanceof Player player && player.getAbilities().instabuild)
            return true;

        if (!level.isClientSide && PuzzleDungeonData.hasRule((ServerLevel) level, RuleType.NO_SPELL_CASTING, spell.spellType()))
            return false;

        return handler.consumeMana(spell.getManaCost(), false);
    }

    public static <T extends SpellType<?>> void cycleSpells(SpellHandler handler, T activeSpell) {
        var spellType = findNextSpellInList(handler.getEquippedSpells(), activeSpell);
        if (spellType != activeSpell) {
            handler.setSelectedSpell(spellType);
        }
    }

    public static <T extends SkillProvider> void cycleChoices(SkillHolder skills, T activeChoice) {
        SpellType<?> skillSpell = activeChoice.getSpell();
        var choice = findNextSpellInList(skills.getChoices(skillSpell), activeChoice);
        if (choice != activeChoice) {
            skills.setChoice(skillSpell, choice);
        }
    }

    private static <T> T findNextSpellInList(Collection<T> spellList, T currentSpell) {
        Iterator<T> iterator = spellList.iterator();

        while (iterator.hasNext()) {
            if (iterator.next().equals(currentSpell)) {
                if (iterator.hasNext()) {
                    return iterator.next();
                }
                return spellList.iterator().next();
            }
        }

        return spellList.isEmpty() ? currentSpell : spellList.iterator().next();
    }

    /**
     * Sets the spells data attachment of a given entity to the given spells
     * @param entity The summon/SpellEntity to set the spells of
     * @param spell The spells
     */
    public static void setSpell(@NotNull Entity entity, @NotNull AbstractSpell spell) {
        if (entity instanceof ISpellEntity<?> spellEntity) {
            spellEntity.setSpell(spell);
        } else {
            entity.setData(SBData.SPELL_TYPE, spell.location());
            entity.setData(SBData.SPELL_ID, spell.getId());
            entity.setData(SBData.SPELL, spell);
        }
    }

    @Nullable
    public static AbstractSpell getSpell(@NotNull Entity entity) {
        if (entity instanceof ISpellEntity<?> spellEntity) {
            return spellEntity.getOrCreateSpell();
        } else {
            return entity.getData(SBData.SPELL);
        }
    }

    public static AbstractSpell getActiveSpell(@NotNull Entity entity) {
        if (entity instanceof ISpellEntity<?> spellEntity) {
            return spellEntity.getOrCreateSpell();
        } else {
            Entity owner = getOwner(entity);
            if (!(owner instanceof LivingEntity livingEntity))
                return null;

            var handler = SpellUtil.getSpellHandler(livingEntity);
            SpellType<?> spellType = SBSpells.REGISTRY.get(entity.getData(SBData.SPELL_TYPE));
            int spellId = entity.getData(SBData.SPELL_ID);
            return handler.getSpell(spellType, spellId);
        }
    }

    public static float getCastRange(LivingEntity caster) {
        return caster.getAttribute(SBAttributes.CAST_RANGE) != null ? (float) caster.getAttributeValue(SBAttributes.CAST_RANGE) : 10.0F;
    }

    public static float getCastSpeed(LivingEntity caster) {
        return caster.getAttribute(SBAttributes.CAST_SPEED) != null ? (float) caster.getAttributeValue(SBAttributes.CAST_SPEED) : 1.0F;
    }

    public static boolean isSpellActive(SpellType<?> spellType, LivingEntity caster) {
        return !SpellUtil.getSpellHandler(caster).getActiveSpells(spellType).isEmpty();
    }

    public static boolean hasSkillBuff(LivingEntity livingEntity, Holder<Skill> skill) {
        return SpellUtil.getSpellHandler(livingEntity).hasSkillBuff(skill.value());
    }

    /**
     * Sets the owner data attachment of a given entity to the given owner
     * @param entity The summon/SpellEntity to set the owner of
     * @param owner The owner of the summon
     */
    public static void setOwner(@NotNull Entity entity, @NotNull LivingEntity owner) {
        if (entity instanceof SBSummonable summonable) {
            summonable.setSummoner(owner);
        } else if (entity instanceof Projectile projectile) {
            projectile.setOwner(owner);
        } else {
            entity.setData(SBData.OWNER_ID, owner.getId());
        }

        if (entity instanceof LivingEntity livingEntity)
            BrainUtils.setMemory(livingEntity, SBMemoryTypes.SUMMON_OWNER.get(), owner);
    }

    /**
     * Gets the owner of a given entity, assuming that it is a valid summon
     * @param entity The entity to get the owner of
     * @return The Player that owns the entity, null if unowned
     */
    @Nullable
    public static Entity getOwner(@NotNull Entity entity) {
        if (entity instanceof SBSummonable spellEntity) {
            return spellEntity.getSummoner();
        } else if (entity instanceof Projectile projectile) {
            return projectile.getOwner();
        }

        return entity.level().getEntity(entity.getData(SBData.OWNER_ID));
    }

    /**
     * Gets the entity of the current entity
     * @param entity The entity to get the entity of
     * @return the current entity, null if no current entity
     * @apiNote Should only be used for summons
     */
    @Nullable
    public static LivingEntity getTarget(@NotNull LivingEntity entity) {
        if (entity instanceof SBLivingEntity) {
            return BrainUtils.getTargetOfEntity(entity);
        } else if (entity instanceof Mob mob) {
            return mob.getTarget();
        } else {
            Entity target = entity.level().getEntity(entity.getData(SBData.TARGET_ID));
            return target instanceof LivingEntity livingEntity ? livingEntity : null;
        }
    }

    /**
     * Sets the entity for a given mob both through vanilla targeting and summon targeting systems.
     * @param summon The summon to set the entity of
     * @param target The new entity for the summon
     */
    public static void setTarget(@NotNull LivingEntity summon, @NotNull LivingEntity target) {
        if (summon instanceof SBLivingEntity livingEntity) {
            BrainUtils.setTargetOfEntity(livingEntity, target);
        } else if (summon instanceof Mob mob) {
            mob.setTarget(target);
        } else {
            summon.setData(SBData.TARGET_ID, target.getId());
        }

        summon.setLastHurtByMob(target);
    }

    /**
     * Gets the ids of every currently active summon created by a given caster
     * @param caster The living entity to get the summons of
     * @return Set of the ID of every summon summoned by the given caster
     */
    @NotNull
    public static Set<Integer> getAllSummonIds(@NotNull LivingEntity caster) {
        SpellHandler handler = SpellUtil.getSpellHandler(caster);
        return handler.getSummons();
    }

    /**
     * Checks if a given entity is a summon.
     * @param summon The summon to check the owner of
     * @return true if owner, false if no owner/not the owner
     */
    public static boolean isSummon(@NotNull Entity summon) {
        return getOwner(summon) != null;
    }

    /**
     * Checks if a given entity is a summon of a given living entity.
     * @param summon The summon to check the owner of
     * @param owner The player to check if they are the owner
     * @return true if owner, false if no owner/not the owner
     */
    public static boolean isSummonOf(@NotNull Entity summon, @NotNull Entity owner) {
        Entity entity = getOwner(summon);
        if (entity == null) return false;
        return entity.is(owner);
    }

    private static boolean isAlliedToOwner(@NotNull Entity summon, @NotNull Entity target) {
        Entity owner = SpellUtil.getOwner(summon);
        if (owner != null) {
            return SpellUtil.IS_ALLIED.test(target, owner);
        }

        return false;
    }

    public static boolean isDark(Level level, BlockPos blockPos) {
        int i = level.getRawBrightness(blockPos, 0) + level.getBrightness(LightLayer.BLOCK, blockPos) - level.getSkyDarken();
        return i <= 9;
    }

    public static void grantScrap(Player player, ResourceLocation scrap) {
        List<ResourceLocation> bookScraps = new ArrayList<>(player.getData(SBData.BOOK_SCRAPS));
        if (bookScraps.contains(scrap))
            return;

        bookScraps.add(scrap);
        player.sendSystemMessage(Component.literal("Book scrap acquired"));
        player.setData(SBData.BOOK_SCRAPS, bookScraps);

        if (player instanceof ServerPlayer serverPlayer) {
            PayloadHandler.sendScrapToast(serverPlayer, scrap);
        }
    }

    public static boolean hasScrap(Player player, ResourceLocation scrap) {
        return player.getData(SBData.BOOK_SCRAPS).contains(scrap);
    }

    public static void triggerEntityEffect(Entity entity, EffectData builder) {
        PayloadHandler.triggerEntityFx(entity, builder);
    }

    public static void removeEntityEffect(Entity entity, ResourceLocation effect) {
        PayloadHandler.removeEntityFX(entity, effect);
    }

    public static void triggerBlockEffect(ServerLevel level, BlockPos pos, EffectData builder) {
        PayloadHandler.triggerBlockFx(level, pos, builder);
    }

    public static void removeBlockEffect(ServerLevel level, BlockPos pos, ResourceLocation effect) {
        PayloadHandler.removeBlockFX(level, pos, effect);
    }
}
