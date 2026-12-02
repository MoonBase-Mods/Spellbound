package com.ombremoon.spellbound.common.magic;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.ombremoon.spellbound.client.MovementData;
import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.acquisition.divine.PlayerSpellActions;
import com.ombremoon.spellbound.common.magic.acquisition.transfiguration.DataComponentStorage;
import com.ombremoon.spellbound.common.magic.api.*;
import com.ombremoon.spellbound.common.magic.api.buff.SkillBuff;
import com.ombremoon.spellbound.common.magic.api.buff.SpellEventListener;
import com.ombremoon.spellbound.common.magic.api.buff.SpellModifier;
import com.ombremoon.spellbound.common.magic.api.combat.AnimationRule;
import com.ombremoon.spellbound.common.magic.api.combat.PlayerAnimData;
import com.ombremoon.spellbound.common.magic.api.combat.PlayerAttackController;
import com.ombremoon.spellbound.common.magic.familiars.FamiliarHandler;
import com.ombremoon.spellbound.common.magic.skills.Skill;
import com.ombremoon.spellbound.common.magic.skills.SkillHolder;
import com.ombremoon.spellbound.common.magic.skills.SkillProvider;
import com.ombremoon.spellbound.common.magic.tree.UpgradeTree;
import com.ombremoon.spellbound.main.ConfigHandler;
import com.ombremoon.spellbound.main.Constants;
import com.ombremoon.spellbound.main.Keys;
import com.ombremoon.spellbound.networking.PayloadHandler;
import com.ombremoon.spellbound.util.Loggable;
import com.ombremoon.spellbound.util.SpellUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.slf4j.Logger;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Handler class for all things spells related
 */
@SuppressWarnings("unchecked")
public class SpellHandler implements INBTSerializable<CompoundTag>, Loggable {
    protected static final Logger LOGGER = Constants.LOG;
    private SpellEventListener listener;
    public LivingEntity caster;
    private Level level;
    private SkillHolder skillHolder;
    private EffectManager effectManager;
    private UpgradeTree upgradeTree;
    private FamiliarHandler familiars;
    private PlayerSpellActions divineActions;
    private PlayerAttackController attacker;
    protected boolean castMode;
    private Set<SpellType<?>> spellSet = new ObjectOpenHashSet<>();
    private Set<SpellType<?>> equippedSpellSet = new ObjectOpenHashSet<>();
    private final Multimap<SpellType<?>, AbstractSpell> activeSpells = ArrayListMultimap.create();
    private final List<AbstractSpell> queuedSpells = new ArrayList<>();
    private boolean spellDirty;
    private SpellType<?> selectedSpell;
    private AbstractSpell currentlyCastingSpell;
    public AbstractSpell previouslyCastSpell;
    public long lastCastTick;
    private final Map<SkillBuff<?>, Integer> skillBuffs = new Object2IntOpenHashMap<>();
    private final DataComponentStorage spellData = new DataComponentStorage(new ArrayList<>());
    private final Set<Integer> glowEntities = new IntOpenHashSet();
    private IntOpenHashSet openArenas = new IntOpenHashSet();
    public int castTick;
    private boolean channelling;
    private int stationaryTicks;
    private float zoomModifier = 1.0F;
    private boolean initialized;
    private boolean receivedBook;
    private Map<ResourceLocation, SBAnimation> animationForLayer = new Object2ObjectOpenHashMap<>();
    @Nullable
    private Entity cachedTarget;
    private int cachedTargetTimer;
    public long parryTick;

    //TEMPORARY
    public Vec3 handPos;
    public float forwardImpulse;
    public float leftImpulse;
    public boolean movementDirty;

    /**
     * Syncs spells handler data from the server to the client.
     */
    public void sync() {
        if (this.caster instanceof Player player && !this.isClientSide())
            PayloadHandler.syncHandlerToClient(player);
    }

