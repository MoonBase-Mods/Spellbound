package com.ombremoon.spellbound.networking;

import com.mojang.datafixers.util.Either;
import com.ombremoon.spellbound.client.gui.toasts.SpellboundToasts;
import com.ombremoon.spellbound.common.init.SBData;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.acquisition.guides.GuideBookManager;
import com.ombremoon.spellbound.common.magic.acquisition.transfiguration.RitualHolder;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.client.photon.converter.EffectData;
import com.ombremoon.spellbound.common.magic.api.SBAnimation;
import com.ombremoon.spellbound.common.magic.api.SpellType;
import com.ombremoon.spellbound.common.magic.api.buff.SkillBuff;
import com.ombremoon.spellbound.common.magic.familiars.FamiliarHolder;
import com.ombremoon.spellbound.common.magic.skills.Skill;
import com.ombremoon.spellbound.common.magic.skills.SkillProvider;
import com.ombremoon.spellbound.common.magic.sync.SyncedSpellData;
import com.ombremoon.spellbound.common.world.multiblock.MultiblockHolder;
import com.ombremoon.spellbound.main.Constants;
import com.ombremoon.spellbound.networking.clientbound.*;
import com.ombremoon.spellbound.networking.serverbound.*;
import com.ombremoon.spellbound.util.SpellUtil;
import com.ombremoon.spellbound.util.StructureInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class PayloadHandler {

    //Brings data about a structure to the client, if isMultiblock is true it will instead query Spellbound's multiblock registry
    public static void requestStructureData(ResourceLocation structure, boolean isMultiblock) {
        PacketDistributor.sendToServer(new RequestStructurePayload(structure, isMultiblock));
    }

    public static void sendStructureDataToClient(ServerPlayer player, StructureInfo info) {
        PacketDistributor.sendToPlayer(player, new ImportStructurePayload(info));
    }

    public static void sendGuideBooks(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, GuideBookManager.getClientboundPayload());
    }

    public static void updateRituals(ServerPlayer player, List<RitualHolder> rituals) {
        PacketDistributor.sendToPlayer(player, new UpdateRitualsPayload(rituals));
    }

    public static void equipFamiliar(FamiliarHolder<?, ?> familiar) {
        PacketDistributor.sendToServer(new EquipFamiliarPayload(familiar.getIdentifier()));
    }

    public static void rebirthFamiliar(FamiliarHolder<?,?> familiarHolder) {
        PacketDistributor.sendToServer(new RebirthFamiliarPayload(familiarHolder.getIdentifier()));
    }

    public static void syncFamiliarHandler(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncFamiliarPayload(
                player.getData(SBData.FAMILIAR_HANDLER.get())
                        .serializeNBT(player.level().registryAccess())
        ));
    }

    public static void sendPathLevelUp(ServerPlayer player, int level, SpellboundToasts toast) {
        PacketDistributor.sendToPlayer(player, new PathLevelUpToastPayload(level, toast));
    }

    public static void sendSpellLevelUp(ServerPlayer player, int level, SpellboundToasts toast, SpellType<?> spellType) {
        PacketDistributor.sendToPlayer(player, new SpellLevelUpToastPayload(level, toast, spellType));
    }

    public static void switchMode() {
        PacketDistributor.sendToServer(new SwitchModePayload());
    }

    public static void setSpell(SpellType<?> spellType) {
        PacketDistributor.sendToServer(new SetSpellPayload(spellType));
    }

    public static void equipSpell(SpellType<?> spellType, boolean equip) {
        PacketDistributor.sendToServer(new EquipSpellPayload(spellType, equip));
    }

    public static void castSpell(CompoundTag tag) {
        PacketDistributor.sendToServer(new CastSpellPayload(tag));
    }

    public static void setCastingSpell(SpellType<?> spellType, SpellContext context) {
        PacketDistributor.sendToServer(new SetCastingSpellPayload(spellType, context.isRecast()));
    }

    public static void castStart() {
        PacketDistributor.sendToServer(new CastStartPayload());
    }

    public static void castReset(SpellType<?> spellType, boolean recast) {
        PacketDistributor.sendToServer(new CastResetPayload(spellType, recast));
    }

    public static void stopChannel(SpellType<?> spellType) {
        PacketDistributor.sendToServer(new StopChanneledSpellPayload(spellType));
    }

    public static void updateChoice(SpellType<?> spellType, SkillProvider skill) {
        PacketDistributor.sendToServer(new UpdateChoicePayload(spellType, skill));
    }

    public static void setChargeOrChannel(boolean isChargingOrChanneling) {
        PacketDistributor.sendToServer(new ChargeOrChannelPayload(isChargingOrChanneling));
    }

    public static void unlockSkill(Skill skill) {
        PacketDistributor.sendToServer(new UnlockSkillPayload(skill));
    }

    public static void setBrokerTrades(int containerId, int merchantId, boolean isRiddle) {
        PacketDistributor.sendToServer(new SetBrokerTradesPayload(merchantId, containerId, isRiddle));
    }

    public static void updateMovement(float forwardImpulse, float leftImpulse) {
        PacketDistributor.sendToServer(new PlayerMovementPayload(PlayerMovementPayload.Movement.MOVE, forwardImpulse, leftImpulse, 0));
    }

    public static void updateRotation(float yRot) {
        PacketDistributor.sendToServer(new PlayerMovementPayload(PlayerMovementPayload.Movement.ROTATE, 0, 0, yRot));
    }

    public static void playerAttack() {
        PacketDistributor.sendToServer(new PlayerAttackPayload());
    }

    public static void resetAnimData() {
        PacketDistributor.sendToServer(new ResetAnimDataPayload());
    }

    public static void updateCastMode(Player player, boolean castMode) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new UpdateCastModePayload(player.getId(), castMode));
    }

    public static void handleAnimation(Player player, SBAnimation animation, float animationSpeed, boolean stopAnimation) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HandleAnimationPayload(player.getUUID().toString(), animation, animationSpeed, stopAnimation));
    }

    /*public static void clientCastSpell(LivingEntity entity, SpellType<?> spellInstance, int castId, CompoundTag initTag, @Nullable CompoundTag spellData) {
        if (entity instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new ClientCastSpellPayload(entity.getId(), spellInstance, castId, initTag, spellData));
        } else {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new ClientCastSpellPayload(entity.getId(), spellInstance, castId, initTag, spellData));
        }
    }*/

    public static void clientCastSpell(LivingEntity entity, SpellType<?> spellType, int castId, CompoundTag initTag, @Nullable CompoundTag spellData) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new ClientCastSpellPayload(entity.getId(), spellType, castId, initTag, spellData));
    }

    public static void updateSpells(LivingEntity entity, CompoundTag spells) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, new UpdateSpellsPayload(entity.getId(), spells));
    }

    //Does this need to go to everyone?
    public static void setSpellTicks(LivingEntity entity, SpellType<?> spellType, int castId, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new UpdateSpellTicksPayload(entity.getId(), spellType, castId, ticks));
    }

    public static void updateSkillBuff(ServerPlayer player, SkillBuff<?> skillBuff, int duration, boolean removeBuff) {
        PacketDistributor.sendToPlayer(player, new UpdateSkillBuffPayload(player.getId(), skillBuff, duration, removeBuff));
    }

    public static void updateCooldowns(ServerPlayer player, SkillProvider skill, int duration) {
        PacketDistributor.sendToPlayer(player, new UpdateCooldownsPayload(player.getId(), skill, duration));
    }

    public static void setChargeOrChannel(Player player, boolean isChargingOrChanneling) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new ChargeOrChannelPayload(isChargingOrChanneling));
    }

    //Does this need to go to everyone?
    public static void endSpell(LivingEntity entity, SpellType<?> spellType, int castId) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new EndSpellPayload(entity.getId(), spellType, castId));
    }

    public static void syncHandlerToClient(Player player) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncSpellHandlerPayload(SpellUtil.getSpellHandler(player).serializeNBT(player.level().registryAccess())));
    }

    public static void syncSkillsToClient(Player player) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncSkillPayload(SpellUtil.getSkills(player).serializeNBT(player.level().registryAccess())));
    }

    public static void syncEffectsToClient(Player player) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncEffectsPayload(SpellUtil.getSpellEffects(player).serializeNBT(player.level().registryAccess())));
    }

    public static void setSpellData(LivingEntity entity, SpellType<?> spellType, int id, List<SyncedSpellData.DataValue<?>> packedItems) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new SetSpellDataPayload(entity.getId(), spellType, id, packedItems));
    }

    public static void updateTree(Player player, boolean reset, List<Skill> added, Set<ResourceLocation> removed) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new UpdateTreePayload(reset, added, removed));
    }

    public static void setRotation(Entity entity, float xRot, float yRot) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new SetRotationPayload(entity.getId(), xRot, yRot));
    }

    public static void createParticles(LivingEntity entity, ParticleOptions particle, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new CreateParticlesPayload(particle, x, y, z, xSpeed, ySpeed, zSpeed));
    }

    public static void triggerSpellFx(Entity entity, AbstractSpell spell, EffectData builder) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new TriggerSpellFXPayload(entity.getId(), spell.spellType(), spell.getId(), Either.left(builder)));
    }

    public static void removeSpellFX(LivingEntity entity, AbstractSpell spell, ResourceLocation effect) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new TriggerSpellFXPayload(entity.getId(), spell.spellType(), spell.getId(), Either.right(effect)));
    }

    public static void triggerEntityFx(Entity entity, EffectData builder) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new TriggerEntityFXPayload(entity.getId(), Either.left(builder)));
    }

    public static void removeEntityFX(Entity entity, ResourceLocation effect) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new TriggerEntityFXPayload(entity.getId(), Either.right(effect)));
    }

    public static void triggerBlockFx(ServerLevel level, BlockPos pos, EffectData builder) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(pos), new TriggerBlockFXPayload(pos, Either.left(builder)));
    }

    public static void removeBlockFX(ServerLevel level, BlockPos pos, ResourceLocation effect) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(pos), new TriggerBlockFXPayload(pos, Either.right(effect)));
    }

    public static void updateAbilities(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new UpdateAbilitiesPayload());
    }

    public static void updateGlowEffect(Player player, int entityId, boolean remove) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new UpdateGlowPayload(entityId, remove));
    }

    public static void updateInvisibilityEffect(Player player, int entityId, @Nullable MobEffectInstance effect) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, new UpdateInvisibilityPayload(entityId, Optional.ofNullable(effect)));
    }

    public static void updateDimensions(MinecraftServer server, Set<ResourceKey<Level>> keys, boolean add) {
        sendToAll(server, new UpdateDimensionsPayload(keys, add));
    }

    public static void updateMultiblocks(MinecraftServer server, List<MultiblockHolder<?>> multiblocks) {
        sendToAll(server, new UpdateMultiblocksPayload(multiblocks));
    }

    public static void setupBrokerMenu(ServerPlayer player, int containerId, int merchantId) {
        PacketDistributor.sendToPlayer(player, new SetupBrokerMenuPayload(containerId, merchantId));
    }

    public static void sendScrapToast(ServerPlayer player, ResourceLocation scrap) {
        PacketDistributor.sendToPlayer(player, new ScrapToastPayload(scrap));
    }

    public static void sendDimensionDebug(ServerPlayer player, boolean enabled, BoundingBox bounds, BlockPos spawnPos, BlockPos origin) {
        PacketDistributor.sendToPlayer(player, new SpellDimensionDebugPayload(
                enabled,
                bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                spawnPos, origin
        ));
    }

    public static void sendDimensionDebugDisable(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SpellDimensionDebugPayload(
                false, 0, 0, 0, 0, 0, 0, BlockPos.ZERO, BlockPos.ZERO
        ));
    }

