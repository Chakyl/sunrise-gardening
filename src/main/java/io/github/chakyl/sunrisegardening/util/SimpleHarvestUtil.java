package io.github.chakyl.sunrisegardening.util;

import io.github.chakyl.sunrisegardening.dataattachments.DayData;
import io.github.chakyl.sunrisegardening.registry.DataMapRegistry;
import io.github.chakyl.sunrisegardening.registry.SunriseTags;
import net.mehvahdjukaar.supplementaries.common.block.blocks.FlaxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import static io.github.chakyl.sunrisegardening.util.CropHandlerUtils.*;
import static io.github.chakyl.sunrisegardening.util.DayDataUtils.*;

public class SimpleHarvestUtil {
    // Used by various mixins to handle single harvest/regrowable crops
    public static BlockState handleCropHarvest(Level level, BlockPos pos, BlockState blockState) {
        if (level.isClientSide) return blockState;
        if (blockState.is(SunriseTags.SINGLE_HARVEST_CROP)) {
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            return Blocks.AIR.defaultBlockState();
        }
        Integer age = blockState.getBlockHolder().getData(DataMapRegistry.MULTI_HARVEST_CROPS);
        if (age == null) return blockState;
        if (blockState.getBlock() instanceof CropBlock cropBlock) {
            IntegerProperty ageProperty = null;

            for (Property<?> prop : blockState.getProperties()) {
                if (prop instanceof IntegerProperty intProp && prop.getName().equals("age")) {
                    ageProperty = intProp;
                    break;
                }
            }
            BlockPos soilPos = getSoilPos(level, pos);
            if (soilPos == null) return blockState;
            DayData dayData = getDayData((ServerLevel) level, soilPos);
            if (dayData == null) return blockState;
            dayData.totalDaysGrown = age;
            int calculatedAge = getCalculatedAge(dayData, getMaxAgeFromAnyCrop(blockState), getTotalGrowTime(blockState, level.getBlockState(soilPos)));
            if (ageProperty != null) {
                int resolvedAge = Math.min(calculatedAge, cropBlock.getMaxAge());
                if (cropBlock instanceof FlaxBlock flaxBlock)  {
                    flaxBlock.growCropBy(level, pos, blockState, resolvedAge);
                }
                return blockState.setValue(ageProperty, resolvedAge);
            }
        }
        return blockState;
    }
}
