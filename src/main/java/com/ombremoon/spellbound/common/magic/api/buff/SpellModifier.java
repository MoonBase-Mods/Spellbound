package com.ombremoon.spellbound.common.magic.api.buff;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.ombremoon.spellbound.main.CommonClass;
import com.ombremoon.spellbound.common.init.SBSpells;
import com.ombremoon.spellbound.common.magic.SpellPath;
import com.ombremoon.spellbound.common.magic.api.SpellType;
import com.ombremoon.spellbound.common.magic.skills.ModifierSkill;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * Used to modify certain attributes (specifically mana, duration, potency, or cast chance) of a path or category of spells. Spell modifiers must be registered in the *insert event here* and used as parameters for {@link ModifierSkill}s.
 * @see SkillBuff#SPELL_MODIFIER
 * @param id The resource location of the spells modifier
 * @param modifierType The type of attribute that modifier affects
 * @param spellPredicate The condition necessary for the modifier to take effect
 * @param modifier The amount the attribute is modified by. Modifiers are <b><u>ALWAYS</u></b> multiplicative.
 */
public record SpellModifier(ResourceLocation id, ModifierType modifierType, BiPredicate<SpellType<?>, LivingEntity> spellPredicate, float modifier, float stackMultiplier, int maxStacks) {
    private static final Map<ResourceLocation, SpellModifier> MODIFIER_REGISTRY = new HashMap<>();
    public static final Codec<SpellModifier> CODEC = ResourceLocation.CODEC
            .comapFlatMap(
                    location -> {
                        if (!MODIFIER_REGISTRY.containsKey(location)) {
                            return DataResult.error(() -> "Tried to serialize unregistered spell modifier: " + location);
                        } else  {
                            return DataResult.success(SpellModifier.getTypeFromLocation(location));
                        }
                    },
                    SpellModifier::id
            );
    public static final StreamCodec<ByteBuf, SpellModifier> STREAM_CODEC = ResourceLocation.STREAM_CODEC
            .map(SpellModifier::getTypeFromLocation, SpellModifier::id);

    //Skill
    public static final SpellModifier FIRE_RING = registerModifier("fire_ring", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.FIRE, 0.25F);
    public static final SpellModifier CHARGED_ATMOSPHERE = registerModifier("charged_atmosphere", ModifierType.MANA, (spell, target) -> spell.getIdentifiablePath() == SpellPath.SHOCK, -0.25F);
    public static final SpellModifier COLD_SHROUD_MANA = registerModifier("cold_shroud_mana", ModifierType.MANA, (spell, target) -> spell.getIdentifiablePath() == SpellPath.FROST, -0.25F);
    public static final SpellModifier COLD_SHROUD_POTENCY = registerModifier("cold_shroud_potency", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.FROST, 0.25F);
    public static final SpellModifier ALLIED_COLD_SHROUD_MANA = registerModifier("allied_cold_shroud_mana", ModifierType.MANA, (spell, target) -> spell.getIdentifiablePath() == SpellPath.FROST, -0.125F);
    public static final SpellModifier ALLIED_COLD_SHROUD_POTENCY = registerModifier("allied_cold_shroud_potency", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.FROST, 0.125F);
    public static final SpellModifier POWERED_BOOTS = registerModifier("powered_boots", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.SHOCK, 0.2F);
    public static final SpellModifier ELECTRIC_ORB = registerModifier("electric_orb", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.SHOCK, 0.05F, 6);
    public static final SpellModifier FEAR = registerModifier("fear", ModifierType.POTENCY, (spellType, target) -> true, -0.25F);
//    public static final SpellModifier GALE_FORCE = registerModifier("gale_force", ModifierType.DURATION, path -> path == SBSpells.CYCLONE.get(), 2F);
    public static final SpellModifier KINETIC_FLOW = registerModifier("kinetic_flow", ModifierType.POTENCY, (spell, target) -> spell.getPath() == SpellPath.RUIN && spell.getSubPath() == SpellPath.FROST, 0.2F);
    public static final SpellModifier LIBRARIAN = registerModifier("librarian", ModifierType.SPELL_XP, (spell, target) -> true, 0.25F);
    public static final SpellModifier POISON_ESSENCE = registerModifier("poison_essence", ModifierType.POTENCY, (spell, target) -> spell == SBSpells.WILD_MUSHROOM.get(), 0.25F);
    public static final SpellModifier REPRISAL = registerModifier("reprisal", ModifierType.POTENCY, (spellType, target) -> spellType.getPath() == SpellPath.DIVINE, 0.5F);
    public static final SpellModifier RESIDUAL_DISRUPTION = registerModifier("residual_disruption", ModifierType.CAST_CHANCE, (spell, target) -> true, -0.5F);
    public static final SpellModifier SUPERCHARGE = registerModifier("supercharge", ModifierType.POTENCY, (spell, target) -> spell.getIdentifiablePath() == SpellPath.SHOCK, 0.5F, 3);
    public static final SpellModifier SYNTHESIS = registerModifier("synthesis", ModifierType.MANA, (spell, target) -> spell == SBSpells.WILD_MUSHROOM.get(), -1.0F);
    public static final SpellModifier UNFOCUSED = registerModifier("unfocused", ModifierType.POTENCY, (spell, target) -> true, -0.1F);
    public static final SpellModifier UNWANTED_GUESTS = registerModifier("unwanted_guests", ModifierType.POTENCY, (spellType, target) -> true, -0.1F);

