package com.ombremoon.spellbound.common.events.custom;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class PlayerSwingEvent extends PlayerEvent {
    public PlayerSwingEvent(Player player) {
        super(player);
    }
}
