package io.github.chakyl.sunrisegardening.modevents;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class SoilTilledEvent extends Event implements ICancellableEvent {
    private final Player player;
    private final BlockState blockState;

    public SoilTilledEvent(Player player, BlockState blockState) {
        this.player = player;
        this.blockState = blockState;
    }

    public Player getPlayer() {
        return player;
    }

    public BlockState getBlockState() {
        return blockState;
    }
}