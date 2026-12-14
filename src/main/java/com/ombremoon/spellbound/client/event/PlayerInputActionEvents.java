package com.ombremoon.spellbound.client.event;

import com.ombremoon.spellbound.client.KeyBinds;
import com.ombremoon.spellbound.common.magic.EffectManager;
import com.ombremoon.spellbound.common.magic.SpellContext;
import com.ombremoon.spellbound.common.magic.SpellHandler;
import com.ombremoon.spellbound.common.magic.api.AbstractSpell;
import com.ombremoon.spellbound.common.magic.api.ChargeableSpell;
import com.ombremoon.spellbound.common.magic.api.SpellType;
import com.ombremoon.spellbound.common.magic.api.combat.AnimationRule;
import com.ombremoon.spellbound.common.magic.api.combat.PlayerAnimData;
import com.ombremoon.spellbound.common.magic.api.combat.PlayerAttackController;
import com.ombremoon.spellbound.main.Constants;
import com.ombremoon.spellbound.networking.PayloadHandler;
import com.ombremoon.spellbound.util.SpellUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class PlayerInputActionEvents {
    private static boolean wasCastKeyPressed = false;

    @SubscribeEvent
    public static void onSpellMode(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isCanceled()) return;

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            if (EffectManager.isStunned(player)) {
                event.setSwingHand(false);
                event.setCanceled(true);
                return;
            }

            var handler = SpellUtil.getSpellHandler(player);
            var spellType = handler.getSelectedSpell();

            if (spellType == null) return;

            if (handler.inCastMode() && KeyBinds.getSpellCastMapping().isDown()) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }
    }

    public static void handleSpellboundKeybinds(Minecraft minecraft, Player player) {
        var handler = SpellUtil.getSpellHandler(player);
        if (handler.inCastMode()) {
            while (minecraft.options.keyAttack.consumeClick()) {
                PlayerAttackController controller = handler.getAttackController();
                if (controller.canExecuteAttack()) {
                    PayloadHandler.playerAttack();
                    player.swing(InteractionHand.MAIN_HAND);
                    player.resetAttackStrengthTicker();
                    //lock hotkeys
                }
            }
        }
    }

    public static void handleClientActionPostTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof AbstractClientPlayer player)) return;

        var handler = SpellUtil.getSpellHandler(player);
        SpellType<?> spellType = handler.getSelectedSpell();
        if (spellType == null) return;

        AbstractSpell spell = handler.getCurrentlyCastSpell();
        if (spell != null) {
            if (handler.castTick > 0 && (!SpellUtil.canCastSpell(player, spell) || !isAbleToSpellCast())) {
                spell.resetCast(handler, spell.getCastContext());
                return;
            }

            if (!handler.inCastMode()) {
                    if (handler.castTick > 0 && handler.getCurrentlyCastSpell() != null) {
                        spell.resetCast(handler, spell.getCastContext());
                    }
                    return;
            }

            boolean isCastKeyPressed = KeyBinds.getSpellCastMapping().isDown();
            boolean castKeyJustPressed = isCastKeyPressed && !wasCastKeyPressed/* && !isPlayingCastingAnimation(player, handler)*/;

            if (castKeyJustPressed) {
                if (canChargeSpell(spell)) {
                    if (handler.isChargingOrChannelling()) {
                        stopChargeOrChannel(player, handler, spell, true);
                    } else if (canCast(handler) && handler.castTick == 0) {
                        startCasting(handler, spell);
                        handler.setChargingOrChannelling(true);
                        PayloadHandler.setChargeOrChannel(true);
                    }
                } else if (handler.isChargingOrChannelling()) {
                    stopChargeOrChannel(player, handler, spell, false);
                } else if (canCast(handler) && handler.castTick == 0) {
                    startCasting(handler, spell);
                }
            }

            if (handler.castTick > 0) {
                int castTime = spell.getCastTime();
                if (spell instanceof ChargeableSpell chargeable && handler.isChargingOrChannelling()) {
                    int maxCharges = chargeable.maxCharges(spell.getCurrentContext());
                    int ticksPerCharge = Math.max(1, castTime / maxCharges);
                    if (handler.castTick % ticksPerCharge == 0 && spell.getCharges() < maxCharges) {
                        spell.incrementCharges();
                        player.displayClientMessage(Component.literal("Charges: " + spell.getCharges() + "/" + maxCharges), true);
                    }

                    if (spell.getCharges() >= maxCharges) {
                        stopChargeOrChannel(player, handler, spell, true);
                    } else {
                        handler.castTick++;
                        spell.onClientCastTick(spell.getCurrentContext());
                    }
                } else if (!handler.isChargingOrChannelling()) {
                    if (handler.castTick >= castTime) {
                        castSpell(player, spell);
                        handler.castTick = 0;
                    } else {
                        handler.castTick++;
                    }
                }
            }

            wasCastKeyPressed = isCastKeyPressed;
        } else {
            handler.setCurrentlyCastingSpell(null);
            spell = spellType.createSpellWithData(player);
            handler.setCurrentlyCastingSpell(spell);
            createContext(spell);
        }
    }

    public static SpellContext createContext(AbstractSpell spell) {
        SpellContext prevContext = spell.getContext();
        SpellContext context = new SpellContext(spell.spellType(), prevContext.getCaster(), prevContext.isRecast());

        spell.setCastContext(context);
        PayloadHandler.setCastingSpell(spell.spellType(), context);
        return context;
    }

    private static boolean canChargeSpell(AbstractSpell spell) {
        SpellContext context = spell.getCurrentContext();
        return spell instanceof ChargeableSpell chargeable && chargeable.canCharge(context) && chargeable.maxCharges(context) > 0;
    }

    private static boolean canCast(SpellHandler handler) {
        PlayerAnimData animData = handler.getAnimData();
        return animData.checkAnimationRule(AnimationRule.SPELL_CAST)/* && animData.checkAnimationRule(AnimationRule.CAN_PERFORM_ACTION)*/;
    }

    private static void startCasting(SpellHandler handler, AbstractSpell spell) {
        SpellContext spellContext = createContext(spell);
        spell.onCastStart(spellContext);
        PayloadHandler.castStart();
        handler.castTick = 1;
        spell.resetCharges();
    }

    private static void stopChargeOrChannel(Player player, SpellHandler handler, AbstractSpell spell, boolean castSpell) {
        handler.setChargingOrChannelling(false);
        PayloadHandler.setChargeOrChannel(false);
        handler.castTick = 0;
        if (castSpell) {
            castSpell(player, spell);
            spell.resetCharges();
        } else {
            PayloadHandler.stopChannel(spell.spellType());
        }
    }

    private static boolean isAbleToSpellCast() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null) return false;
        if (minecraft.screen != null) return false;
        if (!minecraft.mouseHandler.isMouseGrabbed()) return false;
        if (EffectManager.isSilenced(minecraft.player)) return false;
        return minecraft.isWindowActive();
    }

    public static void castSpell(Player player, AbstractSpell spell) {
        if (player.isSpectator()) return;

        CompoundTag tag = new CompoundTag();
        tag.putInt("Charges", spell.getCharges());
        spell.initializeFromClient(spell.getCastContext(), tag);
        PayloadHandler.castSpell(tag);
    }
}