/*    public static void changeHailLevel(ServerLevel level, float hailLevel) {
        PacketDistributor.sendToPlayersInDimension(level, new ChangeHailLevelPayload(hailLevel));
    }*/

    public static <PACKET extends CustomPacketPayload> void sendToAll(MinecraftServer server, PACKET packet) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.connection.hasChannel(packet)) {
                PacketDistributor.sendToPlayer(player, packet);
            }
        }
    }

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(Constants.MOD_ID).optional();
        registrar.playToClient(
                UpdateCastModePayload.TYPE,
                UpdateCastModePayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateCastMode
        );
        registrar.playToClient(
                HandleAnimationPayload.TYPE,
                HandleAnimationPayload.STREAM_CODEC,
                ClientPayloadHandler::handleAnimation
        );
        registrar.playToClient(
                EndSpellPayload.TYPE,
                EndSpellPayload.STREAM_CODEC,
                ClientPayloadHandler::handleEndSpell
        );
        registrar.playToClient(
                ClientCastSpellPayload.TYPE,
                ClientCastSpellPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientCastSpell
        );
        registrar.playToClient(
                UpdateSpellsPayload.TYPE,
                UpdateSpellsPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateSpells
        );
        registrar.playToClient(
                UpdateSpellTicksPayload.TYPE,
                UpdateSpellTicksPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientUpdateSpellTicks
        );
        registrar.playToClient(
                UpdateSkillBuffPayload.TYPE,
                UpdateSkillBuffPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientUpdateSkillBuff
        );
        registrar.playToClient(
                UpdateCooldownsPayload.TYPE,
                UpdateCooldownsPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientUpdateCooldowns
        );
        registrar.playToClient(
                SyncSpellHandlerPayload.TYPE,
                SyncSpellHandlerPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientSpellSync
        );
        registrar.playToClient(
                SyncSkillPayload.TYPE,
                SyncSkillPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientSkillSync
        );
        registrar.playToClient(
                SyncEffectsPayload.TYPE,
                SyncEffectsPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientEffectsSync
        );
        registrar.playToClient(
                SetSpellDataPayload.TYPE,
                SetSpellDataPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientSetSpellData
        );
        registrar.playToClient(
                UpdateTreePayload.TYPE,
                UpdateTreePayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientUpdateTree
        );
        registrar.playToClient(
                SetRotationPayload.TYPE,
                SetRotationPayload.STREAM_CODEC,
                ClientPayloadHandler::handleClientSetRotation
        );
        registrar.playToClient(
                CreateParticlesPayload.TYPE,
                CreateParticlesPayload.STREAM_CODEC,
                ClientPayloadHandler::handleCreateParticles
        );
        registrar.playToClient(
                TriggerSpellFXPayload.TYPE,
                TriggerSpellFXPayload.STREAM_CODEC,
                ClientPayloadHandler::handleTriggerSpellFX
        );
        registrar.playToClient(
                TriggerEntityFXPayload.TYPE,
                TriggerEntityFXPayload.STREAM_CODEC,
                ClientPayloadHandler::handleTriggerEntityFX
        );
        registrar.playToClient(
                TriggerBlockFXPayload.TYPE,
                TriggerBlockFXPayload.STREAM_CODEC,
                ClientPayloadHandler::handleTriggerBlockFX
        );
        registrar.playToClient(
                UpdateAbilitiesPayload.TYPE,
                UpdateAbilitiesPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateAbilities
        );
        registrar.playToClient(
                UpdateGlowPayload.TYPE,
                UpdateGlowPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateGlowEffect
        );
        registrar.playToClient(
                UpdateInvisibilityPayload.TYPE,
                UpdateInvisibilityPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateInvisibility
        );
        registrar.playToClient(
                ChangeHailLevelPayload.TYPE,
                ChangeHailLevelPayload.STREAM_CODEC,
                ClientPayloadHandler::handleChangeHailLevel
        );
        registrar.playToClient(
                UpdateDimensionsPayload.TYPE,
                UpdateDimensionsPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateDimensions
        );
        registrar.playToClient(
                UpdateMultiblocksPayload.TYPE,
                UpdateMultiblocksPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateMultiblocks
        );
        registrar.playToClient(
                SetupBrokerMenuPayload.TYPE,
                SetupBrokerMenuPayload.STREAM_CODEC,
                ClientPayloadHandler::handleSetupBrokerMenu
        );

        registrar.playToServer(
                SwitchModePayload.TYPE,
                SwitchModePayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkSwitchMode
        );
        registrar.playToServer(
                CastSpellPayload.TYPE,
                CastSpellPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkCastSpell
        );
        registrar.playToServer(
                SetSpellPayload.TYPE,
                SetSpellPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkSetSpell
        );
        registrar.playToServer(
                EquipSpellPayload.TYPE,
                EquipSpellPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkEquipSpell
        );
        registrar.playToServer(
                SetCastingSpellPayload.TYPE,
                SetCastingSpellPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkSetCastSpell
        );
        registrar.playToServer(
                CastStartPayload.TYPE,
                CastStartPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkCastStart
        );
        registrar.playToServer(
                CastResetPayload.TYPE,
                CastResetPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkCastReset
        );
        registrar.playToServer(
                StopChanneledSpellPayload.TYPE,
                StopChanneledSpellPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkStopChanneledSpell
        );
        registrar.playToServer(
                UpdateChoicePayload.TYPE,
                UpdateChoicePayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkUpdateChoice
        );
        registrar.playToServer(
                UnlockSkillPayload.TYPE,
                UnlockSkillPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkUnlockSkill
        );
        registrar.playToServer(
                SetBrokerTradesPayload.TYPE,
                SetBrokerTradesPayload.STREAM_CODEC,
                ServerPayloadHandler::handleSetBrokerTrades
        );
        registrar.playToServer(
                PlayerMovementPayload.TYPE,
                PlayerMovementPayload.STREAM_CODEC,
                ServerPayloadHandler::handleNetworkPlayerMovement
        );
        registrar.playToServer(
                PlayerAttackPayload.TYPE,
                PlayerAttackPayload.STREAM_CODEC,
                ServerPayloadHandler::handlePlayerAttack
        );
        registrar.playToServer(
                ResetAnimDataPayload.TYPE,
                ResetAnimDataPayload.STREAM_CODEC,
                ServerPayloadHandler::handleResetAnimData
        );

        registrar.playBidirectional(
                ChargeOrChannelPayload.TYPE,
                ChargeOrChannelPayload.STREAM_CODEC,
                new DirectionalPayloadHandler<>(
                        ClientPayloadHandler::handleClientChargeOrChannel,
                        ServerPayloadHandler::handleNetworkChargeOrChannel
                )
        );

        registrar.playToClient(
                ScrapToastPayload.TYPE,
                ScrapToastPayload.STREAM_CODEC,
                ClientPayloadHandler::handleScrapToasts
        );

        registrar.playToClient(
                PathLevelUpToastPayload.TYPE,
                PathLevelUpToastPayload.STREAM_CODEC,
                ClientPayloadHandler::handlePathLevelUpToast
        );

        registrar.playToClient(
                SpellLevelUpToastPayload.TYPE,
                SpellLevelUpToastPayload.STREAM_CODEC,
                ClientPayloadHandler::handleSpellLevelUpToast
        );

        registrar.playToClient(
                SendGuideBooksPayload.TYPE,
                SendGuideBooksPayload.STREAM_CODEC,
                ClientPayloadHandler::handGuideBooks
        );
        registrar.playToClient(
                UpdateRitualsPayload.TYPE,
                UpdateRitualsPayload.STREAM_CODEC,
                ClientPayloadHandler::handleUpdateRituals
        );
        registrar.playToClient(
                SpellDimensionDebugPayload.TYPE,
                SpellDimensionDebugPayload.STREAM_CODEC,
                ClientPayloadHandler::handleArenaDebug
        );

        registrar.playToClient(
                SyncFamiliarPayload.TYPE,
                SyncFamiliarPayload.STREAM_CODEC,
                SyncFamiliarPayload::handle
        );
        registrar.playToServer(
                EquipFamiliarPayload.TYPE,
                EquipFamiliarPayload.STREAM_CODEC,
                EquipFamiliarPayload::handle
        );
        registrar.playToServer(
                RebirthFamiliarPayload.TYPE,
                RebirthFamiliarPayload.STREAM_CODEC,
                RebirthFamiliarPayload::handle
        );
        registrar.playToServer(
                RequestStructurePayload.TYPE,
                RequestStructurePayload.STREAM_CODEC,
                RequestStructurePayload::handle
        );
        registrar.playToClient(
                ImportStructurePayload.TYPE,
                ImportStructurePayload.STREAM_CODEC,
                ImportStructurePayload::handle
        );
    }
}