    //Set bonus
    public static final SpellModifier PYROMANCER_SET = registerModifier("pyromancer_set_bonus", ModifierType.POTENCY, (spellType, target) -> spellType.getIdentifiablePath() == SpellPath.FIRE, 0.2F);
    public static final SpellModifier STORMWEAVER_SET = registerModifier("stormweaver_set_bonus", ModifierType.POTENCY, (spellType, target) -> spellType.getIdentifiablePath() == SpellPath.SHOCK, 0.2F);
    public static final SpellModifier CRYOMANCER_SET = registerModifier("cryomancer_set_bonus", ModifierType.POTENCY, (spellType, target) -> spellType.getIdentifiablePath() == SpellPath.FROST, 0.2F);
    public static final SpellModifier TRANSFIG_SET = registerModifier("transfig_set_bonus", ModifierType.POTENCY, (spellType, target) -> spellType.getPath() == SpellPath.TRANSFIGURATION, 0.2F);
  
    //Familiar
    public static final SpellModifier MURKY_HABITAT = registerModifier("murky_habitat", ModifierType.POTENCY, (spellType, target) -> true, 0.1F);
    public static final SpellModifier BLOOD_MAGIC = registerModifier("blood_magic", ModifierType.POTENCY, ((spellType, livingEntity) -> true), 0.1f);

    //Misc
    public static final SpellModifier DIVINE_PHIAL = registerModifier("divine_phial", ModifierType.POTENCY, (spellType, living) -> spellType.getPath() == SpellPath.DIVINE, 0.1F);
    public static final SpellModifier CURSED_PHIAL = registerModifier("cursed_phial", ModifierType.POTENCY, (spellType, living) -> spellType.getIdentifiablePath() == SpellPath.DARK_DIVINE, 0.1F);

    private static SpellModifier registerModifier(String name, ModifierType type, BiPredicate<SpellType<?>, LivingEntity> spellPredicate, float modifier, float stackMultiplier, int maxStacks) {
        SpellModifier spellModifier = new SpellModifier(CommonClass.customLocation(name), type, spellPredicate, modifier, stackMultiplier, maxStacks);
        registerModifier(spellModifier);
        return spellModifier;
    }

    private static SpellModifier registerModifier(String name, ModifierType type, BiPredicate<SpellType<?>, LivingEntity> spellPredicate, float modifier, int maxStacks) {
        return registerModifier(name, type, spellPredicate, modifier, modifier, maxStacks);
    }

    private static SpellModifier registerModifier(String name, ModifierType type, BiPredicate<SpellType<?>, LivingEntity> spellPredicate, float modifier) {
        return registerModifier(name, type, spellPredicate, modifier, 0.0F, 0);
    }

    public static void registerModifier(SpellModifier modifier) {
        if (MODIFIER_REGISTRY.containsValue(modifier)) throw new IllegalStateException("Modifier " + modifier + " has already been registered");
        MODIFIER_REGISTRY.putIfAbsent(modifier.id(), modifier);
    }

    public static SpellModifier getTypeFromLocation(ResourceLocation resourceLocation) {
        return MODIFIER_REGISTRY.getOrDefault(resourceLocation, null);
    }

    public boolean isStackable() {
        return this.stackMultiplier > 0.0F && this.maxStacks > 0;
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", this.id.toString());
        return tag;
    }

    @Nullable
    public static SpellModifier fromNBT(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        return getTypeFromLocation(id);
    }

    @Override
    public String toString() {
        return id().toString();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        } else {
            return other instanceof SpellModifier spellModifier && id().equals(spellModifier.id());
        }
    }

    @Override
    public int hashCode() {
        int i = this.id.hashCode();
        i = 31 * i + this.modifierType.hashCode();
        return 31 * i + Float.floatToIntBits(this.modifier);
    }
}
