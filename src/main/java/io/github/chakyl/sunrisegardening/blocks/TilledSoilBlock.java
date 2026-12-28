package io.github.chakyl.sunrisegardening.blocks;

import cool.bot.botslib.util.RNG;
import cool.bot.botslib.util.Util;
import io.github.chakyl.sunrisegardening.SunriseGardening;
import io.github.chakyl.sunrisegardening.dataattachments.DayData;
import io.github.chakyl.sunrisegardening.registry.SunriseRegistry;
import io.github.chakyl.sunrisegardening.registry.SunriseTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.Nullable;

import static io.github.chakyl.sunrisegardening.blocks.GardenPotBlock.DELUXE;
import static io.github.chakyl.sunrisegardening.util.CropHandlerUtils.isNearSprinkler;
import static io.github.chakyl.sunrisegardening.util.CropHandlerUtils.processDailyLogic;
import static io.github.chakyl.sunrisegardening.util.DayDataUtils.*;

public class TilledSoilBlock extends FarmBlock {
    // TODO: config value
    public static final int DAY_TICKS = 24000;

    public TilledSoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LevelChunk chunk = level.getChunkAt(pos);
        BlockPos abovePos = pos.above();

        if (level.isRainingAt(abovePos) && SunriseGardening.CONFIG.rainWatering.get()) Util.setMoist(level, pos);
        else if (level.getFluidState(abovePos).getType() == Fluids.WATER) Util.setMoist(level, pos);

        long currentDay = getCurrentDay(level);
        DayData dayData = getOrCreateDayData(level, pos);
        long daysPassed = Math.max(0, currentDay - dayData.dayLastGrown);

        if (compareDay(currentDay, dayData.dayLastGrown, 1)) {
            boolean nearSprinkler = SunriseGardening.CONFIG.checkSprinklers.get() && isNearSprinkler(level, pos);
            BlockState crop = level.getBlockState(abovePos);
            boolean becameDirt = false;
            if (!nearSprinkler && !Util.isMoistWaterable(level, pos)) {
                if ((crop.is(Blocks.AIR) || !crop.is(SunriseTags.SUNRISE_CROP)) && RNG.mc_ihundo(random, SunriseGardening.CONFIG.dailyCroplessDecayChance.get())) {
                    becameDirt = true;
                } else if (RNG.mc_ihundo(random, SunriseGardening.CONFIG.dailyCropDecayChance.get())) {
                    becameDirt = true;
                }
            } else {
                if (!(crop.getBlock() instanceof AirBlock)) {
                    processDailyLogic(level, pos, state, daysPassed, dayData);
                }
            }
            if (becameDirt) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3);
            else handleFarmlandDrying(state, level, pos, random, nearSprinkler, crop);
            dayData.dayLastGrown = currentDay;

            chunk.setUnsaved(true);
        }


        scheduleNextTick(level, pos);
    }

    private static void handleFarmlandDrying(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, boolean hasSprinkler, BlockState crop) {
        boolean hydrated = hasSprinkler;
        if (hydrated && Util.isDryWaterable(level, pos)) {
            Util.setMoist(level, pos);
            return;
        }
        if (RNG.mc_ihundo(random, SunriseGardening.CONFIG.dailyDryChance.get())) {
            if (!hydrated && state.is(SunriseTags.HYDRATING_FARMLAND) && crop.getBlock() instanceof CropBlock cropBlock && cropBlock.getAge(crop) < Math.floor((float) getTotalGrowTime(crop, state) / 2)) {
                hydrated = true;
            }
            if (state.is(SunriseTags.DELUXE_HYDRATING_FARMLAND)) {
                hydrated = true;
            }
            if (state.getBlock() instanceof GardenPotBlock && state.getValue(DELUXE)) {
                hydrated = true;
            }
            if (!hydrated) {
                Util.setDry(level, pos);
            }
        }
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility toolAbility, boolean simulate) {
        ItemStack itemStack = context.getItemInHand();

        if (!itemStack.canPerformAction(toolAbility)) {
            return null;
        }

        if (ItemAbilities.SHOVEL_FLATTEN.equals(toolAbility) && SunriseGardening.CONFIG.shovelReverting.getAsBoolean()) {
            return Blocks.DIRT.defaultBlockState();
        }

        return super.getToolModifiedState(state, context, toolAbility, simulate);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(state.getBlock())) {
            LevelChunk chunk = level.getChunkAt(pos);
            chunk.getData(SunriseRegistry.AttachmentRegistry.TILLED_BLOCK_CHUNK_DATA).dayDataMap.put(pos, new DayData(getCurrentDay(level), 0));
            chunk.setUnsaved(true);
            scheduleNextTick(level, pos);
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            LevelChunk chunk = level.getChunkAt(pos);
            chunk.getData(SunriseRegistry.AttachmentRegistry.TILLED_BLOCK_CHUNK_DATA).dayDataMap.remove(pos);
            chunk.setUnsaved(true);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (level.isClientSide()) return;
        syncDayData((ServerLevel) level, pos, level.getBlockState(pos.above()));

    }
    private void scheduleNextTick(Level level, BlockPos blockPos) {
        level.scheduleTick(blockPos, this, 10);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        return true;
    }
}