    /**
     * <p>
     * Initializes the spells handler.
     * </p>
     * See:
     * <ul>
     *     <li>{@code SpellEventListener}</li>
     *     <li>{@code SkillHolder}</li>
     *     <li>{@code UpgradeTree}</li>
     * </ul>
     * @param caster
     */
    public void initData(LivingEntity caster) {
        this.caster = caster;
        this.level = caster.level();
        this.listener = new SpellEventListener(caster);
        this.skillHolder = SpellUtil.getSkills(this.caster);
        this.skillHolder.init(caster);
        this.effectManager = SpellUtil.getSpellEffects(caster);
        this.effectManager.init(caster);
        this.upgradeTree = this.caster.getData(SBData.UPGRADE_TREE);
        this.familiars = SpellUtil.getFamiliarHandler(caster);
        this.familiars.init(caster, this);
        this.glowEntities.clear();
        this.skillBuffs.forEach((skillBuff, integer) -> this.removeSkillBuff(skillBuff));
        caster.setData(SBData.MANA, this.getMaxMana());

        if (caster instanceof Player player) {
            this.attacker = new PlayerAttackController(player);

            if (!this.isClientSide()) {
                this.getSpellActions();
            }
        }

        this.initialized = true;
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    /**
     * Checks if the player is in cast mode. Spells can only be cast while in this mode.
     * @return Whether the player is in cast mode
     */
    public boolean inCastMode() {
        return this.castMode;
    }

    /**
     * Switches the players mode from normal mode to cast mode and vice versa.
     */
    public void switchMode() {
        this.castMode = !this.castMode;
        this.spellDirty = true;
    }

    public void setCastMode(boolean castMode) {
        this.castMode = castMode;
        this.spellDirty = true;
    }

    /**
     * Handles ticking logic for the path handler. Called every tick on both the client and the server.
     */
    public void tick() {
        activeSpells.forEach((spellType, spell) -> spell.tick());
        activeSpells.entries().removeIf(entry -> entry.getValue().isInactive);
        this.queuedSpells.forEach(this::activateSpell);
        this.queuedSpells.clear();

        if (this.stationaryTicks > 0)
            this.stationaryTicks--;

        this.updateTargetEntity();

        this.tickSkillBuffs();
        this.skillHolder.getCooldowns().tick();
        this.familiars.tick();

        if (this.caster instanceof Player) {
            this.attacker.tick();
        }
    }

    public void onPlayerSpawn(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Imbuement imbuement = stack.get(SBData.IMBUEMENT);
            if (imbuement != null && imbuement.charges() <= 0) {
                stack.set(SBData.IMBUEMENT, null);
            }
        }

        if (!this.receivedBook) {
            if (!inventory.add(SBItems.STARTER_BOOK.get().getDefaultInstance()))
                player.drop(SBItems.STARTER_BOOK.get().getDefaultInstance(), false);
        }
        this.receivedBook = true;

        this.sync();
        this.skillHolder.sync();
        this.effectManager.sync();
        this.upgradeTree.refreshTree(player);
    }

    public double getMana() {
        return this.caster.getData(SBData.MANA);
    }

    public double getMaxMana() {
        return this.caster.getAttribute(SBAttributes.MAX_MANA) != null ? this.caster.getAttribute(SBAttributes.MAX_MANA).getValue() : 0;
    }

    public double getManaRegen() {
        return this.caster.getAttribute(SBAttributes.MANA_REGEN) != null ? this.caster.getAttribute(SBAttributes.MANA_REGEN).getValue() : 0;
    }

    /**
     * Consumes a specified amount of mana from the player.
     * @param amount The amount of mana consumed
     * @return If the mana was actually consumed.
     */
    public boolean consumeMana(float amount) {
        return consumeMana(amount, true);
    }

    /**
     * Consumes a specified amount of mana from the player.
     * @param amount The amount of mana consumed
     * @param forceConsume Whether the mana should actually be consumed, if possible
     * @return If the mana is actually can be consumed
     */
    public boolean consumeMana(float amount, boolean forceConsume) {
        double currentMana = this.getMana();
        if (this.caster instanceof Player player && player.getAbilities().instabuild) {
            return true;
        } else if (currentMana < amount) {
            return false;
        } else {
            if (forceConsume && this.caster.level().getGameRules().getBoolean(Keys.CONSUME_MANA))
                this.awardMana(-amount);

            return true;
        }
    }

    /**
     * Grants a specified amount of mana to the player.
     * @param mana The amount of mana received
     */
    public void awardMana(float mana) {
        this.caster.setData(SBData.MANA, Mth.clamp(caster.getData(SBData.MANA) + mana, 0, this.getMaxMana()));
    }

    /**
     * Returns the set of spells known by the player.
     * @return The spells set
     */
    public Set<SpellType<?>> getSpellList() {
        return this.spellSet;
    }

    public void equipSpell(SpellType<?> spellType) {
        if (this.equippedSpellSet.isEmpty())
            this.selectedSpell = spellType;

        if (this.equippedSpellSet.size() < ConfigHandler.COMMON.maxSpellListSize.get())
            this.equippedSpellSet.add(spellType);
    }

