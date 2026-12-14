package com.ombremoon.spellbound.common.magic.api.events;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

public class SwingEvent extends SpellEvent {
    private final Player player;

    public SwingEvent(Player player, Event event) {
        super(player, event);
        this.player = player;
    }

    public Player getPlayer() {
        return this.player;
    }
}
