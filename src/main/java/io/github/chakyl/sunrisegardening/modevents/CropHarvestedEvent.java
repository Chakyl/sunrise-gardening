package io.github.chakyl.sunrisegardening.modevents;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class CropHarvestedEvent extends Event implements ICancellableEvent {
    private final Player player;
    private final int growTime;

    public CropHarvestedEvent(Player player, int growTime) {
        this.player = player;
        this.growTime = growTime;
    }

    public Player getPlayer() {
        return player;
    }

    public int getGrowTime() {
        return growTime;
    }
}