    public void unequipSpell(SpellType<?> spellType) {
        this.equippedSpellSet.remove(spellType);
        if (this.selectedSpell == spellType) {
            if (this.equippedSpellSet.isEmpty()) {
                this.selectedSpell = null;
            } else {
                this.selectedSpell = this.equippedSpellSet.iterator().next();
            }
        }
        this.setCurrentlyCastingSpell(null);
    }

    public Set<SpellType<?>> getEquippedSpells() {
        return this.equippedSpellSet;
    }

    /**
     * Adds a spells to the player's spells set. This also adds data to both the {@link SkillHolder} and {@link UpgradeTree}.
     * @param spellType
     */
    public void learnSpell(SpellType<?> spellType) {
        if (this.spellSet.isEmpty() || this.selectedSpell == null) this.selectedSpell = spellType;
        this.spellSet.add(spellType);
        if (this.equippedSpellSet.size() < 10)
            this.equippedSpellSet.add(spellType);

        this.skillHolder.unlockSkill(spellType.getRootSkill(), false);
        this.upgradeTree.addAll(spellType.getSkills());
        if (this.caster instanceof Player player) {
            this.upgradeTree.update(player, spellType.getSkills());
            sync();
            this.skillHolder.sync();

            if (player instanceof ServerPlayer serverPlayer)
                SBTriggers.LEARN_SPELL.get().trigger(serverPlayer, spellType);
        }
    }

    /**
     * Removes a spells from the player's spells set. This also removes data from both the {@link SkillHolder} and {@link UpgradeTree}.
     * @param spellType The spells to be removed
     */
    public void removeSpell(SpellType<?> spellType) {
        this.unequipSpell(spellType);
        this.skillHolder.resetSkills(spellType);
        var locations = spellType.getSkills().stream().map(Skill::location).collect(Collectors.toSet());
        this.spellSet.remove(spellType);
        this.equippedSpellSet.remove(spellType);
        this.skillHolder.removeChoice(spellType);
        this.upgradeTree.remove(locations);
        if (this.caster instanceof Player player) {
            this.upgradeTree.update(player, locations);
            sync();
        }
    }

    /**
     * Clears the player's known spells set. This also clears data in both the {@link SkillHolder} and {@link UpgradeTree}.
     */
    public void clearList() {
        this.spellSet.forEach(skillHolder::resetSkills);
        this.spellSet.forEach(skillHolder::resetSpellXP);
//        this.skillHolder.clearModifiers();
        this.skillHolder.clearChoices();
        this.spellSet.clear();
        this.equippedSpellSet.clear();
        this.selectedSpell = null;
        if (this.caster instanceof Player player) {
            this.upgradeTree.clear(player);
            sync();
        }
    }

    public boolean isCasting() {
        return this.castTick > 0;
    }

    /**
     * Adds an {@link AbstractSpell} to the active spells map.
     * @param spell The AbstractSpell
     */
    public void activateSpell(AbstractSpell spell) {
        this.activeSpells.put(spell.spellType(), spell);
        this.spellDirty = true;
    }

    public void queueSpell(AbstractSpell spell) {
        this.queuedSpells.add(spell);
    }

    /**
     * Clears all spells in the active spells map. This will not call {@link AbstractSpell#endSpell()}.
     */
    public void clearSpells() {
        this.activeSpells.clear();
    }

    /**
     * Ends all spells in the active spells map.
     */
    public void endSpells() {
        this.activeSpells.forEach((spellType, spell) -> spell.endSpell());
        this.spellDirty = true;
    }

    /**
     * Replaces an {@link AbstractSpell} in the active spells map. This is only called is the spells has {@link AbstractSpell#fullRecast} checked in the builder method. Recast spells will all call {@link AbstractSpell#endSpell()} unless they have {@link AbstractSpell#skipEndOnRecast(SpellContext)} checked in the path builder.
     * @param spell
     */
    public void recastSpell(AbstractSpell spell) {
        this.activeSpells.replaceValues(spell.spellType(), List.of(spell));
        this.spellDirty = true;
    }

    public boolean isDirty() {
        return this.spellDirty;
    }

    public void setDirty(boolean dirty) {
        this.spellDirty = dirty;
    }

    /**
     * Returns a list of {@link AbstractSpell}s of a certain {@link SpellType}.
     * @param spellType The spells type
     * @return The list of spells active
     */

    public List<AbstractSpell> getActiveSpells(SpellType<?> spellType) {
        return this.getActiveSpells(spellType, abstractSpell -> true);
    }

