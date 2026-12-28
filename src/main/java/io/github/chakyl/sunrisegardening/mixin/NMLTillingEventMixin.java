package io.github.chakyl.sunrisegardening.mixin;


import com.farcr.nomansland.common.event.PathMakingEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.chakyl.sunrisegardening.registry.SunriseRegistry;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PathMakingEvents.class)
public class NMLTillingEventMixin {

    @ModifyExpressionValue(method = "onRightClickBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState fixNoMansLandFarmlandTilling(BlockState blockState) {
        if (blockState == Blocks.FARMLAND.defaultBlockState()) return SunriseRegistry.BlockRegistry.TILLED_SOIL.get().defaultBlockState();
        return blockState;
    }
}