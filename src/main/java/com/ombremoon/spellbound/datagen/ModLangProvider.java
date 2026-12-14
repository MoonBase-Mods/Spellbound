package com.ombremoon.spellbound.datagen;

import com.google.common.collect.ImmutableMap;
import com.ombremoon.spellbound.common.init.*;
import com.ombremoon.spellbound.common.magic.SpellPath;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.common.magic.api.SpellType;
import com.ombremoon.spellbound.common.magic.skills.FamiliarAffinity;
import com.ombremoon.spellbound.common.magic.skills.PseudoSkillProvider;
import com.ombremoon.spellbound.common.magic.skills.Skill;
import com.ombremoon.spellbound.common.magic.skills.SkillProvider;
import com.ombremoon.spellbound.common.world.item.ChalkItem;
import com.ombremoon.spellbound.main.Constants;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class ModLangProvider extends LanguageProvider {

    protected static final Map<String, String> REPLACE_LIST = ImmutableMap.of(
            "tnt", "TNT",
            "sus", "",
            "magis", "Magi's",
            "architects", "Architect's",
            "swindlers", "Swindler's",
            "dolphins", "Dolphin's",
            "mermaids", "Mermaids's",
            "artisans", "Artisan's",
            "assassins", "Assassin's"
    );

    public ModLangProvider(PackOutput gen) {
        super(gen, Constants.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        SBItems.ITEMS.getEntries().forEach(this::itemLang);
        SBSpells.SPELL_TYPES.getEntries().forEach(this::spellLang);
        SBSkills.SKILLS.getEntries().forEach(this::skillLang);
        SBBlocks.BLOCKS.getEntries().forEach(this::blockLang);
        SBEntities.ENTITIES.getEntries().forEach(this::entityLang);
        SBEffects.EFFECTS.getEntries().forEach(this::effectLang);
        SBAttributes.ATTRIBUTES.getEntries().forEach(this::attributeLang);
        SBAffinities.REGISTRY.values().forEach(this::affinityLang);
        SBPaintingVariants.PAINTINGS.forEach(this::defaultPaintingLang);

        pathLang();
        manualEntries();
    }

    protected void itemLang(DeferredHolder<Item, ? extends Item> entry) {
        if (!(entry.get() instanceof BlockItem && !(entry.get() instanceof ChalkItem)) || entry.get() instanceof ItemNameBlockItem) {
            addItem(entry, checkReplace(entry));
        }
    }

    protected void spellLang(DeferredHolder<SpellType<?>, ? extends SpellType<?>> entry) {
        add(entry.get().createSpell().getNameId(), checkReplace(entry));
    }

    protected void pathLang() {
        for (SpellPath path : SpellPath.values()) {
            add("spellbound.path." + path.getSerializedName(), checkReplace(path.getSerializedName()));
        }
    }

    protected void skillLang(DeferredHolder<Skill, ? extends Skill> entry) {
        Skill skill = entry.get();
        add(skill.getNameId(), checkReplace(entry));

        for (SkillProvider provider : skill.getPseudoChoices()) {
            if (provider instanceof PseudoSkillProvider pseudo) {
                ResourceLocation location = pseudo.location();
                add("skill." + location.getNamespace() + "." + location.getPath(), checkReplace(location));
            }
        }
    }

    protected void attributeLang(DeferredHolder<Attribute,? extends Attribute> entry) {
        add(entry.get().getDescriptionId(), checkReplace(entry));
    }

    protected void affinityLang(FamiliarAffinity affinity) {
        add(affinity.getName().getString(), checkReplace(affinity.location()));
    }

    protected void blockLang(DeferredHolder<Block, ? extends Block> entry) {
        addBlock(entry, checkReplace(entry));
    }

    protected void entityLang(DeferredHolder<EntityType<?>, ? extends EntityType<?>> entry) {
        addEntityType(entry, checkReplace(entry));
    }

    protected void effectLang(DeferredHolder<MobEffect, ? extends MobEffect> entry) {
        addEffect(entry, checkReplace(entry));
    }

    protected void defaultPaintingLang(ResourceKey<PaintingVariant> entry) {
        ResourceLocation location = entry.location();
        String key = location.getNamespace();
        String path = location.getPath();
        add("painting." + key + "." + path + ".title", checkReplace(location));
        add("painting." + key + "." + path + ".author", "PiediLerci");
    }

    protected void manualEntries() {
        skillDescriptions();
        guideContents();
        affinityDescriptions();
        riddleDescriptions();
        runeEntries();

        add("item.spellbound.shard_satchel.limit", "Can hold up to %s of each catalyst shard.");
        add("item.spellbound.shard_satchel.total_limit", "Currently holding %s/%s shards");

        add("spellbound.familiars.equipped", "Familiar Equipped: %1$s");
        add("spellbound.familiars.rebirthed", "Familiar Rebirthed: %1$s");
        add("spellbound.familiars.tooltip.equip", "Equip this familiar.");
        add("spellbound.familiars.tooltip.rebirths", "Rebirths: %1$s");
        add("spellbound.familiars.tooltip.rebirths1", "Familiars can be rebirthed at bond level 5.");
        add("spellbound.familiars.tooltip.rebirths2", "This will reset skills but buffs stats.");

        add("spellbound.toast.spell_level_up", "%s has reached Level %s");
        add("spellbound.toast.path_level_up", "%s path has reached Level %s");
        add("spellbound.toast.scrap_unlocked", "New book entry unlocked");
        add("spellbound.toast.book_acquired", "New book acquired");

        add("spellbound.familiar_type.utility", "Utility");
        add("spellbound.familiar_type.hybrid", "Hybrid");
        add("spellbound.familiar_type.combat", "Combat");

        add("chat.spelltome.awardxp", "Spell already known. +10 spells XP.");
        add("chat.spelltome.nospell", "This spells tome is blank.");
        add("chat.spelltome.spellunlocked", "Spell unlocked: ");
        add("tooltip.spellbound.holdshift", "Hold Shift for more information.");
        add("tooltip.spelltome.testing", "DO NOT USE. This spell is WIP and may change.");
        add("tooltip.skill.testing", "DO NOT USE. This skill is WIP and may change.");

        add("spellbound.default_damage", "Damage");
        add("spellbound.sb_generic", "Magic Damage");
        add("spellbound.physical_damage", "Physical Damage");
        add("spellbound.ruin_fire", "Fire Damage");
        add("spellbound.ruin_frost", "Frost Damage");
        add("spellbound.ruin_shock", "Shock Damage");
        add("spellbound.holy", "Holy Damage");

        add("spellbound.path.level", "Lvl");

        add("command.spellbound.spellunknown", "You don't know the spells %1$s.");
        add("command.spellbound.spellforgot", "%s has been forgotten successfully.");
        add("command.spellbound.alreadyknown", "%s is already known.");
        add("command.spellbound.singleskilllearnt", "%s has been unlocked.");
        add("command.spellbound.learntskills", "All skills unlocked for %s");
        add("command.spellbound.spelllearnt", "%s has been learnt.");
        
        add("itemGroup.spellbound", "Spellbound🪄");
        add("spellbound.transfiguration_armor.buff", "+12.5% Transfiguration Spell Duration");

        add("item.spellbound.interstellare_music_disc_desc", "piedilerci - Interstellare");
        add("item.spellbound.mana_bottle_name", "Bottle o' Mana");
    }

    protected void affinityDescriptions() {
        add("spellbound.affinity.description.nights_eye", "Grants the summoner night vision.");
        add("spellbound.affinity.description.steel_feathers", "Familiar gains 10% increased health");
        add("spellbound.affinity.description.phantom_shield", "Phantoms no longer spawn when the summoner doesn't sleep.");
        add("spellbound.affinity.description.owl_vision", "Summoner gains 20% spell casting range.");
        add("spellbound.affinity.description.cloudless_speed", "Summoner gains 20% speed when above Y=120.");
        add("spellbound.affinity.description.twisted_head", "Familiar makes a loud sound when an enemy approaches from behind. (30 second cooldown)");

        add("spellbound.affinity.description.spectral_hops", "Increases summoners jump height.");
        add("spellbound.affinity.description.submerged", "Increases familiar damage and regeneration after being submerged in water.");
        add("spellbound.affinity.description.magma_digestion", "Magma cubes have a chance to drop frog lights.");
        add("spellbound.affinity.description.elongated_tongue", "Summoner gains increased block/entity reach.");
        add("spellbound.affinity.description.murky_habitat", "Summoner gains +10% spell potency in swamps.");
        add("spellbound.affinity.description.slimey_expulsion", "Summoners attacks slow their entity.");

        add("spellbound.affinity.description.sharpened_claws", "Familiars attacks inflict blood loss.");
        add("spellbound.affinity.description.natural_predator", "Familiar gains +1 damage and +10% health.");
        add("spellbound.affinity.description.blood_thirsty", "Foes inflicted with blood loss take +10% damage from familiar.");
        add("spellbound.affinity.description.feline_pounce", "Familiars first attack will be a pounce with increased attack range.");
        add("spellbound.affinity.description.blood_magic", "Blood loss in proximity of familiar grants summoner +10% spell potency.");
        add("spellbound.affinity.description.nine_lives", "When the familiar dies it revives with 20% max health. (5 minute cooldown)");
    }

    protected void guideContents() {
        add("guide.general.novice_spells", "Novice Spells");
        add("guide.general.apprentice_spells", "Apprentice Spells");
        add("guide.general.adept_spells", "Adept Spells");
        add("guide.general.expert_spells", "Expert Spells");
        add("guide.general.master_spells", "Master Spells");

        add("guide.contents.title", "Table of Spells:");
        add("guide.general.table_contents", "Table of Contents:");
        add("guide.element.spell_info", "Spell Info");
        add("guide.element.spell_info.spell_mastery", "Spell Mastery: %1$s");
        add("guide.element.spell_info.damage", "Damage: %1$s");
        add("guide.element.spell_info.mana_cost", "Mana Cost: %1$s");
        add("guide.element.spell_info.cast_time", "Cast Time: %1$s");
        add("guide.element.spell_info.duration", "Duration: %1$s");
        add("guide.element.spell_info.mana_per_tick", "Mana/Tick: %1$s");
        add("guide.element.spell_border.element", "Element: ");
        add("guide.element.spell_border.mastery", "Mastery: %1$s");
        add("guide.element.multiblock.open", "Click to open Multiblock inspector.");
        add("guide.general.path_items", "Path Items");
        add("guide.basic.locked_book", "Discover this book to unlock the shortcut.");
        add("guide.basic.open_book", "Open %1$s");

        basicContents();
        ruinContents();
        transfigContents();
        summonContents();
        divineGuideContents();
        deceptionGuideContents();
    }

    private void addSpellContents(SpellPath path, SpellType<?> spell, String lore, String bossLore) {
        add("guide." + path.name() + "." + spell.location().getPath() + ".lore", lore);
        add("guide." + path.name() + "." + spell.location().getPath() + ".boss_lore", bossLore);
    }

    private void basicContents() {
        add("guide.basic.contents", "Book Contents");
        add("guide.basic.contributors", "Contributors");
        add("guide.basic.dev_team", "Development Team");
        add("guide.basic.past_contributors", "Former Contributors");
        add("guide.basic.spell_research", "Spell Research");

        //§§r

        add("guide.basic.restart", "Jump To Start");
        add("guide.basic.discord", "§lDiscord§r");
        add("guide.basic.bugs", "§lBug Reports§r");
        add("guide.basic.blurb", "Welcome fellow Magi, to the world of §lSpellbound!§r I present to you the first in many books documenting the arcane. " + "Let this book act as your guide, introducing you to the different paths of magic to follow, and the plethora of mysteries yet to be discovered.⭐");
        add("guide.basic.spellbound", "What is Spellbound?");
        add("guide.basic.description1", "The magical world of Spellbound puts an emphasis on your choices to §lcraft your experience.§r");
        add("guide.basic.description2", "Unlock powerful spells, each with their own set of unique upgrades, fight dangerous foes in otherworldly dimensions, explore the dark arts or " + "become a peaceful saint.\n\n§l§nThe path is yours to decide.§r");
        add("guide.basic.spell_paths", "Spell Paths");
        add("guide.basic.spell_paths1", "All spells are broken up into §l5 spell paths§r: §oRuin, Transfiguration, Summons, Divine and Deception§r");
        add("guide.basic.spell_paths_cont", "Spell Paths Cont.");
        add("guide.basic.ruin", "§4§l§nRuin§r is the path of §4§nelemental energy§r, destruction and chaos. The Ruin path can be broken down into additional §4sub-paths§r: §oFire, Frost,§r §oand Shock (for now).§r" + "§r Each sub-path has a unique effect that is applied to targets after taking enough damage.");
        add("guide.basic.transfiguration", "§2§l§nTransfiguration§r is the path of §2§nalchemy§r and conversion. Offering §outility§r. Transfiguration spells are essential in almost every arsenal. Learn how to perform spells on an even grander scale through §2rituals.§r");
        add("guide.basic.summons", "§1§l§nSummons§r is the path §1§nconjuration.§r Bring forth allies from beyond the grave, or other dimensions, to fight in your stead. Befriend §1familiars§r to aid you in your journey.");
        add("guide.basic.divine", "§e§l§nDivine§r is the path of §e§nlight and darkness.§r" +"§r Aid your allies and smite the undead, or curse your enemies and steal their life force." + "§r Divine forces fuel your power, but beware: for every action taken, §ejudgement§r will be passed.");
        add("guide.basic.deception", "§5§l§nDeception§r is the path of §5§nillusions and trickery.§r Masters of the art strike from the shadows, during least expect moments. Rumors say that it exists a place beyond mortal reach, §5housing secrets§r for those determined enough to uncover them.");
        add("guide.basic.general_items", "General Items");
        add("guide.basic.arcanthus", "A magical flower found in flower fields, §lArcanthus§r is the primal way for a Magi to introduce itself to this world of magic. It is used to craft §omagic essence§r.");
        add("guide.basic.magic_essence", "§lMagic Essence§r is the core of all magic items in this world, it utilizes the magical properties of §oArcanthus§r to enhance its host object or perform powerful rituals.");
        add("guide.basic.mana_tear", "As you and your spells grow stronger, the mana required significantly increases. §lMana Tears§r are the way to permanently increase your §omana reserves.§r");
        add("guide.basic.mana_bottle", "When low on mana, §lBottles o' Mana§r are a quick way to replenish it. These can be found around the world or collected from §oMana Siphons.§r");
        add("guide.basic.general_items_cont", "General Items Cont.");
        add("guide.basic.magic_shield", "A regular shield is not enough to mitigate the damage from magic. With a Magic Shield, Magi can not only block spell damage, but §odeflect projectiles§r if timed properly in the offhand.");
        add("guide.basic.mana_siphon", "§lMana Siphons§r collect mana from nearby entities when activated with §oMagic Essence.§r Mana stored can be collected directly or in §oBottles o' Mana§r");
        add("guide.basic.workbench1", "A §lMagi's Workbench§r it's the most important tool for spell growth. There you can §oview, swap out, and §lupgrade§r your spells as you progress through the world.");
        add("guide.basic.book_recipes", "Book Recipes");
        add("guide.basic.book_recipes_cont", "Book Recipes Cont.");
        add("guide.basic.guide_books", "§lGuide Books§r are essential for any Magi, new or old. Within them one can find all relevant information about its corresponding path: ");
        add("guide.basic.guide_books1", "▪ Path Overview");
        add("guide.basic.guide_books2", "▪ Unique Path §oMechanics");
        add("guide.basic.guide_books3", "▪ Path Lore");
        add("guide.basic.guide_books4", "▪ Path Specific Items");
        add("guide.basic.guide_books5", "▪ Spell Info & Acquisition");
        add("guide.basic.guide_books6", "§lNote: Content will be added with each update§r");
        add("guide.basic.spell_broker", "Located in a secluded tower in the forest and sometimes seen roaming the lands is a shady fellow: the §lSpell Broker.§r");
        add("guide.basic.spell_broker1", "Carrying spells he could only have obtained through suspicious means, the Broker seeks to §ltrade§r object of magical value.");
        add("guide.basic.page_scraps", "Magic Research &\nPage Scraps");
        add("guide.basic.page_scraps1", "Path-specific §lbooks§r hold key information about spell acquisition and path mechanics, but are §lencrypted§r and need a cypher");
        add("guide.basic.page_scraps2", "§lPage scraps§r can be obtained around the world through various actions, §ldeciphering§r certain entries in a book.");
        add("guide.basic.page_scraps3", "Explore the lands, interact with mobs and the environment... always look out for clues to unlock §lnew entries.§r");
        add("guide.basic.path_items", "Every path has a set of specific items that will help one's §lmagical growth§r: §oShards, Staves, and Armor§r");
        add("guide.basic.shards", "§lShards§r are special catalyst items that can be found underground, dropped by certain mobs, or earned after completing specific tasks.");
        add("guide.basic.armor", "§lArmor§r, better known as §oEnchanted regalia§r, have the power to buff stats from path-specific spells.");
        add("guide.basic.staves", "§lStaffs§r allows its user to better control the flow of magic, bestowing a special buff to spells of the corresponding path.");
        add("guide.basic.spells", "Spells");
        add("guide.basic.spell_tomes", "To learn a spell, you must first obtain its §lSpell Tome.§r Spell Tomes cannot be found in dungeons or as common mob loot, but are instead acquired through certain §ltasks§r corresponding to its path.");
        add("guide.basic.spell_mastery", "All spells are locked under a Mastery Level. §oPath Mastery Level§r is increased by §llevelling up spells§r, which can be done through essentially spell casting.");
        add("guide.basic.choice_spells", "As spells level up, they can be upgraded to become even stronger and more unique to your playstyle. Certain upgrades may changes how spells work entirely...");
        add("guide.basic.skills", "Skills");
        add("guide.basic.skills1", "Skills are upgrades §ounique§r to each spell that adds additional functionality to it. All spells have a total of 10 §lskill upgrades.§r");
        add("guide.basic.skills2", "Skills are unlocked via Skill Points, which are earned every time you level up a spell. Spells can level up to a §omax level of 5,§r meaning only 5 of the 10 upgrades can be unlocked.");
        add("guide.basic.skills3", "There are 3 special types of skills: §oModifier§r, §oConditional§r, and §oChoice§r skills.");
        add("guide.basic.modifier_skills", "▪ §lModifier§r skills give §opermanent buffs§r to certain spell stats, such as duration, potency, or mana cost.");
        add("guide.basic.conditional_skills", "▪ §lConditional§r skills require §ospecific conditions§r to be met in order to use them.");
        add("guide.basic.choice_skills", "▪ §lChoice skills§r change how a §ospell functions§r, giving the option to swap between different implementations of the same spell.");
    }

    protected void ruinContents() {
        add("guide.ruin.contents.description", "Ruin & Sub-Paths");

        add("guide.ruin.cover_page", "This book shall document my discoveries throughout my adventures into the arcane, bending elements to my will to cause destruction upon my enemies by harnessing the powers of ruin.");
        add("guide.ruin.quote", "§l§o\"Peace is a lie. There is only energy.\"§r");
        add("guide.ruin.subpaths", "Sub-Paths");
        add("guide.ruin.description1", "The destructive Path of Ruin, channelling the forces that hold the world together and twisting them to tear the world apart.");
        add("guide.ruin.description2", "To use this path to its fullest potentials, you have to channel your mana into pure §lelemental energy. §r Ripping through anyone who stands your way or doubts your strength. Disregarding whatever damage you may do to your surroundings.");
        add("guide.ruin.subpaths1", "Ruin manipulates the power holding the world together, composed by many forces and not just one.");

        add("guide.ruin.subpaths2", "Several primordial elements but only three of them has been documented until now: §lFire§r, §lFrost§r and §lShock§r. They seem to have a different impact on both the environment and the manifestation of magic. Mastering one Sub-Path could exponentially enhance my control over one of these forces.");
        add("guide.ruin.subpaths_cnt", "Sub-Paths Cont.");
        add("guide.ruin.fire", "§4§lFire§r\nThe first element I have ever explored. It appears to be based on §4high damage and destructive output§r of the three, being able to set targets aflame.");
        add("guide.ruin.frost", "§3§lFrost§r\nLike the other side of a coin, Frost is the opposite of Fire. It seems to §3impair§r one's ability to §3perform actions§r massively, slowing those affected by it.");
        add("guide.ruin.shock", "§5§lShock§r\nSurely the one possessing the most chaotic and rapid nature, chaining lightning and creating storms at will. During my research, I've gathered information about its power to §5disrupt spell§r §5casting abilities§r §rof entities.");

        add("guide.ruin.build_up", "Elemental Overload");
        add("guide.ruin.effects", "Elemental Effects");
        add("guide.ruin.build_up1", "Through my discoveries I've found that a single body can't take too much of a single element. When a entity is unable to absorb more elemental energy, their body seems to react differently depending on the element. More experiments are needed in order to understand why this happens.");
        add("guide.ruin.fire_status", "§4§lFire§r\nEnergy explodes out from the entity, dealing §4massive damage§r and setting on fire the area around it.");
        add("guide.ruin.frost_status", "§3§lFrost§r\nFreezes foes solid, §3stopping§r them from performing any §3actions§r for a period of time.");
        add("guide.ruin.shock_status", "§5§lShock§r\nTargets access to the arcane is disrupted, temporarily §5silencing§r them and draining their mana.");

        add("guide.ruin.portals", "Ruin Portals");
        add("guide.ruin.keystones", "Keystones");
        add("guide.ruin.portals1", "When I draw from this source of magic, I can feel others tug back at it. I believe there are §lancient beings§r residing in their own §lrealms§r that have learned to bend these elements to their will.");
        add("guide.ruin.portals2", "By finding the gateways to these ancient beings' realms one can find how these beasts are twisting their elements. By observing these creatures I could learn new ways for magic expression.");
        add("guide.ruin.portals3", "While exploring I have found a few gateways, but they seem to all be locked. Unfortunately, the way to make keystones has been long forgotten. I'l have to §lbuy§r my ruin spells §lfrom Spell Brokers for now.§r"+"\n\nIf you couldn't tell, this feature is \n§lWORK IN PROGRESS§r.");

        add("guide.ruin.path_items", "Throughout my journey I have found attuned items all around the world. §lStaves§r act apparently as a catalyst for their respective element, causing targets to reach §oElemental Overload faster§r. §lRobes§r §ron the other hand, increase the §opotency of spells§r with full set.");
        add("guide.ruin.stormweaver_robes", "Within a trial chamber, I have found these robes belonging to a long forgotten Stormweaver. These robes resist Shock damage to a degree.");
        add("guide.ruin.pyromancer_robes", "Exploring the nether, I spotted these robes hot to the touch. With this kind of heat, I imagine Fire spells won't get through very well.");
        add("guide.ruin.cryomancer_robes", "Frost robes were spread between igloos and abandoned shipwrecks. Finally, some clothes to protect me from the cold!");

        //LORE ENTRY
        addSpellContents(SpellPath.RUIN, SBSpells.FIREBALL.get(),
                "Every Magi should have this classic spell in their arsenal. But to truly unlock its potential, I need to understand how to control the flow of energy.",
                "This is outstanding! I can now focus my energy to create a ball of fire that will burn through anything in its path and then some.");

        addSpellContents(SpellPath.RUIN, SBSpells.ICE_SKATE.get(),
                "As much as travelling can be delightful, my difficulty about crossing rivers shall still be expresses. By researching into ice magic maybe I can find an answer",
                "With the right mix of focus and frost, the water beneath our feet becomes stable enough to let me pass on. This is what I call element manipulation.");

        addSpellContents(SpellPath.RUIN, SBSpells.ICE_BOLT.get(),
                "Despite all the possible forms that elemental energy could take, I've observed that a quick and fast shot can always become handy in certain situations .",
                "In ice and through the freezing cold of the mountains, a small but sharp icicle was carved. The one who later became the perfect test subject for my experiments ");

        addSpellContents(SpellPath.RUIN, SBSpells.FLAME_JET.get(),
                "As a magic user, I'm pretty vulnerable at close range. I need a better way to handle enemies that get too close, that way I can protect myself on all fronts.",
                "If I concentrate all of my energy to a point in front of me, I can release it as a burst of flame. I just know there are plenty of applications for this!");

        addSpellContents(SpellPath.RUIN, SBSpells.SOLAR_RAY.get(),
                "I have purchased this spell tome from a Spell Broker as I have been unable to decipher its origin but I believe its siphoning energy from the sun.",
                "I was mistaken... This spell isn't channelling energy from the sun, but a Sun God! That's definitely a being I never want to run into again.");

        addSpellContents(SpellPath.RUIN, SBSpells.SHATTERING_CRYSTAL.get(),
                "My attacks are becoming too predictable. I wonder if I can make a spell with a delayed attack. No one will see it coming!",
                "All it came down to was the right element. Using the Frost's innate power to slow things down, I can delay the burst for as long as I want");

        addSpellContents(SpellPath.RUIN, SBSpells.STORMSTRIKE.get(),
                "The magic flowing inside me is fast, almost like an electric current in my veins. I think I have an idea for a new attack.",
                "AHAHAHA I DID IT! By focusing my energy in front of me, I can release the current inside to fire out a lightning bolt");

        addSpellContents(SpellPath.RUIN, SBSpells.ELECTRIC_CHARGE.get(),
                "I don't think I'm powerful enough to take people head on right now. I need to give my self an advantage before the fight starts.",
                "I'm certain this will work... This spell should be able to start building up shock charge on my entity before they knew what hit them.");

        addSpellContents(SpellPath.RUIN, SBSpells.STORM_RIFT.get(),
                "I started experimenting with Shock spells by forming small storms in front of me. With all my new found knowledge, how powerful can I make that?",
                "I think I went a little overboard... The strength of the storm vortex was so strong, it ripped through space!");

    }

    protected void transfigContents() {
        add("guide.transfig.spell_list", "Transfiguration Spells");
        add("guide.transfiguration.description", "Transfiguration & Rituals");
        add("guide.transfiguration.blocks", "Ritual Blocks");
        add("guide.transfiguration.items", "Ritual Items");
        add("guide.transfiguration.general_rituals", "General Rituals");
//        add("guide.transfiguration.armor_recipe", "Apparel Ritual");
//        add("guide.transfiguration.staff_recipe", "Staff Ritual");
//        add("guide.transfigurations.mana_tear", "Mana Tear Ritual");

        add("spellbound.ritual.tier_one", "Tier: 1");
        add("spellbound.ritual.tier_two", "Tier: 2");
        add("spellbound.ritual.tier_three", "Tier: 3");
        add("spellbound.ritual.activation_time", "Activation Time: %s seconds");
        add("spellbound.ritual.duration", "Duration: %s seconds");
        add("spellbound.ritual.duration_not_applicable", "Duration: N/A");

        add("guide.transfiguration.cover_page", "This book shall document my discoveries throughout my adventures into the arcane and how I can manipulate the world around me through the study of transfiguration.");
        add("guide.transfiguration.quote", "Reality is not a rule. It is a suggestion");
        add("guide.transfiguration.description1", "Matter, equivalent exchange, logic—the Transfiguration Path requires great understanding of these concepts. It's more than magic, it's a science.");
        add("guide.transfiguration.description2", "To master this path is to reject the world as it appears. Iron into water, stone into gold, and a formidable enemy can become a harmless sheep. But to rewrite the laws of this world, you must understand them first.");
        add("guide.transfiguration.rituals", "Alchemy Rituals");
        add("guide.transfiguration.rituals1", "Alchemy, the foundation of everything. Whether I am extracting a new formula or manipulating my surroundings, the process is the same: arrange the geometry, balance the components, and let the transmutation flow.");
        add("guide.transfiguration.rituals2", "The apparatus appears to consists of a central pedestal surrounded by display stands, with each tier increasing the displays and height needed.");
        add("guide.transfiguration.rituals_cont", "Alchemy Rituals Cont.");
        add("guide.transfiguration.pedestal_legend", "- Pedestal");
        add("guide.transfiguration.display_legend", "- Display");
        add("guide.transfiguration.rune_circuit", "If I connect the displays in a ring with these runic symbols I found, the structure acts as a circuit; the items on displays defining the properties of the ritual.");
        add("guide.transfiguration.rune_extended", "With my first iteration I already made some useful items but increasing the size of my ritual area has allowed me to create artifacts with more power.");
        add("guide.transfiguration.pedestal", "By infusing a little bit of magic into an rickety table I had lying around, now I finally have it—the heart of the altar... where the magic happens.");
        add("guide.transfiguration.display", "I've been chiseling away at these old stones sites for hours. My body aches, but at least I have a way to store my collection of materials");
        add("guide.transfiguration.chalk", "I discovered some runic marking on the walls in the caves. Their meaning is unknown to me, but it's almost as if I felt magic flowing through the text.");
        add("guide.transfiguration.ritual_talisman", "I have everything in place to begin my experiment, but nothing is happening. Maybe I need a catalyst? I should be wary—if it isn't strong enough, it could be a waste.");
        add("spellbound.ritual.materials", "Ritual Materials");

        add("guide.transfiguration.stave", "In my studies, I've theorized a specialized catalyst that can be tuned to my Transfiguration spells. One that acts as a lens, extending the reach of my magic. To forge this, I must devise a new ritual. If my theories are correct, I'll document the results here.");
        add("guide.transfiguration.robes", "Continuing on with my experimentation, I have succeeded in designing a set of robes. The fabric traps some of the residual magical energy lost from casting, increasing the duration of my Transfiguration spells while wearing them.");

        addTransfigSpellContents(SBSpells.STRIDE.get(),
                "I have been trying to gather ingredients for all of my alchemy rituals, but it's taking me too long to find everything. I need a faster way...",
                "Well, I solved my problem with Transfiguration. You won't believe it, but by mixing the right ingredients, I can supercharge my body. Allowing my legs to work even faster!");
        addTransfigSpellContents(SBSpells.DOLPHINS_FIN.get(),
                "While I have plenty of means for land travel, I'm still lacking a way to quickly travel bodies of water without the aid of Dolphins...wait a second...",
                "The solution was staring me right in the face. Instead of utilizing Dolphin's, I can become the Dolphin myself! The vast oceans are now mine to explore!");
        addTransfigSpellContents(SBSpells.COBBLED_HIDE.get(),
                "Wearing a bunch of armor slows me down and it seems to also have a negative impact on my spell casting. Maybe I can manipulate my body to be more efficient.",
                "The things you can do with alchemy are out of this world! I learned to harden my own skin with magic, offering me the protection of armor without the drawbacks.");
        addTransfigSpellContents(SBSpells.SHADOW_GATE.get(),
                "As my studies have advanced, I am finding myself needing to explore more biomes. I've found that teleportation could be quite useful.",
                "I think I got it! After experimenting with ender pearls, I found I can use them to rip open gateways temporarily. I have created a spell to keep these open for longer.");
        addTransfigSpellContents(SBSpells.MYSTIC_ARMOR.get(),
                "Uh oh, seems like I have angered a few too many Magi. I'm trying to throw together whatever I can, hoping I can protect my self a little more consistently.",
                "Well, I was trying to make myself absorb their mana. While that didn't completely work, I have managed to reduce the impact of their spells.");
        addTransfigSpellContents(SBSpells.CREATE_OBJECT.get(),
                "Carrying separate tools for every task defies efficiency. The principles of equivalent exchange taught me to temporarily reconfigure matter into a more cohesive and functional form.",
                "\nAt the end, magic is but science without a proper explanation...");




        add("ritual.spellbound.create_transfig_helmet", "Create Item:\nCreationist Helmet");
        add("ritual.spellbound.create_transfig_chestplate", "Create Item:\nCreationist Chestplate");
        add("ritual.spellbound.create_transfig_leggings", "Create Item:\nCreationist Leggings");
        add("ritual.spellbound.create_transfig_boots", "Create Item:\nCreationist Boots");
        add("ritual.spellbound.create_transfig_stave", "Create Item:\nCreationist Staff");
        add("ritual.spellbound.create_tier_two_talisman", "Create Item:\nTier Two Talisman");
        add("ritual.spellbound.create_tier_three_talisman", "Create Item:\nTier Three Talisman");

        add("ritual.spellbound.create_transfig_helmet.description", "Creates a Creationist Helmet");
        add("ritual.spellbound.create_transfig_chestplate.description", "Creates a Creationist Chestplate");
        add("ritual.spellbound.create_transfig_leggings.description", "Creates Creationist Leggings");
        add("ritual.spellbound.create_transfig_boots.description", "Creates Creationist Boots");
        add("ritual.spellbound.create_transfig_stave.description", "Creates a Creationist Staff");
        add("ritual.spellbound.create_tier_two_talisman.description", "Creates a Tier 2 Ritual Talisman");
        add("ritual.spellbound.create_tier_three_talisman.description", "Creates a Tier 3 Ritual Talisman");

        add("ritual.spellbound.create_mana_tear", "Create Item:\nMana Tear");
        add("ritual.spellbound.create_mana_tear.description", "Creates a Mana Tear");
    }

    protected void addTransfigSpellContents(SpellType<?> spellType, String lore, String bossLore) {
        addSpellContents(SpellPath.TRANSFIGURATION, spellType, lore, bossLore);
        add("ritual.spellbound.create_" + spellType.location().getPath() + ".description", "Creates a " + checkReplace(spellType) + " spell tome");
        add("ritual.spellbound.create_" + spellType.location().getPath(), "Create Spell Tome:\n" + checkReplace(spellType));
    }

    private String checkReplace(SpellType<?> spellType) {
        return Arrays.stream(spellType.location().getPath().split("_"))
                .map(this::checkReplace)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" "))
                .trim();
    }

    protected void summonContents() {
        add("guide.summon.description", "Hidden Dimensions");

        add("guide.summons.cover_page", "This book shall document my discoveries throughout my adventures into the arcane and how I can increase my strength through numbers with the rites of summoning.");
        add("guide.summons.quote", "Death is not the end. It's the beginning of recruitment.");
        add("guide.summon.dimensions", "Dimensions");
        add("guide.summon.description1", "Summoning magic... dragging creatures from the darkest of realms and forcing them to fight on your behalf. Only the strong willed can use this power.");
        add("guide.summon.description2", "To harness this source of magic, a creature must first be defeated to understand its power. But that first requires reaching into these twisted realms where they reside, and hunting these powerful entities.");
        add("guide.summon.dimensions1", "The most powerful creatures to exist lord over their own realms. If I am able to find a way to access these dimensions, then I can learn how to control these beasts and use their powers for myself.");
        add("guide.summon.dimensions2", "I know I can't be the first one to try this I plan to search for any potential portals left by others.");

        add("guide.summon.summoning_stone", "Summoning Stones");
        add("guide.summon.summoning_portal", "Portal Construction");
        add("guide.summon.summoning_stone1", "Within the nether I have found some abandoned forges. Within the rubble was this recipe for a summoning stone.");
        add("guide.summon.summoning_portal1", "I have come across a crumbling structure with these summoning stones arranged like an End portal. They seem to be activated with Magic Essence.");

        add("guide.summon.portal_activation", "Portal Activation");
        add("guide.summon.portal_activation1", "After focusing more of my studies on End portals, I have realised that I need something else. Maybe I can use a block to focus on to locate their destination.");
        add("guide.summon.portal_activation2", "I believe that if I can create just a single summoning stone adjusted to a specific dimension, I could open a gateway by placing it in the middle of my portal and activating it.");
        add("guide.summon.valid_portals", "Well, after a series of trial and error, I have found that these focused summoning stones must be very specific.");
        add("guide.summon.valid_portals1", "When I am able to find a way to create a new focused stone I will be sure to note it down in this book, along with any information regarding the spells I can draw out from the dimension.");

        add("guide.summon.familiars", "Familiars");
        add("guide.summon.familiars1", "While travelling through the different dimensions I have been hearing voices, whispers even. It's almost as if the magic is attempting to communicate with me directly.");
        add("guide.summon.familiars2", "I think these sounds are coming from pure arcane energy that I have imbued with life force through my summoning.");
        add("guide.summon.resonance", "I have created a Resonance Stone that has enabled me to make contact with these creatures that have been calling out.");

        add("guide.summon.whistle", "After communing with the creatures I have fabricated a whistle allowing me to summon one of the beings as a familiar to fight by my side.");
        add("guide.summon.familiar_types", "Familiar Types");
        add("guide.summon.types", "In my studies I have found each familiar seems to be very good when applied in the correct situations.\n\nFrom here on, I shall refer to these familiars as being based on §lCombat§r, §lUtility§r or a §lHybrid§r, depending on where their strengths lie.");

        add("guide.summon.bond", "Bond");
        add("guide.summon.bond1", "These familiars aren't just brainless drones like my other summons, they are conscious with thoughts.");
        add("guide.summon.bond2", "After exploring more with my familiars, there has been a bond developed between us and as this has grown we have both grown in strength.");
        add("guide.summon.affinities", "Affinities");
        add("guide.summon.affinities1", "As my familiar has reached milestones in its bond with me its began displaying abilities, even sharing those abilities with me at times.");
        add("guide.summon.affinities2", "Upon them reaching their maximum strength I have even figured out a way to trigger a rebirth with the resonance stone, resetting them to how they were when I found them, but stronger.");

        add("summon.acquisition.description", "Use the keystone below to access the boss's dimension.");
        add("summon.acquisition.boss_rewards", "Boss Rewards");
        add("summon.acquisition.summon_undead.lore", "One zombie may be weak, but a horde of them can surely be devastating.");
        addSpellContents(SpellPath.SUMMONS, SBSpells.SUMMON_UNDEAD.get(),
                "I can't begin to imagine the amount of souls that are just lying around, waiting for their power to be harnessed.",
                "I took to a dimension scattered with graves and was immediately swarmed by hordes of undead monsters. I've never been more terrified in my life."
        );
        add("summon.acquisition.summon_villager.lore", "If I can't find the village, I'll just have to bring the village to me.");
        addSpellContents(SpellPath.SUMMONS, SBSpells.SUMMON_VILLAGER.get(),
                "I'm not alone in this world. I've come across villages in my travels, but they are too far and wide to guarantee I can find them.",
                "I've seen few Iron Golems in my day, but what on Earth did I just witness? I barely got out of there, but the knowledge I gained will be invaluable."
        );
        add("summon.acquisition.wild_mushroom.lore", "Come to think of it, it's rare to see a single mushroom on its own...");
        addSpellContents(SpellPath.SUMMONS, SBSpells.WILD_MUSHROOM.get(),
                "Fungi are some of the most resilient living organisms. If I can find a mushroom infested realm, just think of the power it could be hiding.",
                "Why did I think going to the home of a notably durable fungi would be a good idea. It always knows where I am... Must be these damn spores."
        );
        add("summon.acquisition.summon_wolf_pack.lore", "After all,  we all share the same blood under the moon's gaze.");
        addSpellContents(SpellPath.SUMMONS, SBSpells.SUMMON_WOLF_PACK.get(),
                "Wolf's fame has always been... concerning. From a widely spread predator, it was purely reduced to a miserable myth.",
                "This place has long forgotten the fear they felt for them, they say that somewhere in those realms there it was brought back to its ancient form..."
        );
        add("summon.acquisition.bound_bow.lore", "The eyesight of an archer is sharp enough to even pierce through the unseen.");
        addSpellContents(SpellPath.SUMMONS, SBSpells.BOUND_BOW.get(),
                "Based on techniques that has been left behind by the progressing world. Nevertheless, the way of the arrow is not just one to take.",
                "Once there were many of them, now there are few. But those who survived won't fall easily..."
        );

    }

    protected void divineGuideContents() {
        add("guide.divine.divine_judgement", "Divine Judgement");

        add("divine.judgement", "Judgement: ");
        add("divine_action.judgement_required", "Judgement Required: ");
        add("divine_action.cooldown", "Cooldown: %s ticks");

        add("guide.divine.cover_page", "This book shall document my discoveries throughout my adventures into the arcane and how I can call upon divine forces to aid myself and allies and harm foes.");
        add("guide.divine.quote", "Faith is not spoken. It is proven.");
        add("guide.divine.description1", "The Divine Path is the discipline of miracles, drawing power from the absolute forces of not only Light, but Darkness. This magic is not learned—it is bestowed.");
        add("guide.divine.description2", "To walk this path is to become a conduit for higher powers. Whether you seek to be a Saint of Mercy who shields the weak, or a Paladin of Darkness who has fallen to the forces of evil, this path demands action.");
        add("guide.divine.judgement", "Judgement");
        add("guide.divine.judgement_cont", "Judgement Cont.");
        add("guide.divine.judgement1", "I used to think this magic was merely a tool, indifferent to the hand that wielded it. I was wrong. It is watching me.");
        add("guide.divine.judgement2", "I noticed the shift recently. After spending days protecting the weak, my benevolent magic surged, becoming far more potent than before. Yet, out of curiosity, when I turned to cruelty, that warmth withered. In its place, my darker arts flared with a terrifying, violent heat.");
        add("guide.divine.judgement3", "There is a hidden balance at play—a §lJudgement.");
        add("guide.divine.judgement4", "It seems my soul is constantly being weighed. Acts of light tip the scales, amplifying my ability to preserve life but suffocating my ability to take it. Acts of darkness tip them back, fueling my darker arts while severing my connection to the light.");
        add("guide.divine.judgement5", "This invisible score dictates everything. Forbidden knowledge remains locked to me until my nature aligns with its intent, and even the world itself seems to react to my standing. I must choose my path carefully. I cannot be both a Saint and a Monster. The Scales will not allow it.");
        add("guide.divine.divine_temple", "Divine Temples");
        add("guide.divine.divine_temple1", "I have discovered these mysterious, looming structures along my travels. Scattered across the lands are Divine Temples, ancient structures built to worship the Divine.");
        add("guide.divine.valkyr1", "They are not abandoned. Each is protected by a Valkyr, a sentinel of steel and light.");
        add("guide.divine.valkyr2", "I realized my safety hung by a thread. These guardians serve the balance of Judgement. To the righteous, they are silent watchers. But had I approached with a heart stained by cruelty, I have no doubt the Valkyr would have cut me down the moment I crossed the threshold.");
        add("guide.divine.divine_shrine", "The Divine Shrine");
        add("guide.divine.divine_shrine1", "The Divine Shrine is the heart of this magic, yet it functions unlike any other altar I have encountered. It does not desire materials; it desires proof.");
        add("guide.divine.divine_shrine2", "I have learned that spells are not made, but granted. To acquire them, I must perform specific Divine Actions within the Shrine's presence.");
        add("guide.divine.divine_action1", "Guarded by the Valkyr, the Shrine is bound to the temple. Should I attempt to mine or displace the altar, the Valkyr’s wrath will be immediate. I may use the Shrine where it stands, but I am forbidden from taking it.");
        add("guide.divine.divine_action2", "Like the Valkyr, the shrine too seems to measure my Judgement. If my Judgement does not meet the specific requirement for a spell, the altar remains dormant—\ndenying me the power until my nature aligns with its intent.");
        add("guide.divine.divine_shrine_cont", "Divine Shrine Cont.");
        add("guide.divine.activate_shrine1", "Like most things in this realm, the shrine reacts to Magic Essence. Spells cannot be granted nor will the world around me change unless I provide the proper offering.");
        add("guide.divine.activate_shrine2", "The shimmering light tells me that this is working. I'll need a steady supply of Arcanthus to ensure my labor is rewarded.");
        add("guide.divine.cursed_shrine", "The Cursed Shrine");
        add("guide.divine.cursed_shrine1", "No matter how hard I try, the Divine Shrine won't grant me the powers I seek. It will only aid those who follow the path of light. To become stronger along the path of darkness, I'll need to find a way to curse the shrine. But how?");
        add("guide.divine.holy_water", "Holy Water");
        add("guide.divine.holy_water1", "While it may remain in my possession, the Shrine reacts to more than just me. The whole world around me can sense the Shrine's blessing. In fact, some blessed water may come in handy on the road ahead.");
        add("guide.divine.holy_water2", "If I wait just long enough, I know I'll be able to get this to work.");
        add("guide.divine.holy_water3", "I can sense a dark energy emanating out of this bottle I picked up from a Pillager.");
        add("guide.divine.holy_water4", "One thing that's for sure is this is completely rejected by the Divine. I had better keep it far away from my cauldron of blessed water, lest it corrupt the entire basin.");
        add("guide.divine.divine_phial", "Divine Phial");
        add("guide.divine.divine_phial1", "I collected some of the Holy Water I made in a bottle. I discovered that when coated in this liquid, my Divine spells grow a bit stronger.");
        add("guide.divine.divine_phial2", "With this portable phial of Holy Water, I'm sure I can find many other uses on my journey.");
        add("guide.divine.blessed_bandages", "Blessed Bandages");
        add("guide.divine.blessed_bandages1", "By coating a piece of leather in Holy Water, it becomes a simple but effective first aid. Now I can mend wounds on the move regardless of my mana capacity.");
        add("guide.divine.blessed_bandages2", "I believe there are more uses for these bandages. I'll have to do more research before I can determine what those are.");

        add("guide.divine.divine_actions", "Divine Actions:\n");
        add("healing_touch.heal_mob_to_full.name", "Shepherd");
        add("healing_touch.use_divine_phial.name", "Blessed");
        add("healing_touch.use_blessed_bandages.name", "Field Medic");
        add("divine_action.healing_touch.heal_mob_to_full", "Heal any non-hostile mob to full");
        add("divine_action.healing_touch.use_divine_phial", "Bless yourself with a Divine Phial");
        add("divine_action.healing_touch.use_blessed_bandages", "Heal your wounds with Blessed Bandages.");
        add("healing_touch.heal_mob_to_full.lore", "I'm still rather new to this whole healing magic thing, it might be best to start off small. I wonder if I can catch any animals to practice on?");
        add("healing_touch.use_blessed_bandages.lore", "This world is harsh... ferocious wildlife and undead monsters are running rampant. It will be a serious problem without a way to heal my wounds in a pinch");
        add("healing_touch.use_divine_phial.lore", "The effects of holy water still need to be tested, but I think it is still worth collecting. Who knows what kind of benefits it could provide?");
        add("blessing.bless_shrine.name", "Caretaker");
        add("blessing.cure_zombie_villager.name", "Plague Doctor");
        add("blessing.bestow_charm.name", "Loyal Companion");
        add("divine_action.blessing.bless_shrine", "Bless a Shrine with a Divine Phial");
        add("divine_action.blessing.cure_zombie_villager", "Cure a Zombie Villager");
        add("divine_action.blessing.bestow_charm", "Give a Companion a Divine Charm");
        add("blessing.bless_shrine.lore", "This shrine I found in the temple seems to resonate with my every action—good or bad. I think as long as I take good care of it, I can become even stronger!");
        add("blessing.cure_zombie_villager.lore", "I was heartbroken when I saw a Villager succumb to the infection. I'll do my best to find a way to cure them.");
        add("blessing.bestow_charm.lore", "Having a pet with me on my journeys is a blessing in itself. I'll be sure to use this blessing to my advantage with some Divine guidance.");
        add("smite.anoint_weapon.name", "Baptize");
        add("smite.deflect_undead_arrow.name", "Paladin");
        add("smite.curse_weapon.name", "Cursed");
        add("divine_action.smite.anoint_weapon", "Imbue a weapon with Holy Water");
        add("divine_action.smite.deflect_undead_arrow", "Deflect an Arrow back at a Skeleton");
        add("divine_action.smite.curse_weapon", "Imbue a weapon with Cursed Water");
        add("smite.anoint_weapon.lore", "Holy Water is such a wonderful tool against the undead. It would be pretty useful to coat my weapons with this stuff.");
        add("smite.deflect_undead_arrow.lore", "If I time my block just right, I can send projectiles flying back to their shooter. Time to give these Skeletons a taste of their own medicine!");
        add("smite.curse_weapon.lore", "Holy Water might only harm the undead, but Cursed Water seems to effect all living beings. With this, no one is safe before me.");
        add("siphon.curse_enemy_with_phial.name", "Disgraced");
        add("siphon.use_half_filled_siphon.name", "Mana Thief");
        add("siphon.curse_shrine.name", "Desecrator");
        add("divine_action.siphon.curse_enemy_with_phial", "Curse an Enemy with a Cursed Phial");
        add("divine_action.siphon.curse_shrine", "Curse a Divine Shrine with a Cursed Phial");
        add("divine_action.siphon.use_half_filled_siphon", "Collect Mana from a Mana Siphon with at least half capacity");
        add("siphon.curse_enemy_with_phial.lore", "This water looks...weird. It's definitely cursed to some degree. I should test its effects on the next person who gets in my way.");
        add("siphon.use_half_filled_siphon.lore", "If mana is energy, there must be a way to collect and distribute it. If I collect enough, I might be able to study it further.");
        add("siphon.curse_shrine.lore", "This shrine of light doesn't suit me and my cursed deeds. If I can reconfigure it, my connection with the darkness will be better than ever!");
        add("healing_blossom.decorate_shrine.name", "Gardener");
        add("healing_blossom.purify_wither_rose.name", "Life From Death");
        add("healing_blossom.grow_ambrosia_bush.name", "Living Pollen");
        add("divine_action.healing_blossom.decorate_shrine", "Decorate a shrine with 18 unique flowers");
        add("divine_action.healing_blossom.grow_ambrosia_bush", "Convert a Berry Bush into an Ambrosia Bush");
        add("divine_action.healing_blossom.purify_wither_rose", "Purify a Wither Rose");
        add("healing_blossom.decorate_shrine.lore", "As I grow in tune with the divine, I can feel a strong presence of magic emanating from Overworld flora. I should collect as much as I can to study.");
        add("healing_blossom.grow_ambrosia_bush.lore", "It seems bees fail to see me as an enemy after I've eaten this Ambrosia dish. While helpful, it's not really my taste. I'll just give some to the bees since they seem to like it.");
        add("healing_blossom.purify_wither_rose.lore", "I can sense a sinister aura coming from this black flower. As a servant of the Divine, it is my duty to cleanse it!");

        addSpellContents(SpellPath.DIVINE, SBSpells.HEALING_TOUCH.get(),
                "The power of the Divines is one in which harm to living creatures is seen as a sin. Does that mean I can use this power for the opposite?",
                "It works perfectly. After sustaining an attack, self inflicted or otherwise, I can channel the Divine energy to heal myself.");

        addSpellContents(SpellPath.DIVINE, SBSpells.BLESSING.get(),
                "When travelling with a group or companion, there's been too many times I've been unable to tend their wounds. I must remedy this immediately.",
                "I think I covered all my bases. From now painful injuries, starvation, disease, and more, I'll be able to help anyone in need.");

        addSpellContents(SpellPath.DIVINE, SBSpells.SIPHON.get(),
                "Sin is just another tool used by the Divines. That must mean that too is a power that I can harness myself.",
                "Not only was I right, but this dark power has proven to be quite useful. I can use it to drain the life force of my enemies.");

        addSpellContents(SpellPath.DIVINE, SBSpells.HEALING_BLOSSOM.get(),
                "The Divines didn't just make sentient creatures, but also plants. I wonder if my borrowed power can be used for flora.",
                "I managed to grow a new kind of flower by imbuing one with some of my Divine energy. I can feel it emitting a healing aura when I'm around.");

        addSpellContents(SpellPath.DIVINE, SBSpells.SMITE.get(),
                "As my Nonna said, day of Judgement is always imminent so we'd better considerate our actions. Else we could end up being §osmited § by the consequences they bring.",
                "Although this power is behind my comprehension, it is far for my own amusement. May the peace be with us.");
    }

    protected void deceptionGuideContents() {
        add("guide.deception.quote", "Honor is a shackle. Break it.");

        add("guide.deception.broker_riddles", "Broker Riddles");
        add("guide.deception.description1", "Deceit, trickery, fraud... All words of power to fool those who would doubt you. Using this path of magic I will twist what people see, manipulating what they understand as truth.");
        add("guide.deception.description2", "This discipline demands a new kind of sight—one that sees through the world's lies to weave falsehoods of my own");
        add("guide.deception.broker_riddles1", "That magic merchant I found in the tower, he's gatekeeping access to all these spells! Luckily enough, he seems reasonable enough to negotiate with.");
        add("guide.deception.broker_riddles2", "This will be tricky... He's told me the spells are locked in alternate dimensions. If I had the keys, I could access them.");
        add("guide.deception.puzzle_dungeons", "Puzzle Dungeons");
        add("guide.deception.arcane_eyes", "To see what's hidden and access the inaccessible, I need a new set of eyes. Not only is this a necessary step to acquire new spells, but can be useful in locating hidden magic.");
        add("guide.deception.dungeon_door", "The Broker told me I can use the keys he gave me on this door to access new spells. Unfortunately, he also warned these dungeons house unique puzzles that must be solved before the spells are granted.");
        add("guide.deception.dark_altar", "Dark Altar");
        add("guide.deception.dark_altar_decsription", "I keep finding these strange altars in the dungeons. I couldn't take them with me, so I decided to make one myself. I wonder what this thing is used for.");
        add("guide.deception.runic_chalk1", "It would seem that besides providing spells, the altar can be used to imbue power into chalk? With the right configuration of items, I can turn my words into runes of power.");
        add("guide.deception.runic_chalk2", "After various trials and experiments, I've determined the words of power can be transferred from one piece of chalk to the next. At max, a piece of chalk can hold 5 words of varying effects. This needs to be studied further.");
        add("guide.deception.rune_recipes", "Dark Altar Recipes");

        addSpellContents(SpellPath.DECEPTION, SBSpells.FLICKER.get(),
                "I don't always have a means to attack or defend myself. Sometimes I just need a way to dodge and get out of the way!",
                "This short range teleport spell is a bit tricky to get the hang of, especially when going backwards, but it's a good start. ");
        addSpellContents(SpellPath.DECEPTION, SBSpells.CURSED_RUNE.get(),
                "If words are power, that must mean I can use that power to my advantage. I'll write down some notes to see which words have the most impact.",
                "I didn't realize just how many words of power there are. I jotted down a few keywords to try out, but there's got to be a litany of others out there.");
        addSpellContents(SpellPath.DECEPTION, SBSpells.SHADOWBOND.get(),
                "Someone has requested my help turning them invisible so they can sneak into a jungle temple's vault. If only I could reverse our roles...",
                "Well that has done the trick! As soon as they passed the traps, I swapped places with them. Let's just hope they don't track me down.");
        addSpellContents(SpellPath.DECEPTION, SBSpells.PURGE_MAGIC.get(),
                "I've learned to excel in sneaking, but when I'm caught, I'm finding my self too vulnerable. I need to find a way to turn the tides, and quick.",
                "This is good progress. This won't hurt anyone, but this should be a super effective a way to dispel my enemies spells in a pinch.");
        addSpellContents(SpellPath.DECEPTION, SBSpells.NIGHTBLADE.get(),
                "I've heard that our own body is a weak spot, so one must only understand how to strike it right. What this concept is applied to incantations?",
                "Playing with nature's mischief will always be my favourite part, channeling my direst cruelties onto a simple virgin blade...");
        addSpellContents(SpellPath.DECEPTION, SBSpells.SHADOW_VEIL.get(),
                "Let the deceptions of the mind shake my purposes in all of their forms. Croaking the fatal entrance of my intentions.",
                "Peace is not the purest form, but a mere incubator for chaos to awaken. So let's cover it gently with the darkest smoke of hell.");
    }

    protected void skillDescriptions() {
        add("spellbound.skill_tooltip.more_details", "Press §fShift§r for Details");
        add("spellbound.skill_tooltip.details", "When Unlocked:");
        add("spellbound.skill_tooltip.damage", "%s %s");
        add("spellbound.skill_tooltip.duration", "%s Duration");
        add("spellbound.skill_tooltip.radius", "%s Block Radius");
        add("spellbound.skill_tooltip.range", "%s Range");
        add("spellbound.skill_tooltip.mana_cost", "%s Mana Cost");
        add("spellbound.skill_tooltip.mana_tick_cost", "%s Mana/s");
        add("spellbound.skill_tooltip.mana", "%s Mana");
        add("spellbound.skill_tooltip.mana_damage", "%s Mana Damage");
        add("spellbound.skill_tooltip.heal", "%s Health");
        add("spellbound.skill_tooltip.max_health_heal", "Restore %s%% Health");
        add("spellbound.skill_tooltip.heal_from_target", "%s%% Health from Target");
        add("spellbound.skill_tooltip.hunger", "%s Hunger");
        add("spellbound.skill_tooltip.lifesteal", "%s%% Lifesteal");
        add("spellbound.skill_tooltip.manasteal", "%s%% Manasteal");
        add("spellbound.skill_tooltip.mana_absorb", "%s Mana Absorb");
        add("spellbound.skill_tooltip.mana_drain", "%s Mana Drain");
        add("spellbound.skill_tooltip.potency", "%s%% Potency");
        add("spellbound.skill_tooltip.cooldown", "%s Cooldown");
        add("spellbound.skill_tooltip.effect_duration", "%s Effect Duration");
        add("spellbound.skill_tooltip.proc_chance", "%s%% Proc Chance");
        add("spellbound.skill_tooltip.proc_duration", "%s Proc Duration");
        add("spellbound.skill_tooltip.proc_range", "%s Proc Range");
        add("spellbound.skill_tooltip.charge_duration", "%s Charge Duration");
        add("spellbound.skill_tooltip.max_charges", "%s Charges");
        add("spellbound.skill_tooltip.max_stacks", "%s Stacks");
        add("spellbound.skill_tooltip.modify_damage", "%s%% %s");
        add("spellbound.skill_tooltip.modify_overall_damage", "%s%% Damage");
        add("spellbound.skill_tooltip.modify_duration", "%s%% Duration");
        add("spellbound.skill_tooltip.modify_mana_cost", "%s%% Mana Cost");
        add("spellbound.skill_tooltip.modify_radius", "%s%% Radius");
        add("spellbound.skill_tooltip.modify_range", "%s%% Range");
        add("spellbound.skill_tooltip.modify_spell_xp", "%s%% Spell XP");
        add("spellbound.skill_tooltip.health_to_damage", "%s%% Health to Damage");
        add("spellbound.skill_tooltip.mana_to_damage", "%s%% Mana to Damage");
        add("spellbound.skill_tooltip.mana_to_health", "%s%% Mana to Health");
        add("spellbound.skill_tooltip.health_to_mana", "%s%% Health to Mana");
        add("spellbound.skill_tooltip.percent_damage_per_charge", "%s%% %s per Charge");
        add("spellbound.skill_tooltip.flat_damage_per_charge", "%s %s per Charge");
        add("spellbound.skill_tooltip.range_per_charge", "%s%% Range per Charge");
        add("spellbound.skill_tooltip.flat_range_per_charge", "%s Range per Charge");
        add("spellbound.skill_tooltip.radius_per_charge", "%s%% Radius per Charge");
        add("spellbound.skill_tooltip.flat_radius_per_charge", "%s Radius per Charge");
        add("spellbound.skill_tooltip.knockback_per_charge", "%s%% Knockback per Charge");
        add("spellbound.skill_tooltip.health_per_charge", "%s Health per Charge");
        add("spellbound.skill_tooltip.attribute_per_charge", "%s per Charge");
        add("spellbound.skill_tooltip.max_charge_damage", "%s%% %s at Max Charge");
        add("spellbound.skill_tooltip.random_damage", "%s-%s %s");
        add("spellbound.skill_tooltip.random_mana", "%s-%s Mana");
        add("spellbound.skill_tooltip.max_health_damage", "%s%% Max Health Damage");
        add("spellbound.skill_tooltip.damage_reflection", "%s%% Damage Reflection");
        add("spellbound.skill_tooltip.dodge_chance", "%s%% Dodge Chance");
        add("spellbound.skill_tooltip.ally_range", "%s Ally Buff Range");
        add("spellbound.skill_tooltip.fire_build_up", "%s Fire Build Up");
        add("spellbound.skill_tooltip.frost_build_up", "%s Frost Build Up");
        add("spellbound.skill_tooltip.shock_build_up", "%s Shock Build Up");
        add("spellbound.skill_tooltip.bleed_build_up", "%s Bleed Build Up");
        add("spellbound.skill_tooltip.disease_build_up", "%s Disease Build Up");
        add("spellbound.skill_tooltip.fire_build_up_per_charge", "%s Fire Build Up per Charge");
        add("spellbound.skill_tooltip.frost_build_up_per_charge", "%s Frost Build Up per Charge");
        add("spellbound.skill_tooltip.shock_build_up_per_charge", "%s Shock Build Up per Charge");
        add("spellbound.skill_tooltip.damage_to_undead", "%s %s to Undead");
        add("spellbound.skill_tooltip.target_damage", "%s%% Target Damage");
        add("spellbound.skill_tooltip.target_physical_damage", "%s%% Target Physical Damage");
        add("spellbound.skill_tooltip.target_spell_damage", "%s%% Target Spell Damage");
        add("spellbound.skill_tooltip.target_spell_potency", "%s%% Target Spell Potency");
        add("spellbound.skill_tooltip.target_cast_chance", "%s%% Target Cast Chance");
        add("spellbound.skill_tooltip.magic_resist", "%s%% Magic Resistance");
        add("spellbound.skill_tooltip.fire_resist", "%s%% Fire Resistance");
        add("spellbound.skill_tooltip.frost_resist", "%s%% Frost Resistance");
        add("spellbound.skill_tooltip.shock_resist", "%s%% Shock Resistance");
        add("spellbound.skill_tooltip.target_magic_resist", "%s%% Magic Resist on Target");
        add("spellbound.skill_tooltip.target_fire_resist", "%s%% Fire Resist on Target");
        add("spellbound.skill_tooltip.target_ice_resist", "%s%% Ice Resist on Target");
        add("spellbound.skill_tooltip.target_shock_resist", "%s%% Shock Resist on Target");
        add("spellbound.skill_tooltip.target_disease_resist", "%s%% Disease Resist on Target");
        add("spellbound.skill_tooltip.knockback", "%s Knockback Strength");
        add("spellbound.skill_tooltip.explosion_radius", "%s Explosion Radius");
        add("spellbound.skill_tooltip.projectile_count", "%s Projectile Count");
        add("spellbound.skill_tooltip.projectile_speed", "%s%% Projectile Speed");
        add("spellbound.skill_tooltip.projectile_size", "%sx Projectile Size");
        add("spellbound.skill_tooltip.random_projectile_count", "+%s-%s Projectile Count");
        add("spellbound.skill_tooltip.projectile_count_per_charge", "%s Projectile Count per Charge");
        add("spellbound.skill_tooltip.projectile_size_per_charge", "%sx Projectile Size per Charge");
        add("spellbound.skill_tooltip.damage_redux", "%s%% Damage Reduction");
        add("spellbound.skill_tooltip.physical_damage_redux", "%s%% Physical Damage Reduction");
        add("spellbound.skill_tooltip.spell_damage_redux", "%s%% Spell Damage Reduction");
        add("spellbound.skill_tooltip.projectile_damage_redux", "%s%% Projectile Damage Reduction");
        add("spellbound.skill_tooltip.pierce_count", "Pierce Level %s");
        add("spellbound.skill_tooltip.hp_threshold", "%s%% HP Threshold");
        add("spellbound.skill_tooltip.max_casts", "%s Casts");
        add("spellbound.skill_tooltip.mob_effect", "Applies ");
        add("spellbound.skill_tooltip.spell", "Casts ");
        add("spellbound.skill_tooltip.potency_scaling", "Scales with Potency");
        add("spellbound.skill_tooltip.choice", "Choice Upgrade");
        add("spellbound.skill_tooltip.weapon_imbuement", "Weapon Imbuement");
        add("spellbound.skill_tooltip.body_imbuement", "Body Imbuement");
        add("spellbound.skill_tooltip.requires", "Requires ");
        add("spellbound.skill_tooltip.requires_lvl", "Requires Lvl ");
        add("spellbound.skill_tooltip.attribute_scaling", "Scales with ");
        add("spellbound.skill_tooltip.cast_scales", "Max Cast Scales with Level");
        add("spellbound.skill_tooltip.condition", "If ");
        add("spellbound.skill_tooltip.channeled", "Channeled Cast");
        add("spellbound.skill_tooltip.charged", "Charged Cast");
        add("spellbound.skill_tooltip.no_boss_effect", "Does Not Affect Bosses");
        add("spellbound.skill_tooltip.invisibility_no_stack", "Invisibility Does Not Stack");
        add("spellbound.skill_tooltip.invisibility_override", "Overrides Invisibility");
        add("spellbound.skill_tooltip.effect_stacks", "Overrides Invisibility");
        add("spellbound.skill_tooltip.dolphins_fin", "%s%% Water Slowdown");
        add("spellbound.skill_tooltip.burning_adhesive", "%s Damage to Armor");
        add("spellbound.skill_tooltip.molten_core", "%s%% Damage per Pierce");
        add("spellbound.skill_tooltip.shatter_skin", "%s%% Armor to Damage");
        add("spellbound.skill_tooltip.mystic_armor", "%s%% Reduction per Path Level");
        add("spellbound.skill_tooltip.sublime_beacon", "%s%% Armor to Health");
        add("spellbound.skill_tooltip.farmer_villager", "Increase Crop Yields");
        add("spellbound.skill_tooltip.air_bubble", "%s Air Supply");
        add("spellbound.skill_tooltip.extended_grace", "%s%% Resource Regen");
        add("spellbound.skill_tooltip.modify_skate_speed", "%s%% Skate Speed");
        add("spellbound.skill_tooltip.arrow_cost", "%s Arrow Mana Cost");
        add("spellbound.skill_tooltip.draw_speed", "%s%% Draw Speed");

        /* TEMPLATE
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        addSkillTooltip(SBSkills., "");
        * */

        addSkillTooltip(SBSkills.FIREBALL, "Launches a ball of fire that explodes on impact");
        addSkillTooltip(SBSkills.RAPID_FIRE, "Fire a rapid stream of 3 smaller Fireballs.");
        addSkillTooltip(SBSkills.STICKY_BOMB, "Fireballs stick to surfaces or enemies, detonating after a short duration.");
        addSkillTooltip(SBSkills.CHARGED_BLAST, "Fireball can be Charged, increasing its size, explosion radius, and damage per charge.");
        addSkillTooltip(SBSkills.VOLATILE_CLUSTER, "Fireball can be Charged, increasing the number of Fireballs shot per charge.");
        addSkillTooltip(SBSkills.HOMING_MISSILE, "Fireball follows the caster's entity.");
        addSkillTooltip(SBSkills.EXPLOSIVE_AMPLIFIER, "Increases the explosion radius of all Fireball variants.");
        addSkillTooltip(SBSkills.BURNING_ADHESIVE, "Enemies struck by Sticky Bomb take additional damage to their armor.");
        addSkillTooltip(SBSkills.MOLTEN_CORE, "Fully Charged Fireballs from Charged Blast pierce enemies.");
        addSkillTooltip(SBSkills.CLUSTER_STRIKE, "Increases the max charges of Volatile Cluster");
        addSkillTooltip(SBSkills.AUTO_TARGETING, "Homing Missile no longer needs a direct entity and will track the nearest enemy to the caster.");

        addSkillTooltip(SBSkills.FLAME_JET, "Releases a short, concentrated burst of fire in front of the caster.");
        addSkillTooltip(SBSkills.JET_ENGINE, "Propels the caster in the direction they are facing, dealing Fire damage to enemies behind.");
        addSkillTooltip(SBSkills.FLAME_GEYSER, "Flame Jet originates from the position the caster points at, increasing the jet's length.");
        addSkillTooltip(SBSkills.FLAME_INFERNO, "Flame Jet fires in a ring around the caster, dealing reduced damage.");
        addSkillTooltip(SBSkills.TURBO_CHARGE, "Flame Jet can be charged. The longer the charge, the longer the length of the jet and damage dealt.");
        addSkillTooltip(SBSkills.IGNITION_BURST, "Flame Jet explodes at the end of its range at max charge, dealing extra Fire damage.");
        addSkillTooltip(SBSkills.EXPULSION_BLAST, "Flame Jet sends enemies flying in the opposite direction of the caster.");
        addSkillTooltip(SBSkills.JET_STABILIZATION, "Flame Jet can be cast while walking or sprinting.");
        addSkillTooltip(SBSkills.TURBULENCE_STREAM, "If Flame Jet is recast within a short duration, its range is increased.");
        addSkillTooltip(SBSkills.AFTERSHOCK_COMPRESSION, "If Flame Jet is recast within a short duration, its damage is increased.");
        addSkillTooltip(SBSkills.IRON_MAN, "Cast with a Smoldering Shard. Flame Jet can be channeled to continuously propel the caster.");

        addSkillTooltip(SBSkills.SOLAR_RAY, "Fire a beam of fire that deals continuous damage.");
        addSkillTooltip(SBSkills.SUNSHINE, "Doubles the range of Solar Ray.");
        addSkillTooltip(SBSkills.HEALING_LIGHT, "Allies hit by the ray are healed.");
        addSkillTooltip(SBSkills.OVERPOWER, "Gain the ability to slowly move while casting Solar Ray.");
        addSkillTooltip(SBSkills.CONCENTRATED_HEAT, "Continuously hitting the same entity increases the damage of Solar Ray.");
        addSkillTooltip(SBSkills.OVERHEAT, "Continuous use of Solar Ray causes the caster to emit intense heat, dealing fire damage to nearby enemies.");
        addSkillTooltip(SBSkills.SOLAR_BURST, "Both ends of the beam periodically release a small Solar Burst that deals additional fire damage.");
        addSkillTooltip(SBSkills.SOLAR_BORE, "The end of the Solar Ray opposite of the caster periodically explodes, setting the ground ablaze.");
        addSkillTooltip(SBSkills.BLINDING_LIGHT, "Enemies hit by the beam are blinded.");
        addSkillTooltip(SBSkills.AFTERGLOW, "Enemies hit are marked with a glow. Marked enemies take extra fire damage.");
        addSkillTooltip(SBSkills.POWER_OF_THE_SUN, "Solar Ray deals more damage during the day.");

        addSkillTooltip(SBSkills.VOLCANO, "Create a volcanic eruption that spits out 8 lava bombs per second for 10 seconds.");
        addSkillTooltip(SBSkills.INFERNO_CORE, "After the eruption ends, the volcano drops a Smoldering Shard.");
        addSkillTooltip(SBSkills.EXPLOSIVE_BARRAGE, "Each lava bomb explodes on impact.");
        addSkillTooltip(SBSkills.LAVA_FLOW, "Lava bombs turn into lava pools on impact.");

        addSkillTooltip(SBSkills.ICE_BOLT, "Fires a sharp icicle that pierces a single target, dealing frost damage and slightly reducing their movement speed.");
        addSkillTooltip(SBSkills.ICE_RING, "Fires a ring of Ice Bolts around the caster.");
        addSkillTooltip(SBSkills.GLACIAL_VOLLEY, "Channel to shoot out a continuous stream of icicles.");
        addSkillTooltip(SBSkills.ICY_JAVELIN, "Transform the Ice Bolt into an Ice Spear. For the duration, the spear can be used as a melee weapon or thrown.");
        addSkillTooltip(SBSkills.PERMAFROST_LANCE, "Ice Bolt can be charged before release, increasing it's damage and slowing effect.");
        addSkillTooltip(SBSkills.HAIL_STRIKE, "Ice Bolts rain down from the target location.");
        addSkillTooltip(SBSkills.CHILLING_AFTERMATH, "Enemies struck with any variant of Ice Bolt are afflicted with a lingering frost, temporarily reducing cast speed.");
        addSkillTooltip(SBSkills.SHATTERING_IMPACT, "Each Ice Bolt has increased Frost build up.");
        addSkillTooltip(SBSkills.FROSTBITE_SYNERGY, "Enemies affected by slows or any frost effect take additional damage from Ice Bolt.");
        addSkillTooltip(SBSkills.WINTER_IS_COMING, "Each successful strike with Ice Bolt stacks the slowing effect.");
        addSkillTooltip(SBSkills.FROST_PIERCER, "All variants of Ice Bolt pierce through enemies.");

        addSkillTooltip(SBSkills.ICE_SKATE, "Encases the caster's feet in enchanted ice, instantly freezing blocks below. Channel to move forward at increased speed, with the ability to skate across land and water.");
        addSkillTooltip(SBSkills.FRICTIONLESS, "Skating speed is increased.");
        addSkillTooltip(SBSkills.ICE_CLEATS, "Colliding with a mob while skating deals frost damage.");
        addSkillTooltip(SBSkills.FROZEN_FEET, "Enemies who stand on the ice take continuous frost damage each second.");
        addSkillTooltip(SBSkills.ICE_SNARE, "Enemies who stand on the ice trail take additional frost build up.");
        addSkillTooltip(SBSkills.SNOW_BOOTS, "Allies walking over the ice trail gain additional movement speed and are immune to sliding.");
        addSkillTooltip(SBSkills.KINETIC_FLOW, "Continuously skating temporarily grants the caster potency for Ice spells.");
        addSkillTooltip(SBSkills.SHARDS_OF_MOMENTUM, "When the spell ends, send out a cone of Ice Bolts towards the caster's look direction.");
        addSkillTooltip(SBSkills.CRYSTAL_CLEATS, "Gain additional frost build up and slow on the caster's next melee hit while skating.");
        addSkillTooltip(SBSkills.FROSTIER_WALKER, "Turns lava beneath the caster to Basalt.");
        addSkillTooltip(SBSkills.ICE_BRIDGE, "Gain the ability to freeze the air beneath the caster's feet while sneaking for a short duration.");

        addSkillTooltip(SBSkills.SHATTERING_CRYSTAL, "Creates a crystal of ice. Cast again to detonate it, dealing damage to nearby enemies.");
        addSkillTooltip(SBSkills.FRIGID_BLAST, "Enemies hit by the blast are significantly slowed.");
        addSkillTooltip(SBSkills.ICE_SHARD, "Recast on a crystal: destroy it to make it drop a frozen shard.");
        addSkillTooltip(SBSkills.CHILL, "Crystal passively emits a freezing aura, dealing frost damage every second.");
        addSkillTooltip(SBSkills.FROZEN_SHRAPNEL, "The crystal now sends out ice shards that deal extra frost damage.");
        addSkillTooltip(SBSkills.HYPOTHERMIA, "Enemies hit by the explosion have their frost resistance reduced.");
        addSkillTooltip(SBSkills.CRYSTAL_ECHO, "After detonation, the crystal temporarily reforms in its original location (once per crystal).");
        addSkillTooltip(SBSkills.THIN_ICE, "Enemies that walk near the crystal will instantly trigger the detonation.");
        addSkillTooltip(SBSkills.CHAOTIC_SHATTER, "Detonating one crystal will detonate others in the area.");
        addSkillTooltip(SBSkills.LINGERING_FROST, "After detonation, the crystal leaves a damaging mist behind, dealing frost damage and significant frost build up.");
        addSkillTooltip(SBSkills.GLACIAL_IMPACT, "Recast with a Frozen Shard to mark a crystal. Marked crystal's explosion applies Frozen and Permafrost to enemies hit.");

        addSkillTooltip(SBSkills.STORMSTRIKE, "Send out a bolt of lightning that charges a entity");
        addSkillTooltip(SBSkills.STATIC_SHOCK, "Hitting a block now creates a small explosion that applies Stormstrike to anyone it hits.");
        addSkillTooltip(SBSkills.ELECTRIFY, "Decreases the entity's shock resistance.");
        addSkillTooltip(SBSkills.SHOCK_FACTOR, "Deals extra damage scaling with the caster's mana.");
        addSkillTooltip(SBSkills.PURGE, "Deals extra damage to summoned targets, scaling with the caster's mana.");
        addSkillTooltip(SBSkills.REFRACTION, "Restores mana back to the caster when the entity takes Shock damage from sources other than Stormstrike.");
        addSkillTooltip(SBSkills.PULSATION, "Chance to paralyze the entity each damage tick.");
        addSkillTooltip(SBSkills.STORM_SHARD, "If the entity dies while affected by Stormstrike, the caster is awarded a Storm Shard.");
        addSkillTooltip(SBSkills.CHARGED_ATMOSPHERE, "Decreases the mana cost of Shock spells for a duration.");
        addSkillTooltip(SBSkills.DISARM, "Chance to disarm the entity each damage tick.");
        addSkillTooltip(SBSkills.SUPERCHARGE, "Increases the potency of Shock spells if the entity dies while affected by Stormstrike.");

        addSkillTooltip(SBSkills.ELECTRIC_CHARGE, "Sneakily apply an electric charge to the entity. Recast to discharge.");
        addSkillTooltip(SBSkills.ELECTRIFICATION, "Applies Stormstrike on discharge.");
        addSkillTooltip(SBSkills.SUPERCONDUCTOR, "Decreases entity's shock resistance on discharge.");
        addSkillTooltip(SBSkills.PIEZOELECTRIC, "If killed by Electric Charge, the enemy drops a storm shard.");
        addSkillTooltip(SBSkills.OSCILLATION, "Increases the discharge damage for each storm shard in the caster's inventory. All shards are destroyed on discharge.");
        addSkillTooltip(SBSkills.HIGH_VOLTAGE, "Recast with a storm shard to instantly stun the entity.");
        addSkillTooltip(SBSkills.UNLEASHED_STORM, "If killed by Electric Charge, the entity will explode, damaging nearby enemies.");
        addSkillTooltip(SBSkills.STORM_SURGE, "If killed by Electric Charge, mana is restored to the caster.");
        addSkillTooltip(SBSkills.CHAIN_REACTION, "The discharge applies Electric Charge to all nearby enemies, including the caster. The secondary charge is discharged immediately.");
        addSkillTooltip(SBSkills.AMPLIFY, "Electric Charge can be Channeled seconds to increase the damage");
        addSkillTooltip(SBSkills.ALTERNATING_CURRENT, "The discharge has a small chance to instantly kill the entity. Does not work on entity with more than twice the caster's current health. On failure, the caster takes damage proportional to their max health.");

        addSkillTooltip(SBSkills.STORM_RIFT, "Creates a storm portal. If two portals are active, those approaching either get warped across and take shock damage to health and mana.");
        addSkillTooltip(SBSkills.STORM_FURY, "The vortex doubles in size and damage.");
        addSkillTooltip(SBSkills.DISPLACEMENT_FIELD, "A single portal can now teleport enemies to a random location.");
        addSkillTooltip(SBSkills.MAGNETIC_FIELD, "The vortex has twice the pull strength. Enemies caught in the field have their armor reduced.");
        addSkillTooltip(SBSkills.EVENT_HORIZON, "When a entity is warped, they pull nearby enemies towards the warp field.");
        addSkillTooltip(SBSkills.CHARGED_RIFT, "Each warp between portals charges the storm, increasing shock damage.");
        addSkillTooltip(SBSkills.MOTION_SICKNESS, "Warped enemies have their movement, attack, and mining speed reduced.");
        addSkillTooltip(SBSkills.FORCED_WARP, "Upon being warped, targets are launched out of the portal with a high velocity, potentially dealing damage on impact.");
        addSkillTooltip(SBSkills.STORM_CALLER, "Generate a cloud above both portals that discharge lightning periodically dealing shock damage.");
        addSkillTooltip(SBSkills.IMPLOSION, "Recast while targeting a portal with a storm shard to detonate the portal, applying Stormstrike to anyone in the area.");
        addSkillTooltip(SBSkills.ORBITAL_SHELL, "Recast while targeting a portal with a shard to mark a portal. Marked portals will orbit around the origin.");

//        addSkillTooltip(SBSkills.CYCLONE, "Fire a tornado that blows away enemies with a 5-block radius for 10 seconds.");
//        addSkillTooltip(SBSkills.WHIRLING_TEMPEST, "The tornado now pulls enemies towards the center before launching them.");
//        addSkillTooltip(SBSkills.FALLING_DEBRIS, "Cyclone occasionally picks up blocks, dealing damage on impact.");
//        addSkillTooltip(SBSkills.VORTEX, "Cyclones can combine to increase the size and push/pull range. Can stack up to 3 times.");
//        addSkillTooltip(SBSkills.MAELSTROM, "Increases the max stack size of Cyclone from 3 to 6.");
//        addSkillTooltip(SBSkills.HURRICANE, "Increases the push/pull force.");
//        addSkillTooltip(SBSkills.EYE_OF_THE_STORM, "Caster can ride the Cyclone. Grants Slow Falling on dismount.");
//        addSkillTooltip(SBSkills.GALE_FORCE, "The cyclones moves faster and last 5 seconds longer.");
//        addSkillTooltip(SBSkills.FROSTFRONT, "Enemies caught take 4 frost damage per second and are have their movement speed slowed by 50%.");
//        addSkillTooltip(SBSkills.STATIC_CHARGE, "Enemies caught take 4 shock damage per second");
//        addSkillTooltip(SBSkills.HAILSTORM, "Casting Cyclone triggers a hailstorm (requires both Static Charge and Frostfront).");

        addSkillTooltip(SBSkills.STRIDE, "Increases the caster's movement speed");
        addSkillTooltip(SBSkills.QUICK_SPRINT, "Speed is additionally increased by a short amount at the start of the spell.");
        addSkillTooltip(SBSkills.GALLOPING_STRIDE, "Base spell speed is increased permanently.");
        addSkillTooltip(SBSkills.RIDERS_RESILIENCE, "All movement benefits are applied to mounts.");
        addSkillTooltip(SBSkills.FLEETFOOTED, "Nearby allies gain movement speed while near the caster.");
        addSkillTooltip(SBSkills.SUREFOOTED, "Step height is increased.");
        addSkillTooltip(SBSkills.AQUA_TREAD, "Gain the ability to walk on water.");
        addSkillTooltip(SBSkills.ENDURANCE, "Spell duration is doubled.");
        addSkillTooltip(SBSkills.MOMENTUM, "For each second travelled, the caster gains additional attack speed.");
        addSkillTooltip(SBSkills.STAMPEDE, "You can charge through enemies, knocking them back and dealing magic damage.");
        addSkillTooltip(SBSkills.MARATHON, "Food consumption is halted.");

        addSkillTooltip(SBSkills.DOLPHINS_FIN, "Increases the caster's swim speed and water movement efficiency. Also reduces the caster's water speed reduction.");
        addSkillTooltip(SBSkills.MERMAIDS_TAIL, "Increases the swim speed and water speed reduction bonuses.");
        addSkillTooltip(SBSkills.AQUATIC_DASH, "Recast to perform an instant dash forward through the water.");
        addSkillTooltip(SBSkills.SHARK_ATTACK, "Passing through an enemy with Aquatic Dash deals minor damage and knockback.");
        addSkillTooltip(SBSkills.ECHOLOCATION, "Recast to emit a sonar ping, highlighting all entities in the water within range.");
        addSkillTooltip(SBSkills.POD_LEADER, "Nearby allies gain the swim speed benefits.");
        addSkillTooltip(SBSkills.SLIPSTREAM, "Continuously swimming increases the swim speed bonus and grants immunity to Mining Fatigue.");
        addSkillTooltip(SBSkills.SONAR_BLAST, "Recast to emit a conical wave of force in the direction the caster is facing.");
        addSkillTooltip(SBSkills.KELP_VEIL, "Remaining motionless underwater grants the caster invisibility until the next movement or action.");
        addSkillTooltip(SBSkills.HAMMERHEAD, "Underwater mining speed reduction is negated.");
        addSkillTooltip(SBSkills.OCEAN_DWELLER, "Gain the ability to breathe underwater.");

        addSkillTooltip(SBSkills.COBBLED_HIDE, "Increases the caster's armor.");
        addSkillTooltip(SBSkills.IRON_HIDE, "Additionally increases the caster's armor and gain projectile damage reduction.");
        addSkillTooltip(SBSkills.DIAMOND_HIDE, "Additionally increases the caster's armor and gain spell damage reduction.");
        addSkillTooltip(SBSkills.DRAGON_HIDE, "Additionally increases the caster's armor and gain fire resistance.");
        addSkillTooltip(SBSkills.GRANITE_GRIP, "Increases the caster's knockback resistance.");
        addSkillTooltip(SBSkills.BEDROCK_BASTION, "Falling below a certain HP threshold grants the caster temporary invulnerability until the next hit, reducing spell duration.");
        addSkillTooltip(SBSkills.STONE_WALL, "Increases the spell's duration.");
        addSkillTooltip(SBSkills.SHATTER_SKIN, "Recast to explode the rocky shell, dealing damage proportional to the armor bonus to nearby enemies.");
        addSkillTooltip(SBSkills.MASONRY_WARD, "Automatically block a portion of spell damage every few seconds.");
        addSkillTooltip(SBSkills.BOULDERBACK, "Retaliate a spray of gravel when struck by melee damage, reflecting a portion of the damage back to the attacker.");
        addSkillTooltip(SBSkills.INFUSED_STONE, "Receiving spell damage increases mana regeneration.");

        addSkillTooltip(SBSkills.CREATE_OBJECT, "Creates a Stone Pickaxe in the caster's inventory. It cannot be cast from the player's inventory. Recast to dismiss the tools.");
        addSkillTooltip(SBSkills.LUMBERJACK, "Creates a Stone Axe.");
        addSkillTooltip(SBSkills.EXCAVATOR, "Creates a Stone Shovel.");
        addSkillTooltip(SBSkills.HARVESTER, "Creates a Stone Hoe.");
        addSkillTooltip(SBSkills.KNIGHT, "Creates a Stone Sword.");
        addSkillTooltip(SBSkills.ADVENTURER, "Equips a full set of Leather Armor.");
        addSkillTooltip(SBSkills.SCOUT, "Creates a Spyglass.");
        addSkillTooltip(SBSkills.LASTING_PROVISIONS, "Tool duration is increased.");
        addSkillTooltip(SBSkills.ARTISANS_TOUCH, "Tools and gear are increased by +1 tier.");
        addSkillTooltip(SBSkills.MASTERWORK_GEAR, "Tools and gear are increased by +2 tiers.");
        addSkillTooltip(SBSkills.MYSTIC_TOOLSMITH, "All tools and gear are given a random enchantment.");

        addSkillTooltip(SBSkills.SHADOW_GATE, "Deploy 2 shadow portals (must be in a low light level), allowing passage in both directions.");
        addSkillTooltip(SBSkills.REACH, "Double the range of the portals");
        addSkillTooltip(SBSkills.BLINK, "Passing through the portals increases the caster's movement speed.");
        addSkillTooltip(SBSkills.SHADOW_ESCAPE, "When the caster enters the portal at low health, they gain invisibility after exiting.");
        addSkillTooltip(SBSkills.OPEN_INVITATION, "Anyone can pass through the portals.");
        addSkillTooltip(SBSkills.QUICK_RECHARGE, "The caster receives mana any time someone passes through a portal.");
        addSkillTooltip(SBSkills.UNWANTED_GUESTS, "Enemies that pass through a portal have their attack and spell damage reduced.");
        addSkillTooltip(SBSkills.BAIT_AND_SWITCH, "Enemies passing through a portal take damage to health and mana.");
        addSkillTooltip(SBSkills.DARKNESS_PREVAILS, "Portals can be spawned in any light level.");
        addSkillTooltip(SBSkills.GRAVITY_SHIFT, "Exiting the portal launches entities in the air, applying slow falling to the caster and allies, if applicable.");
        addSkillTooltip(SBSkills.DUAL_DESTINATION, "Can now deploy an additional portal. Order of travel goes by order placed.");

        addSkillTooltip(SBSkills.MYSTIC_ARMOR, "Reduces incoming spell damage, scaling with Path level.");
        addSkillTooltip(SBSkills.FORESIGHT, "Decreases spell's mana cost");
        addSkillTooltip(SBSkills.ARCANE_VENGEANCE, "Increases attack damage after the caster blocks an attack.");
        addSkillTooltip(SBSkills.EQUILIBRIUM, "When the caster gets hit, reflect damage scaling with health back to the attacker.");
        addSkillTooltip(SBSkills.PLANAR_DEFLECTION, "Reflects a portion of melee damage taken back to the attacker.");
        addSkillTooltip(SBSkills.PURSUIT, "Increases the caster's movement speed.");
        addSkillTooltip(SBSkills.COMBAT_PERCEPTION, "Chance to dodge a melee attack.");
        addSkillTooltip(SBSkills.CRYSTALLINE_ARMOR, "Increases the caster's armor.");
        addSkillTooltip(SBSkills.ELDRITCH_INTERVENTION, "Restores caster to half health if below a certain HP threshold.");
        addSkillTooltip(SBSkills.SUBLIME_BEACON, "Periodically restores health scaling with the caster's armor.");
        addSkillTooltip(SBSkills.SOUL_RECHARGE, "Restores the caster to full health if below a certain HP threshold, consuming a flux shard in the caster's inventory.");

        addSkillTooltip(SBSkills.SUMMON_UNDEAD, "Summons a Zombie to fight for the caster.");
        addSkillTooltip(SBSkills.SUMMON_SKELETON, "Summons a Skeleton.");
        addSkillTooltip(SBSkills.SUMMON_DROWNED, "Summons a Drowned.");
        addSkillTooltip(SBSkills.SUMMON_ZOMBIFIED_PIGLIN, "Summons a Zombified Piglin.");
        addSkillTooltip(SBSkills.SUMMON_PHANTOM, "Summons a Phantom.");
        addSkillTooltip(SBSkills.ROTTEN_SOLDIERS, "Zombies inflict disease build up.");
        addSkillTooltip(SBSkills.HALL_OF_THE_DEAD, "Upon death, Skeletons fall into a pile of bones. If not hit with Fire Damage, they come back to life.");
        addSkillTooltip(SBSkills.SUNKEN_BREATH, "Drowned grant caster water breathing.");
        addSkillTooltip(SBSkills.CRIMSON_PACT, "Zombified Piglin deal bonus damage to any entity that recently damaged the caster and negate Fire Damage.");
        addSkillTooltip(SBSkills.SILENT_NIGHT, "Phantom hits silence targets.");
        addSkillTooltip(SBSkills.CORPSE_EXPLOSION, "Recast on an undead summon to explode it, dealing magic damage to nearby enemies and healing the caster.");

        addSkillTooltip(SBSkills.SUMMON_VILLAGER, "Summons a Villager without a profession, scaling with charge.");
        addSkillTooltip(SBSkills.FARMER_VILLAGER, "Summons a Farmer Villager.");
        addSkillTooltip(SBSkills.LIBRARIAN_VILLAGER, "Summons a Librarian Villager.");
        addSkillTooltip(SBSkills.TOOLSMITH_VILLAGER, "Summons a Toolsmith Villager.");
        addSkillTooltip(SBSkills.CARTOGRAPHER_VILLAGER, "Summons a Cartographer Villager.");
        addSkillTooltip(SBSkills.CLERIC_VILLAGER, "Summons a Cleric Villager.");
        addSkillTooltip(SBSkills.EXTENDED_SERVICE, "Increases the Villager duration.");
        addSkillTooltip(SBSkills.WHOLESALE, "Reduces summoned Villager trade costs.");
        addSkillTooltip(SBSkills.BOUNTIFUL, "Villagers killed by enemies have a chance to drop a random trade.");
        addSkillTooltip(SBSkills.LOYAL_PROTECTOR, "Spawn an Iron Golem alongside the Villager.");
        addSkillTooltip(SBSkills.SHOW_ME_THE_ROPES, "Each Villager grants the caster a unique passive.");

        addSkillTooltip(SBSkills.BOUND_BOW, "Creates a magic bow. The bow generates arrows at the cost of mana.");
        addSkillTooltip(SBSkills.QUICKDRAW, "Bound Bow draw speed is increased.");
        addSkillTooltip(SBSkills.SPECTRAL_VOLLEY, "Shots are split into multiple arrows.");
        addSkillTooltip(SBSkills.PIERCING_SHOT, "Arrows can pierce through enemies.");
        addSkillTooltip(SBSkills.INFUSED_SHOT, "Arrows now deal damage based on the chose Ruin type.");
        addSkillTooltip(SBSkills.MYSTIC_MARKSMAN, "Bound Bow no longer costs mana to shoot arrows.");
        addSkillTooltip(SBSkills.BOUND_ARROW, "Hitting a target marks them temporarily. If killed while marked, a dormant Soul Shard is filled in the caster's inventory.");
        addSkillTooltip(SBSkills.ARCHERY_PROWESS, "Every third shot is a guaranteed critical hit.");
        addSkillTooltip(SBSkills.WRAITH_SHOT, "Arrows can phase through blocks.");
        addSkillTooltip(SBSkills.HEATSEEKER, "Arrows will home on to targets.");
        addSkillTooltip(SBSkills.BOUND_MARKSMAN, "Instead of summoning a bow, summon a Marksman who gains all the previous benefits from the bow.");

        addSkillTooltip(SBSkills.SUMMON_WOLF_PACK, "Summons a Spectral Wolf");
        addSkillTooltip(SBSkills.HELLHOUND, "Summons Hellhounds from the Nether that are immune to fire and deal Fire damage");
        addSkillTooltip(SBSkills.SHADOW_WOLF, "Summons Shadow Wolves that teleport around their target while attacking.");
        addSkillTooltip(SBSkills.BLOOD_SCENT, "Wolves do more damage to targets less than half health.");
        addSkillTooltip(SBSkills.THICK_FUR, "Wolves have more health and damage resistance when in their proper environment.");
        addSkillTooltip(SBSkills.PACK_LEADER, "One of the summoned wolves is larger and has more HP. All summoned wolves deal more damage until the Alpha is killed.");
        addSkillTooltip(SBSkills.SHARP_CLAWS, "Spectral Wolves cause Bleed build-up.");
        addSkillTooltip(SBSkills.BRIMSTONE, "When a Hellhound dies, it explodes, dealing Fire damage to nearby enemies.");
        addSkillTooltip(SBSkills.ASSASSINATE, "The Shadow Wolf silences targets while in the dark.");
        addSkillTooltip(SBSkills.LONE_WOLF, "Cast with a filled Soul Shard. Instead of summoning wolves, the caster channels the spirit of the best, gaining increased movement speed, jump height, and strength. Unarmed attacks cause Bleed build-up.");
        addSkillTooltip(SBSkills.FENRIR, "Cast with a filled Soul Shard. Summons the giant wolf Fenrir");

        addSkillTooltip(SBSkills.WILD_MUSHROOM, "Plants a wild mushroom at the entity location, periodically expelling magic spores, dealing damage to nearby enemies.");
        addSkillTooltip(SBSkills.VILE_INFLUENCE, "Increases the spore radius.");
        addSkillTooltip(SBSkills.HASTENED_GROWTH, "Decreases the explosion interval.");
        addSkillTooltip(SBSkills.ENVENOM, "Spores now poison enemies.");
        addSkillTooltip(SBSkills.PARASITIC_FUNGUS, "Enemies hit by a mushroom explosion are taunted.");
        addSkillTooltip(SBSkills.NATURES_DOMINANCE, "Each active mushroom increases the spell's damage.");
        addSkillTooltip(SBSkills.FUNGAL_HARVEST, "When 3 mushrooms are active, gain increased mana regeneration.");
        addSkillTooltip(SBSkills.POISON_ESSENCE, "If a entity dies to a mushroom, the spell temporarily gains potency.");
        addSkillTooltip(SBSkills.SYNTHESIS, "If a entity dies to a mushroom, the casting cost of the spell is temporarily decreased.");
        addSkillTooltip(SBSkills.LIVING_FUNGUS, "Recast on a mushroom to spawn a Mini Mushroom minion.");
        addSkillTooltip(SBSkills.PROLIFERATION, "Mini Mushroom minions can be bonemealed to spawn a Giant Mushroom.");

        addSkillTooltip(SBSkills.SUMMON_CAT_SPIRIT, "Summons a totem spirit for 60 seconds. It changes between warrior form (fighting stance) and cat form (healing stance).");
        addSkillTooltip(SBSkills.CATS_AGILITY, "In cat form, the spirit gains increased movement speed.");
        addSkillTooltip(SBSkills.FERAL_FURY, "In cat form, the spirit gains increase attack damage and speed.");
        addSkillTooltip(SBSkills.PRIMAL_RESILIENCE, "In cat form, the spirit's regenerate +5% of its max health.");
        addSkillTooltip(SBSkills.TOTEMIC_BOND, "The caster receives a portion of the spirit's healing while in cat form.");
        addSkillTooltip(SBSkills.STEALTH_TACTICS, "In cat form, the spirit will turn invisible for 7 seconds if its health drops below 25%. 1 min. cooldown.");
        addSkillTooltip(SBSkills.SAVAGE_LEAP, "In warrior form, the spirit can perform a leap forward, knocking back all enemies.");
        addSkillTooltip(SBSkills.TOTEMIC_ARMOR, "In warrior form, the spirit receives an armor buff that reduces physical damage by 25%.");
        addSkillTooltip(SBSkills.WARRIORS_ROAR, "In warrior form, the spirit can let out a roar that increases ally attack damage by 15% for 10 seconds.");
        addSkillTooltip(SBSkills.TWIN_SPIRITS, "The caster gains the ability to summon a second spirit, allowing for two spirits to fight simultaneously - one in warrior form, the other in cat form.");
        addSkillTooltip(SBSkills.NINE_LIVES, "If the spirit is killed, it will instantly revive with 50% health (only once per summoning).");

        addSkillTooltip(SBSkills.HEALING_TOUCH, "Heals the caster for a short duration.");
        addSkillTooltip(SBSkills.BLASPHEMY, "Inflicts Disease buildup on the attacker when struck by melee.");
        addSkillTooltip(SBSkills.CONVALESCENCE, "Grants immunity to Disease.");
        addSkillTooltip(SBSkills.DIVINE_BALANCE, "Increases the duration and the mana cost.");
        addSkillTooltip(SBSkills.NATURES_TOUCH, "Instantly restores a small portion of health to the caster.");
        addSkillTooltip(SBSkills.CLEANSING_TOUCH, "Removes a random negative effect from the caster.");
        addSkillTooltip(SBSkills.ACCELERATED_GROWTH, "Instantly restores a small portion of hunger to the caster.");
        addSkillTooltip(SBSkills.HEALING_STREAM, "Each tick restores extra health scaling with the caster's missing mana.");
        addSkillTooltip(SBSkills.TRANQUILITY_OF_WATER, "Increases mana regeneration");
        addSkillTooltip(SBSkills.OVERGROWTH, "While at full health, each heal tick increases the caster's max health.");
        addSkillTooltip(SBSkills.OAK_BLESSING, "Temporarily increases armor if the caster's health drops below a certain threshold.");

        addSkillTooltip(SBSkills.BLESSING, "Grants a small regeneration buff to the entity.");
        addSkillTooltip(SBSkills.COURAGE, "Increases the targets armor.");
        addSkillTooltip(SBSkills.ARCANE_RESTORATION, "Coverts the regeneration to mana.");
        addSkillTooltip(SBSkills.SATIATING_BLESSING, "Converts the regeneration to hunger.");
        addSkillTooltip(SBSkills.AIR_BUBBLE, "Converts the regeneration to air supply.");
        addSkillTooltip(SBSkills.PURIFYING_WARD, "Removes a random negative effect from the entity.");
        addSkillTooltip(SBSkills.EXTENDED_GRACE, "Increases the duration and amplifies the regeneration effect.");
        addSkillTooltip(SBSkills.SHARED_BOON, "Allows Blessing to entity two allies within a small radius if cast near another entity.");
        addSkillTooltip(SBSkills.OVERFLOWING_AID, "Grants damage reduction to the entity if the relevant resource is full.");
        addSkillTooltip(SBSkills.CONSECRATED_PRESENCE, "Allies within a short distance of a blessed entity receive half the benefits.");
        addSkillTooltip(SBSkills.UPLIFTING_CHORUS, "If the entity takes a fatal blow, they are revived. The caster takes half their current HP in damage.");

        addSkillTooltip(SBSkills.SMITE, "The caster imbues their weapon with light Divine energy, dealing extra damage to undead.");
        addSkillTooltip(SBSkills.PRAYERFUL_STRIKE, "Raise and slam the weapon into the ground, dealing damage to nearby undead and healing allies.");
        addSkillTooltip(SBSkills.SACRED_BLADE, "Fire off a golden blade projectile from the weapon.");
        addSkillTooltip(SBSkills.GOLDEN_PARRY, "Weapon gains the ability to parry melee hits/projectiles and gains increased knockback.");
        addSkillTooltip(SBSkills.OATHSWORN, "Increases the buff duration.");
        addSkillTooltip(SBSkills.GOLDEN_LAND, "Performing Prayerful Strike releases a blast of Divine energy that coalesces into golden darts that home onto nearby enemies.");
        addSkillTooltip(SBSkills.SHARDS_OF_PURITY, "Each dart from Golden Land applies a damage debuff to targets");
        addSkillTooltip(SBSkills.BLESSED_ARC, "The blade now travels faster and is bigger");
        addSkillTooltip(SBSkills.REFLECTIVE_JUDGEMENT, "After a successful parry, the parried enemy takes increased damage from the caster's next strike. Projectiles are reflected back at the target.");
        addSkillTooltip(SBSkills.SACRED_PARRY, "After a successful parry, the caster will automatically counterattack with Sacred Blade.");
        addSkillTooltip(SBSkills.BLACK_BLADE, "Imbue the weapon with dark Divine energy. The weapon now scales with negative judgement and all upgrades affect all entities. Strikes reduce target's max HP for a short duration.");

        addSkillTooltip(SBSkills.SIPHON, "Channel on to link to a entity. While linked, the caster gains a portion of the entity's health.");
        addSkillTooltip(SBSkills.GRIM_REACH, "Doubles the link range");
        addSkillTooltip(SBSkills.GLUTTONY, "If the caster is at full health, the spell restores hunger instead.");
        addSkillTooltip(SBSkills.WITHERING, "The entity suffers Slowness II while being siphoned.");
        addSkillTooltip(SBSkills.SOUL_TAP, "You now drain mana instead of health (mana is not absorbed).");
        addSkillTooltip(SBSkills.PARASITIC_LINK, "When the entity casts a spell, the caster receives a portion of the mana cost.");
        addSkillTooltip(SBSkills.UNRELENTING, "The link can persist through walls/blocks for a short duration before breaking.");
        addSkillTooltip(SBSkills.OVERHEAL, "If health and hunger are full, Siphon temporarily increases the caster's max health.");
        addSkillTooltip(SBSkills.IRON_MAIDEN, "Attacks from the entity deal less damage to the caster.");
        addSkillTooltip(SBSkills.ARCANE_FEEDBACK, "If the entity runs out of mana, they are Silenced and take damage instead.");
        addSkillTooltip(SBSkills.HARVEST, "The caster links to all nearby enemies, draining from them simultaneously.");

        addSkillTooltip(SBSkills.HEALING_BLOSSOM, "Plants a divine blossom. After blooming, the blossom heals the caster when nearby.");
        addSkillTooltip(SBSkills.THORNY_VINES, "Enemies within the range of the blossom take magic damage.");
        addSkillTooltip(SBSkills.BLOOM, "The blossom now activates immediately after casting.");
        addSkillTooltip(SBSkills.ETERNAL_SPRING, "The blossom duration is increased.");
        addSkillTooltip(SBSkills.FLOWER_FIELD, "Allies receive half the healing from the blossom.");
        addSkillTooltip(SBSkills.FLOURISHING_GROWTH, "If the caster's health reaches full, the excess health is converted into mana.");
        addSkillTooltip(SBSkills.HEALING_WINDS, "The blossom now follows the caster.");
        addSkillTooltip(SBSkills.BURST_OF_LIFE, "Instantly heals the caster upon activation.");
        addSkillTooltip(SBSkills.PETAL_SHIELD, "The caster gains extra armor when near the blossom.");
        addSkillTooltip(SBSkills.VERDANT_RENEWAL, "Cleanses all negative effects from the caster");
        addSkillTooltip(SBSkills.REBIRTH, "If the caster takes fatal damage near the blossom, half of their health is automatically restored.");

        addSkillTooltip(SBSkills.FLICKER, "Instantly teleports the caster half of their cast range. Can be used directionally.");
        addSkillTooltip(SBSkills.DISTANT_FLICKER, "Increases the range to the caster's full cast range.");
        addSkillTooltip(SBSkills.SWIFT_SHADOWS, "Can be cast while walking or sprinting.");
        addSkillTooltip(SBSkills.STEP_INTO_SHADOW, "The caster gains invisibility after teleporting.");
        addSkillTooltip(SBSkills.SILENT_STEP, "The caster gives off no sound after teleporting.");
        addSkillTooltip(SBSkills.CONFUSION, "Creates a Doppelgänger at the cast location.");
        addSkillTooltip(SBSkills.BLINDING_MIRAGE, "Enemies that damage the decoy are blinded.");
        addSkillTooltip(SBSkills.PHANTOM_LURE, "Nearby enemies are taunted towards the decoy.");
        addSkillTooltip(SBSkills.SHADOW_FEINT, "The decoy can move a short distance in a random direction.");
        addSkillTooltip(SBSkills.LOOK_OVER_HERE, "The caster no longer teleports, but immediately turns invisible, sending a decoy in a chosen direction.");
        addSkillTooltip(SBSkills.HALL_OF_MIRRORS, "Recast to swap places with the decoy, ending the invisibility.");

        addSkillTooltip(SBSkills.CURSED_RUNE, "Place a rune at the entity location. Enemies who step on it take a small amount of magic damage.");
        addSkillTooltip(SBSkills.MAGE_WRECK, "Drains mana from enemies who step on the rune.");
        addSkillTooltip(SBSkills.DISARMING_CURSE, "Disarms the entity.");
        addSkillTooltip(SBSkills.MIRROR_CURSE, "Summons a Doppelgänger of the entity");
        addSkillTooltip(SBSkills.CURSE_OF_PAIN, "The entity takes extra physical damage.");
        addSkillTooltip(SBSkills.CURSE_OF_SILENCE, "The entity is silenced.");
        addSkillTooltip(SBSkills.VANISHING_CURSE, "Teleports the entity away from the location.");
        addSkillTooltip(SBSkills.CURSE_OF_WEAKNESS, "Reduces the entity's attack damage.");
        addSkillTooltip(SBSkills.CURSE_OF_SUSCEPTIBILITY, "The entity takes extra magic damage.");
        addSkillTooltip(SBSkills.TANGLEFOOT_CURSE, "The entity is rooted.");
        addSkillTooltip(SBSkills.HIDDEN_RUNE, "The Rune is invisible to everyone but the caster.");

        addSkillTooltip(SBSkills.SHADOW_VEIL, "Creates a mist of shadows. Enemies caught in the mist are blinded.");
        addSkillTooltip(SBSkills.DARK_SHROUD, "Increases the veil's duration.");
        addSkillTooltip(SBSkills.EXPANDING_SHADOWS, "Increases the veil's radius.");
        addSkillTooltip(SBSkills.IN_THE_SHADOWS, "Allies gain invisibility periodically inside the veil.");
        addSkillTooltip(SBSkills.HIDDEN_WOUNDS, "Player enemies in the mist have their health and hunger hidden.");
        addSkillTooltip(SBSkills.DECEPTIVE_ECHOES, "Enemies in the mist occasionally hear fake mob sounds.");
        addSkillTooltip(SBSkills.WEIGHTED_VEIL, "Projectiles fired into the veil quickly lose the momentum.");
        addSkillTooltip(SBSkills.SAPPING_FEAR, "If enemies remain in the veil for half its duration, they get feared.");
        addSkillTooltip(SBSkills.CLOUDED_SENSES, "Enemies in the veil have a chance to \"miss\" any attack.");
        addSkillTooltip(SBSkills.DEEP_NIGHT, "Allies remain invisible while inside the veil.");
        addSkillTooltip(SBSkills.SHADOW_DOMAIN, "Enemies caught in the veil cannot leave the veil until the spell ends.");

        addSkillTooltip(SBSkills.NIGHTBLADE, "Imbues the weapon in the caster's main hand with shadow magic, granting the next melee attack bonus magic damage. The spell ends upon hitting an enemy.");
        addSkillTooltip(SBSkills.LINGERING_EDGE, "The imbuement lasts for more hits.");
        addSkillTooltip(SBSkills.UNEXPECTED, "If the caster attacks an enemy from behind, the bonus damage is doubled.");
        addSkillTooltip(SBSkills.NUMBING_POISON, "Enemies hit by Nightblade are greatly slowed.");
        addSkillTooltip(SBSkills.VAMPIRIC_BLADE, "The caster heals for a portion of the bonus damage dealt by Nightblade.");
        addSkillTooltip(SBSkills.EVASIVE_STANCE, "The caster will dodge the first attack from an enemy after activating Nightblade.");
        addSkillTooltip(SBSkills.MUFFLE, "Enemies hit by Nightblade are Silenced.");
        addSkillTooltip(SBSkills.UMBRAL_SIGHT, "While Nightblade is active, the caster gains Night Vision.");
        addSkillTooltip(SBSkills.ASSASSINS_BOUNTY, "If an enemy is killed in darkness, from behind, with a critical hit, they drop a Fool's Shard.");
        addSkillTooltip(SBSkills.SMOKE_BOMB, "Upon hitting an enemy, a Shadow Veil is created.");
        addSkillTooltip(SBSkills.THROAT_SLIT, "Cast with a Fool's Shard. The next attack is guaranteed to be a critical hit and apply Bleed.");

        addSkillTooltip(SBSkills.SHADOWBOND, "Caster and entity gain invisibility. When the invisibility is broken, the caster and entity swap places.");
        addSkillTooltip(SBSkills.EVERLASTING_BOND, "Increases the duration of invisibility.");
        addSkillTooltip(SBSkills.SHADOW_STEP, "After the swap, the caster's movement speed is increased.");
        addSkillTooltip(SBSkills.SNEAK_ATTACK, "After the swap, the caster's first attack within a short duration deals more damage.");
        addSkillTooltip(SBSkills.SILENT_EXCHANGE, "After the swap, the entity is Silenced.");
        addSkillTooltip(SBSkills.SNARE, "After the swap, the entity is rooted.");
        addSkillTooltip(SBSkills.DISORIENTED, "After the swap, the entity gets dizzy and temporarily deals less damage.");
        addSkillTooltip(SBSkills.OBSERVANT, "The entity is outlined to the caster while invisible.");
        addSkillTooltip(SBSkills.REVERSAL, "After the swap, the caster can recast to swap back with the entity.");
        addSkillTooltip(SBSkills.LIVING_SHADOW, "After the swap, the caster remains invisible and leaves behind a decoy.");
        addSkillTooltip(SBSkills.SHADOW_CHAIN, "The spell can now affect an additional entity. Swapping order is in the order of targets affected.");

        addSkillTooltip(SBSkills.PURGE_MAGIC, "Stops all of the targets active spells.");
        addSkillTooltip(SBSkills.RADIO_WAVES, "Purge Magic is now cast in an AoE.");
        addSkillTooltip(SBSkills.COUNTER_MAGIC, "Gain a magic shield that negates any spell cast on the caster.");
        addSkillTooltip(SBSkills.CLEANSE, "Removes all harmful effects.");
        addSkillTooltip(SBSkills.MANA_SPONGE, "Absorbs a portion of the mana cost if attacked by a spell.");
        addSkillTooltip(SBSkills.DOMINANT_MAGIC, "Silences the entity.");
        addSkillTooltip(SBSkills.RESIDUAL_DISRUPTION, "Targets hit with Purge Magic have reduced cast chance.");
        addSkillTooltip(SBSkills.UNFOCUSED, "Reduces the entity's spell power.");
        addSkillTooltip(SBSkills.MAGIC_POISONING, "Mana is reduced for each active spell purged.");
        addSkillTooltip(SBSkills.NULLIFICATION, "Removes a random enchantment from the entity's equipment");
        addSkillTooltip(SBSkills.EXPUNGE, "Removes a spell from the entity's knowledge.");
    }

    protected void riddleDescriptions() {
        addRiddleTooltip(SBSpells.FLICKER, "§oI am the child of opposites, born of a hiss\nI am the glass that mocks the hammer's kiss\nI am the foundation for the floating word\nand the key to the world unheard§r");
        addRiddleTooltip(SBSpells.SHADOW_VEIL, "§oI am the sudden night within the sea\nThe coward’s only guarantee\nI am the cloud that holds no rain\nThe phantom shield, the liquid stain\nBy the soft and spineless I’m deployed\nTo trap the light inside the void§r");
        addRiddleTooltip(SBSpells.CURSED_RUNE, "§oI am a rock of purest white\nYet cast no spark when in a fight\nI shatter against the armor plate\nUsed in a war devoid of hate\nBut hold me tight within your grasp\nAnd I turn to tears at the very last§r");
    }

    protected void runeEntries() {
        add("rune.spellbound.curse", "Minor Harm Curse");
        add("rune.spellbound.curse.description", "Target takes 2 magic damage");
        add("rune.spellbound.mage_wreck", "Mage Wreck Curse");
        add("rune.spellbound.mage_wreck.description", "Drains 4 mana from the target per second");
        add("rune.spellbound.disarming_curse", "Disarming Curse");
        add("rune.spellbound.disarming_curse.description", "Disarms the target");
        add("rune.spellbound.mirror_curse", "Mirror Curse");
        add("rune.spellbound.mirror_curse.description", "Summons a Doppelgänger of the target");
        add("rune.spellbound.pain_curse", "Curse of Pain");
        add("rune.spellbound.pain_curse.description", "Target takes +10% physical damage");
        add("rune.spellbound.silent_curse", "Curse of Silence");
        add("rune.spellbound.silent_curse.description", "Silences the target for 3 seconds");
        add("rune.spellbound.vanishing_curse", "Vanishing Curse");
        add("rune.spellbound.vanishing_curse.description", "Teleports the target away");
        add("rune.spellbound.weakness_curse", "Curse of Weakness");
        add("rune.spellbound.weakness_curse.description", "Target deals -10% physical damage");
        add("rune.spellbound.susceptibility_curse", "Curse of Susceptibility");
        add("rune.spellbound.susceptibility_curse.description", "Target takes +10% spell damage");
        add("rune.spellbound.tanglefoot", "Tanglefoot Curse");
        add("rune.spellbound.tanglefoot.description", "Target is rooted for 3 seconds");
    }


    protected void addSkillTooltip(Holder<Skill> skill, String description) {
        add(skill.value().getDescriptionId(), description);
    }

    protected <T extends AbstractSpell> void addRiddleTooltip(Supplier<SpellType<T>> spell, String description) {
        String name = spell.get().location().getPath();
        add("dungeon_key." + name + ".riddle", description);
    }

    protected String checkReplace(ResourceLocation location) {
        return Arrays.stream(location.getPath().split("_"))
                .map(this::checkReplace)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" "))
                .trim();
    }

    protected String checkReplace(DeferredHolder<?, ?> holder) {
        return checkReplace(holder.getId());
    }

    protected String checkReplace(String string) {
        return REPLACE_LIST.containsKey(string) ? REPLACE_LIST.get(string) : StringUtils.capitalize(string);
    }

}