    public List<AbstractSpell> getActiveSpells(SpellType<?> spellType, Predicate<AbstractSpell> spellCondition) {
        return this.activeSpells.get(spellType).stream().filter(spellCondition).toList();
    }

    public <T extends AbstractSpell> List<T> getActiveSpellsFromType(SpellType<T> spellType) {
        return this.getActiveSpellsFromType(spellType, abstractSpell -> true);
    }

    public <T extends AbstractSpell> List<T> getActiveSpellsFromType(SpellType<T> spellType, Predicate<T> spellCondition) {
        return ((List<T>) this.activeSpells.get(spellType)).stream().filter(spellCondition).toList();
    }

    /**
     * Returns a collection of all active spells.
     * @return The collection of active spells
     */
    public Collection<AbstractSpell> getActiveSpells() {
        return this.activeSpells.values();
    }

    public CompoundTag serializeSpells() {
        CompoundTag tag = new CompoundTag();
        for (AbstractSpell spell : this.getActiveSpells()) {
            CompoundTag spellTag = spell.saveData(new CompoundTag());
            spellTag.putInt("CastId", spell.castId);
            spellTag.putInt("TickCount", spell.tickCount);
            tag.put(spell.spellType().location().toString(), spellTag);
        }
        return tag;
    }

    public void loadSpells(CompoundTag tag) {
        this.activeSpells.clear();
        for (String key : tag.getAllKeys()) {
            SpellType<?> spellType = SBSpells.REGISTRY.get(ResourceLocation.tryParse(key));
            if (spellType == null)
                continue;

            CompoundTag spellTag = tag.getCompound(key);
            int castId = spellTag.getInt("CastId");
            int tickCount = spellTag.getInt("TickCount");
            AbstractSpell spell = spellType.createSpellWithData(this.caster);
            spell.loadData(spellTag);
            spell.castId = castId;
            spell.tickCount = tickCount;
            this.activateSpell(spell);
        }
    }

    /**
     * Returns the first instance of an {@link AbstractSpell} in the active spells map of a given {@link SpellType}.
     * @param spellType The spells type
     * @return The AbstractSpell
     * @param <T>
     */
    public <T extends AbstractSpell> T getSpell(SpellType<T> spellType) {
        if (this.getActiveSpells(spellType).isEmpty())
            return null;

        return (T) this.getActiveSpells(spellType).getFirst();
    }

    /**
     * Returns an instance of an {@link AbstractSpell} in the active spells map given its {@link SpellType} and cast id.
     * @param spellType The spells type
     * @param id The cast id of the spells instance
     * @return The AbstractSpell
     * @param <T>
     */
    public <T extends AbstractSpell> T getSpell(SpellType<T> spellType, int id) {
        for (var spell : getActiveSpells(spellType)) {
            if (spell.getId() == id) return (T) spell;
        }
        return null;
    }

    /**
     * Checks whether there is an active instance of a spells.
     * @param spellType The spells type
     * @return If the spells type is active
     */
    public boolean hasActiveSpell(SpellType<?> spellType) {
        return !getActiveSpells(spellType).isEmpty();
    }

    /**
     * Returns the currently selected spells of the player.
     * @return The selected spells
     */
    public SpellType<?> getSelectedSpell() {
        return this.selectedSpell;
    }

    /**
     * Sets the currently selected spells of the player.
     * @param selectedSpell The selected spells
     */
    public void setSelectedSpell(SpellType<?> selectedSpell) {
        this.selectedSpell = selectedSpell;
        this.currentlyCastingSpell = null;
    }

    /**
     * Returns the spells that is currently being cast by the player. Necessary for defining casting specific {@link SpellContext}.
     * @return The spells being cast
     */
    public AbstractSpell getCurrentlyCastSpell() {
        return this.currentlyCastingSpell;
    }

    /**
     * Sets the spells that is currently being cast.
     * @param abstractSpell The spells being cast
     */
    public void setCurrentlyCastingSpell(AbstractSpell abstractSpell) {
        this.currentlyCastingSpell = abstractSpell;
    }

    public void addSkillBuff(SkillBuff<?> skillBuff, Entity source, int ticks) {
        if (!(skillBuff.object() instanceof SpellModifier modifier && modifier.isStackable())) {
            this.removeSkillBuff(skillBuff);
        }

        int duration = this.caster.tickCount + ticks;
        if (ticks == -1)
            duration = -1;

        skillBuff.addBuff(source, this.caster);
        this.skillBuffs.put(skillBuff, duration);

        if (this.caster instanceof ServerPlayer player) {
            SBTriggers.RECEIVED_SKILL_BUFF.get().trigger(player, skillBuff, source);
            if (source.is(player)) {
                SBTriggers.BUFF_SELF.get().trigger(player, skillBuff, source);
            }

            PayloadHandler.updateSkillBuff( player, skillBuff, ticks, false);
        }
    }

