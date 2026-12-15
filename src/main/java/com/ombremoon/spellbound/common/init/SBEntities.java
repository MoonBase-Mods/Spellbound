package com.ombremoon.spellbound.common.init;

import com.ombremoon.spellbound.common.world.entity.living.*;
import com.ombremoon.spellbound.common.world.entity.living.familiars.CatEntity;
import com.ombremoon.spellbound.common.world.entity.living.familiars.FrogEntity;
import com.ombremoon.spellbound.common.world.entity.living.familiars.OwlEntity;
import com.ombremoon.spellbound.common.world.entity.living.wildmushroom.GiantMushroom;
import com.ombremoon.spellbound.common.world.entity.living.wildmushroom.MiniMushroom;
import com.ombremoon.spellbound.common.world.entity.misc.ShadowMist;
import com.ombremoon.spellbound.common.world.entity.misc.WatchfulEye;
import com.ombremoon.spellbound.common.world.entity.projectile.*;
import com.ombremoon.spellbound.main.Constants;
import com.ombremoon.spellbound.common.world.entity.spell.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SBEntities {
    public static final List<AttributesRegister<?>> SUPPLIERS = new ArrayList<>();
    public static final List<Supplier<? extends EntityType<?>>> MOBS = new ArrayList<>();
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister
            .create(Registries.ENTITY_TYPE, Constants.MOD_ID);

    public static final Supplier<EntityType<TestDummy>> TEST_DUMMY = registerMob("test_dummy", TestDummy::new, MobCategory.MISC, 0.6F, 1.8F, 8, TestDummy::createTestDummyAttributes);

    public static final Supplier<EntityType<SpellBroker>> SPELL_BROKER = registerMob("spell_broker", SpellBroker::new, MobCategory.CREATURE, 0.9F, 1.95F, 8, SpellBroker::createAttributes);

    public static final Supplier<EntityType<SeekingMagicProjectile>> SEEKING_PROJECTILE = registerEntity("seeking_projectile", SeekingMagicProjectile::new, 1f, 1f);

    //Familiars
    public static final Supplier<EntityType<OwlEntity>> OWL = registerMob("owl", OwlEntity::new, MobCategory.MISC, 1f, 1f, 8, OwlEntity::createAttributes, false);
    public static final Supplier<EntityType<FrogEntity>> FROG = registerMob("frog", FrogEntity::new, MobCategory.MISC, 1f, 1f, 8, FrogEntity::createAttributes, false);
    public static final Supplier<EntityType<CatEntity>> CAT = registerMob("cat", CatEntity::new, MobCategory.MISC, 1f, 1f, 8, CatEntity::createAttributes, false);

    //Spells
    public static final Supplier<EntityType<Fireball>> FIREBALL = registerEntity("fireball", Fireball::new, 0.5F, 0.5F);
    public static final Supplier<EntityType<FireRing>> FIRE_RING = registerEntity("fire_ring", FireRing::new, 7.0F, 2.0F);
    public static final Supplier<EntityType<SolarRay>> SOLAR_RAY = registerEntity("solar_ray", SolarRay::new, 0.5F, 1.7F);
    public static final Supplier<EntityType<ShatteringCrystal>> SHATTERING_CRYSTAL = registerEntity("shattering_crystal", ShatteringCrystal::new, 1.2F, 2.5F);
    public static final Supplier<EntityType<IceBolt>> ICE_BOLT = registerEntity("ice_bolt", IceBolt::new, 0.5F, 0.5F);
    public static final Supplier<EntityType<IceMist>> ICE_MIST = registerEntity("ice_mist", IceMist::new, 3.0F, 1.5F);
    public static final Supplier<EntityType<ElectricOrb>> ELECTRIC_ORB = registerEntity("electric_orb", ElectricOrb::new, 0.5F, 0.5F, 1);
    public static final Supplier<EntityType<StormstrikeBolt>> STORMSTRIKE_BOLT = registerEntity("stormstrike_bolt", StormstrikeBolt::new, 0.5F, 0.5F);
    public static final Supplier<EntityType<StormRift>> STORM_RIFT = registerEntity("storm_rift", StormRift::new, 1.9F, 2.9F);
    public static final Supplier<EntityType<StormCloud>> STORM_CLOUD = registerEntity("storm_cloud", StormCloud::new, 7.9F, 2.9F);
    public static final Supplier<EntityType<StormBolt>> STORM_BOLT = registerEntity("storm_bolt", StormBolt::new, 0.5F, 0.5F);
    public static final Supplier<EntityType<ShadowGate>> SHADOW_GATE = registerEntity("shadow_gate", ShadowGate::new, 1.2F, 2.5F);
    public static final Supplier<EntityType<WildMushroom>> MUSHROOM = registerEntity("wild_mushroom", WildMushroom::new, 0.9F, 0.9F);
    public static final Supplier<EntityType<SacredBlade>> SACRED_BLADE = registerEntity("sacred_blade", SacredBlade::new, 2.5F, 0.5F);
    public static final Supplier<EntityType<GoldenDart>> GOLDEN_DART = registerEntity("golden_dart", GoldenDart::new, 0.5F, 0.5F, 1);
    public static final Supplier<EntityType<HealingBlossom>> HEALING_BLOSSOM = registerEntity("healing_blossom", HealingBlossom::new, 0.9F, 0.9F);
    public static final Supplier<EntityType<CursedRune>> CURSED_RUNE = registerEntity("cursed_rune", CursedRune::new, 1.9F, 0.2F);
    public static final Supplier<EntityType<ShadowVeil>> SHADOW_VEIL = registerEntity("shadow_veil", ShadowVeil::new, 5.4F, 5.9F);
//    public static final Supplier<EntityType<Cyclone>> CYCLONE = registerEntity("cyclone", Cyclone::new, 3.0F, 3.0F);
    public static final Supplier<EntityType<Hail>> HAIL = registerEntity("hail", Hail::new, 3.0F, 3.0F);

    //Summon Entities
    //public static final Supplier<EntityType<TotemSpiritEntity>> TOTEM_SPIRIT = registerMob("totem_spirit", TotemSpiritEntity::new, MobCategory.CREATURE, 1f, 1f, 8, LivingShadow::createLivingShadowAttributes, false);
    public static final Supplier<EntityType<SpectralWolf>> SPECTRAL_WOLF = registerMob("spectral_wolf", SpectralWolf::new, MobCategory.CREATURE, true, 0.6F, 0.85F, 0.68F, 10, SpectralWolf::createSpectralWolfAttributes, false);
    public static final Supplier<EntityType<Hellhound>> HELLHOUND = registerMob("hellhound", Hellhound::new, MobCategory.CREATURE, true, 0.6F, 0.85F, 0.68F, 10, Hellhound::createHellhoundAttributes, false);
    public static final Supplier<EntityType<ShadowWolf>> SHADOW_WOLF = registerMob("shadow_wolf", ShadowWolf::new, MobCategory.CREATURE, true, 0.6F, 0.85F, 0.68F, 10, ShadowWolf::createShadowWolfAttributes, false);
    public static final Supplier<EntityType<BoundArrow>> BOUND_ARROW = registerEntity("bound_arrow", BoundArrow::new, 0.5F, 0.5F, 0.13F, 20);
    public static final Supplier<EntityType<MiniMushroom>> MINI_MUSHROOM = registerMob("mini_mushroom", MiniMushroom::new, MobCategory.MONSTER, 1f, 1f, 8, MiniMushroom::createMiniMushroomAttributes);
    public static final Supplier<EntityType<GiantMushroom>> GIANT_MUSHROOM = registerMob("giant_mushroom", GiantMushroom::new, MobCategory.MONSTER, 4.6F, 6.0F, 3.5F, 8, GiantMushroom::createGiantMushroomAttributes, false);
    public static final Supplier<EntityType<MushroomProjectile>> MUSHROOM_PROJECTILE = registerEntity("mushroom_projectile", MushroomProjectile::new, 0.7F, 0.7F);

    //Divine Entities
    public static final Supplier<EntityType<Valkyr>> VALKYR = registerMob("valkyr", Valkyr::new, MobCategory.CREATURE,0.6F, 1.95F, 8, Valkyr::createValkyrAttributes, false);
    public static final Supplier<EntityType<ThrownPhial>> PHIAL = registerEntity("phial", ThrownPhial::new, 0.25F, 0.25F, 10);

    //Deception Entities
    public static final Supplier<EntityType<ShadowMist>> SHADOW_MIST = registerEntity("shadow_mist", ShadowMist::new,1.4F, 3.4F);
    public static final Supplier<EntityType<WatchfulEye>> WATCHFUL_EYE = registerMob("watchful_eye", WatchfulEye::new, MobCategory.MONSTER, 0.9F, 0.9F, 8, WatchfulEye::createWatchfulEyeAttributes, false);
    public static final Supplier<EntityType<LivingShadow>> LIVING_SHADOW = registerMob("living_shadow", LivingShadow::new, MobCategory.CREATURE, false, 0.6F, 1.95F, 8, LivingShadow::createLivingShadowAttributes, false);
    public static final Supplier<EntityType<DungeonShadow>> DUNGEON_SHADOW = registerMob("dungeon_shadow", DungeonShadow::new, MobCategory.CREATURE,0.6F, 1.95F, 8, DungeonShadow::createDungeonShadowAttributes, false);

    protected static <T extends Mob> Supplier<EntityType<T>> registerMob(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, int clientTrackingRange, Supplier<AttributeSupplier.Builder> attributeSupplier) {
        return registerMob(name, factory, category, false, width, height, clientTrackingRange, attributeSupplier, true);
    }

    protected static <T extends Mob> Supplier<EntityType<T>> registerMob(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, int clientTrackingRange, Supplier<AttributeSupplier.Builder> attributeSupplier, boolean hasLoot) {
        return registerMob(name, factory, category, width, height, height * 0.85F, clientTrackingRange, attributeSupplier, hasLoot);
    }

    protected static <T extends Mob> Supplier<EntityType<T>> registerMob(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, float eyeHeight, int clientTrackingRange, Supplier<AttributeSupplier.Builder> attributeSupplier, boolean hasLoot) {
        return registerMob(name, factory, category, true, width, height, eyeHeight, clientTrackingRange, attributeSupplier, hasLoot);
    }

    protected static <T extends Mob> Supplier<EntityType<T>> registerMob(String name, EntityType.EntityFactory<T> factory, MobCategory category, boolean fireImmune, float width, float height, int clientTrackingRange, Supplier<AttributeSupplier.Builder> attributeSupplier, boolean hasLoot) {
        return registerMob(name, factory, category, true, width, height, height * 0.85F, clientTrackingRange, attributeSupplier, hasLoot);
    }

    protected static <T extends Mob> Supplier<EntityType<T>> registerMob(String name, EntityType.EntityFactory<T> factory, MobCategory mobCategory, boolean fireImmune, float width, float height, float eyeHeight, int clientTrackingRange, Supplier<AttributeSupplier.Builder> attributeSupplier, boolean hasLoot) {
        EntityType.Builder<T> builder = EntityType.Builder.of(factory, mobCategory).sized(width, height).eyeHeight(eyeHeight).clientTrackingRange(clientTrackingRange);

        if (fireImmune) {
            builder.fireImmune();
        }

        var entitySupplier = SBEntities.ENTITIES.register(name, () -> {
            EntityType<T> entityType = builder.build(name);
            if (attributeSupplier != null) {
                SUPPLIERS.add(new AttributesRegister<>(() -> entityType, attributeSupplier));
            }
            return entityType;
        });
        if (hasLoot) MOBS.add(entitySupplier);
        return entitySupplier;
    }

    protected static <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, EntityType.EntityFactory<T> factory, float width, float height, float eyeHeight, int updateInterval) {
        EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).eyeHeight(eyeHeight).fireImmune().clientTrackingRange(4).updateInterval(updateInterval);

        return SBEntities.ENTITIES.register(name, () -> {
            return builder.build(name);
        });
    }

    protected static <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, EntityType.EntityFactory<T> factory, float width, float height, int updateInterval) {
        EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).fireImmune().clientTrackingRange(4).updateInterval(updateInterval);

        return SBEntities.ENTITIES.register(name, () -> {
            return builder.build(name);
        });
    }

    protected static <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return registerEntity(name, factory, width, height, 3);
    }

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public record AttributesRegister<E extends LivingEntity>(Supplier<EntityType<E>> entityTypeSupplier, Supplier<AttributeSupplier.Builder> attributeSupplier) {}
}