    public void removeSkillBuff(SkillBuff<?> skillBuff) {
        if (this.skillBuffs.containsKey(skillBuff)) {
            this.skillBuffs.remove(skillBuff);
            this.removeBuffEffect(skillBuff);
        }
    }

    private void removeBuffEffect(SkillBuff<?> skillBuff) {
        skillBuff.removeBuff(this.caster);

        if (this.caster instanceof Player player && !this.isClientSide())
            PayloadHandler.updateSkillBuff((ServerPlayer) player, skillBuff, 0, true);

    }

    public void forceAddBuff(SkillBuff<?> skillBuff, int ticks) {
        //ADD DATA ATTACHMENT FOR CLIENT BUFFS
    }

    public Set<SkillBuff<?>> getBuffs() {
        return this.skillBuffs.keySet();
    }

    public List<SkillBuff<?>> getSkillBuffs(SkillProvider skill) {
        return this.skillBuffs.keySet().stream().filter(skillBuff -> skillBuff.isSkill(skill)).toList();
    }

    public Optional<SkillBuff<?>> getSkillBuff(SkillProvider skill) {
        return this.skillBuffs.keySet().stream().filter(skillBuff -> skillBuff.isSkill(skill)).findAny();
    }

    public Optional<SkillBuff<?>> getSkillBuff(ResourceLocation skill) {
        return this.skillBuffs.keySet().stream().filter(skillBuff -> skillBuff.id().equals(skill)).findAny();
    }

    public boolean hasSkillBuff(SkillProvider skill) {
        return this.skillBuffs.keySet().stream().anyMatch(skillBuff -> skillBuff.isSkill(skill));
    }

    private void tickSkillBuffs() {
        this.skillBuffs.entrySet().removeIf(entry -> {
            if (entry.getValue() > 0 && entry.getValue() <= this.caster.tickCount) {
                this.removeBuffEffect(entry.getKey());
                return true;
            }

            return false;
        });
    }

    public <T> void setData(DataComponentType<T> type, T value) {
        this.spellData.dataComponents().add(DataComponentStorage.createUnchecked(type, value));
    }

    public <T> T getData(DataComponentType<T> type) {
        return (T) this.spellData.dataComponents().stream()
                .filter(component -> component.type().equals(type))
                .map(TypedDataComponent::value)
                .findFirst()
                .orElse(null);
    }

    public boolean isInvisible() {
        return !this.caster.hasEffect(MobEffects.INVISIBILITY) && !caster.hasEffect(SBEffects.MAGI_INVISIBILITY);
    }

    public void applyFearEffect(LivingEntity target, Vec3 source, int ticks) {
        target.setData(SBData.MOVEMENT_SOURCE, source);
        target.addEffect(new MobEffectInstance(SBEffects.FEAR, ticks, 0, true, true));
    }

    public void applyFearEffect(LivingEntity target, int ticks) {
        this.applyFearEffect(target, this.caster.position(), ticks);
    }

    public void applyTauntEffect(LivingEntity target, Vec3 source, int ticks) {
        target.setData(SBData.MOVEMENT_SOURCE, source);
        target.addEffect(new MobEffectInstance(SBEffects.TAUNT, ticks, 0, true, true));
    }

    public void applyTauntEffect(LivingEntity target, int ticks) {
        this.applyTauntEffect(target, this.caster.position(), ticks);
    }

    public void applyStormStrike(LivingEntity target, int ticks) {
        target.setData(SBData.STORMSTRIKE_OWNER.get(), this.caster.getId());
        target.addEffect(new MobEffectInstance(SBEffects.STORMSTRIKE, ticks, 0, true, true));
    }

    /**
     * Updates the cached entity entity by performing a raycast.
     * The entity remains cached for 1/2 second (10 ticks) unless a new entity is found.
     */
    private void updateTargetEntity() {
        if (this.caster instanceof Player) {
            Entity newTarget = getTargetEntity(SpellUtil.getCastRange(this.caster));

            if (newTarget != null) {
                this.cachedTarget = newTarget;
                //Change to config
                this.cachedTargetTimer = 10;
            } else if (this.cachedTargetTimer > 0) {
                this.cachedTargetTimer--;
            } else {
                this.cachedTarget = null;
            }
        } else if (this.caster instanceof Mob mob) {
            this.cachedTarget = mob.getTarget();
        }
    }

    /**
     * Gets the currently cached entity entity.
     * @return The cached entity entity, or null if no entity is found
     */
    @Nullable
    public Entity getTargetEntity() {
        return this.cachedTarget;
    }

    /**
     * Gets the entity entity using a raycast.
     * @param range The maximum range to search for entities
     * @return The entity entity, or null if none found
     */
    @Nullable
    private Entity getTargetEntity(double range) {
        Vec3 startPosition = this.caster.getEyePosition(1.0F);
        Vec3 lookVec = this.caster.getViewVector(1.0F);
        Vec3 maxLength = startPosition.add(lookVec.x * range, lookVec.y * range, lookVec.z * range);
        AABB aabb = this.caster.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0);
        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                this.caster,
                startPosition,
                maxLength,
                aabb,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR,
                range * range
        );
        BlockHitResult blockHitResult = this.caster.level().clip(setupRayTraceContext(this.caster, range, ClipContext.Fluid.NONE));

        if (hitResult == null)
            return null;

        Entity targetEntity = hitResult.getEntity();
        if (!targetEntity.isAlive() || targetEntity.isRemoved())
            return null;

        if (!blockHitResult.getType().equals(BlockHitResult.Type.MISS)) {
            double blockDistance = blockHitResult.getLocation().distanceTo(startPosition);
            if (blockDistance > targetEntity.distanceTo(this.caster)) {
                return targetEntity;
            }
        } else {
            return targetEntity;
        }

        return null;
    }

    /**
     * Prepares a ClipContext for ray cast results.
     * @param livingEntity The camera entity
     * @param distance The maximum distance of the ray cast
     * @param fluidContext The type of fluid context to determine if the ray cast should account for fluids
     * @return The clip context of the camera entity
     */
    protected static ClipContext setupRayTraceContext(LivingEntity livingEntity, double distance, ClipContext.Fluid fluidContext) {
        float pitch = livingEntity.getXRot();
        float yaw = livingEntity.getYRot();
        Vec3 fromPos = livingEntity.getEyePosition(1.0F);
        float float_3 = Mth.cos(-yaw * 0.017453292F - 3.1415927F);
        float float_4 = Mth.sin(-yaw * 0.017453292F - 3.1415927F);
        float float_5 = -Mth.cos(-pitch * 0.017453292F);
        float xComponent = float_4 * float_5;
        float yComponent = Mth.sin(-pitch * 0.017453292F);
        float zComponent = float_3 * float_5;
        Vec3 toPos = fromPos.add((double) xComponent * distance, (double) yComponent * distance,
                (double) zComponent * distance);
        return new ClipContext(fromPos, toPos, ClipContext.Block.OUTLINE, fluidContext, livingEntity);
    }

    /**
     * Plays an animation for the player. This is called server-side for all players to see the animation
     * @param animation The animation information
     */
    public void playAnimation(SBAnimation animation, float animationSpeed) {
        if (!(this.caster instanceof Player player))
            return;

        this.animationForLayer.put(animation.type().getAnimationLayer(), animation);
        PlayerAnimData animData = this.getAnimData();
        boolean success = animData.playAnimation(animation, animationSpeed);
        if (this.isClientSide() && !success) {
            PayloadHandler.resetAnimData();
        }
    }

    public void stopAnimation(SBAnimation animation) {
        if (!(this.caster instanceof Player player))
            return;

        this.animationForLayer.remove(animation.type().getAnimationLayer());
        PlayerAnimData animData = this.getAnimData();
        animData.stopAnimation(animation);
        /*if (!isClientSide()) {
            PayloadHandler.handleAnimation(player, animation, 0.0F, true);
        }*/
    }

    public void resetAnimData() {
        if (!(this.caster instanceof Player player))
            return;

        PlayerAnimData animData = this.getAnimData();
        animData.resetAnimData();
    }

    public SBAnimation getAnimationForLayer(ResourceLocation layer) {
        return this.animationForLayer.get(layer);
    }

    /**
     * Checks whether the player should remain stationary. That is to say all player movement inputs will be disregarded.
     * @return If the player is supposed to be stationary
     */
    public boolean isStationary() {
        if (this.caster instanceof Player) {
            PlayerAnimData animData = this.getAnimData();
            if (!animData.checkAnimationRule(AnimationRule.CAN_MOVE)) {
                return true;
            }
        }

        return this.stationaryTicks > 0
                || EffectManager.isRooted(this.caster)
                || this.caster.hasEffect(SBEffects.FEAR)
                || this.caster.hasEffect(SBEffects.TAUNT);
    }

    public boolean isFeared() {
        return this.caster.hasEffect(SBEffects.FEAR);
    }

    public void handleMagicShield(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        Entity entity = source.getDirectEntity();
        boolean parrySuccess = false;
        if (entity instanceof Projectile projectile && Math.abs(this.parryTick - caster.level().getGameTime()) < 8) {
            projectile.setOwner(caster);
            projectile.setData(SBData.DEFLECTED, true);

            double factor = -1;
            if (projectile instanceof AbstractArrow) {
                factor = 5;
            }

            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(factor));
            parrySuccess = true;
        }

        /*if (parrySuccess) {
            event.setCanceled(true);
        }*/
    }

    /**
     * Sets the amount of ticks the player's movement inputs should be disregarded.
     * @param ticks The duration
     */
    public void setStationaryTicks(int ticks) {
        this.stationaryTicks = ticks + 1;
    }

    public boolean isMoving() {
//        return this.forwardImpulse != 0 || this.leftImpulse != 0;
        MovementData movementData = this.caster.getData(SBData.MOVEMENT_DATA.get());
        return movementData.isMoving();
    }

    /**
     * Returns a float from 0 to 1 representing the current zoom modifier for the player's fov.
     * @return The
     */
    public float getZoom() {
        return this.zoomModifier;
    }

    /**
     * Sets the zoom modifier for the player's fov.
     * @param zoomModifier The zoom modifier
     */
    public void setZoom(float zoomModifier) {
        this.zoomModifier = zoomModifier;
    }

    /**
     * Checks if the player is channeling a spells.
     * @see ChanneledSpell
     * @return Whether the player is channeling a spells
     */
    public boolean isChargingOrChannelling() {
        return this.channelling;
    }

    /**
     * Sets whether the player is channeling a spells.
     * @param channelling If a spells is being channeled
     */
    public void setChargingOrChannelling(boolean channelling) {
        this.channelling = channelling;
        if (this.caster instanceof Player player && !this.isClientSide())
            PayloadHandler.setChargeOrChannel(player, channelling);
    }

    public Set<Integer> getSummons() {
        Set<Integer> summons = new IntOpenHashSet();
        for (var spell : this.getActiveSpells()) {
            if (spell instanceof SummonSpell summonSpell)
                summons.addAll(summonSpell.getSummons());
        }
        return summons;
    }

    /**
     * Adds a glow effect around a living entity for the player only. <b><u>MUST</u></b> be called from the client.
     * @param livingEntity The living entity that will glow
     */
    public void addGlowEffect(LivingEntity livingEntity) {
        this.glowEntities.add(livingEntity.getId());
    }

    /**
     * Removes a glow effect around a living entity.
     * @param livingEntity The living entity with the glow effect
     */
    public void removeGlowEffect(LivingEntity livingEntity) {
        this.glowEntities.remove(livingEntity.getId());
    }

    /**
     * Checks whether a living entity should be glowing for the player
     * @param livingEntity The living entity
     * @return Whether the player perceives the living entity as glowing
     */
    public boolean hasGlowEffect(LivingEntity livingEntity) {
        return this.glowEntities.contains(livingEntity.getId());
    }

    public boolean isArenaOwner(int arenaId) {
        return this.openArenas.contains(arenaId);
    }

    public void openArena(int arenaId) {
        this.openArenas.add(arenaId);
    }

    public void closeArena(int arenaId) {
        this.openArenas.remove(arenaId);
    }

    /**
     * Returns the {@link SpellEventListener} for the player.
     * @return The spells event listener
     */
    public SpellEventListener getListener() {
        return this.listener != null ? this.listener : new SpellEventListener(this.caster);
    }

    /**
     * Returns the {@link SkillHolder} for the player.
     * @return The skill holder
     */
    public SkillHolder getSkillHolder() {
        return this.skillHolder;
    }

    /**
     * Returns the {@link EffectManager} for the player.
     * @return The effect manager
     */
    public EffectManager getEffectManager() {
        return this.effectManager;
    }

    public PlayerSpellActions getSpellActions() {
        if (this.caster.level().isClientSide) {
            warn("Tried to retrieve Divine Actions from the client, but they do not exist.");
            return null;
        }

        if (this.divineActions == null)
            this.divineActions = new PlayerSpellActions((ServerPlayer) this.caster);

        return this.divineActions;
    }

    public PlayerAttackController getAttackController() {
        return this.attacker;
    }

    public PlayerAnimData getAnimData() {
        return this.attacker.getAnimData();
    }

    public boolean isClientSide() {
        return this.level.isClientSide;
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.putBoolean("CastMode", this.castMode);
        compoundTag.putBoolean("Channeling", this.channelling);
        ListTag spellList = new ListTag();
        ListTag equippedSpellList = new ListTag();
//        ListTag skillBuffList = new ListTag();
        ListTag arenaList = new ListTag();

        if (this.selectedSpell != null)
            compoundTag.putString("SelectedSpell", this.selectedSpell.location().toString());

        if (!spellSet.isEmpty()) {
            for (SpellType<?> spellType : spellSet) {
                if (spellType != null)
                    spellList.add(SpellUtil.storeSpell(spellType));
            }
        }
        compoundTag.put("Spells", spellList);

        if (!equippedSpellSet.isEmpty()) {
            for (SpellType<?> spellType : equippedSpellSet) {
                if (spellType != null)
                    equippedSpellList.add(SpellUtil.storeSpell(spellType));
            }
        }
        compoundTag.put("EquippedSpells", equippedSpellList);

/*        if (!this.skillBuffs.isEmpty()) {
            for (var entry : this.skillBuffs.entrySet()) {
                CompoundTag nbt = new CompoundTag();
                nbt.put("SkillBuff", entry.getKey().save());
                nbt.putInt("Duration", entry.getValue());
                skillBuffList.add(nbt);
            }
        }
        compoundTag.put("SkillBuffs", skillBuffList);*/

        if (!openArenas.isEmpty()) {
            for (Integer i : this.openArenas) {
                CompoundTag nbt = new CompoundTag();
                nbt.putInt("ArenaId", i);
                arenaList.add(nbt);
            }
        }
        compoundTag.put("OpenArenas", arenaList);
        compoundTag.putBoolean("hasBook", receivedBook);

        return compoundTag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        if (nbt.contains("CastMode", 99))
            this.castMode = nbt.getBoolean("CastMode");

        if (nbt.contains("Channeling", 99))
            this.channelling = nbt.getBoolean("Channeling");

        if (nbt.contains("SelectedSpell", 8))
            this.selectedSpell = AbstractSpell.getSpellByName(SpellUtil.getSpellId(nbt, "SelectedSpell"));

        if (nbt.contains("Spells", 9)) {
            ListTag spellList = nbt.getList("Spells", 10);
            Set<SpellType<?>> set = new ObjectOpenHashSet<>();
            for (int i = 0; i < spellList.size(); i++) {
                CompoundTag compoundTag = spellList.getCompound(i);
                SpellType<?> spellType = AbstractSpell.getSpellByName(SpellUtil.getSpellId(compoundTag, "Spell"));
                if (spellType != null) set.add(spellType);
            }
            this.spellSet = set;
        }
        if (nbt.contains("EquippedSpells", 9)) {
            ListTag spellList = nbt.getList("EquippedSpells", 10);
            Set<SpellType<?>> set = new ObjectOpenHashSet<>();
            for (int i = 0; i < spellList.size(); i++) {
                CompoundTag compoundTag = spellList.getCompound(i);
                SpellType<?> spellType = AbstractSpell.getSpellByName(SpellUtil.getSpellId(compoundTag, "Spell"));
                if (spellType != null) set.add(spellType);
            }
            this.equippedSpellSet = set;
        }/*
        if (nbt.contains("SkillBuffs", 9)) {
            ListTag skillBuffs = nbt.getList("SkillBuffs", 10);
            for (int i = 0; i < skillBuffs.size(); i++) {
                CompoundTag compoundTag = skillBuffs.getCompound(i);
                SkillBuff<?> skillBuff = SkillBuff.load(compoundTag.getCompound("SkillBuff"));
                int duration = compoundTag.getInt("Duration");
                this.skillBuffs.put(skillBuff, duration);
            }
        }*/
        if (nbt.contains("OpenArenas", 9)) {
            ListTag arenas = nbt.getList("OpenArenas", 10);
            IntOpenHashSet set = new IntOpenHashSet();
            for (int i = 0; i < arenas.size(); i++) {
                CompoundTag compoundTag = arenas.getCompound(i);
                set.add(compoundTag.getInt("ArenaId"));
            }
            this.openArenas = set;
        }
        this.receivedBook = nbt.getBoolean("hasBook");
    }
}
