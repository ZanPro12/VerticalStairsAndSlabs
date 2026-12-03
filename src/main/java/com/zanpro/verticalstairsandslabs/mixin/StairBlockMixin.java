package com.zanpro.verticalstairsandslabs.mixin;

import com.zanpro.verticalstairsandslabs.StairConnections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({StairBlock.class})
public abstract class StairBlockMixin {
    @Shadow
    private static StairsShape getStairsShape(BlockState state, BlockGetter level, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(
        method = {"getStairsShape"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void verticalstairsandslabs$connectVerticalStairs(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<StairsShape> cir) {
        if (cir.getReturnValue() == StairsShape.STRAIGHT) {
            cir.setReturnValue(StairConnections.getMixedShape(state, level, pos));
        }
    }

    @Inject(
        method = {"updateShape"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void verticalstairsandslabs$updateVerticalNeighbors(
        BlockState state,
        LevelReader level,
        ScheduledTickAccess ticks,
        BlockPos pos,
        Direction direction,
        BlockPos neighborPos,
        BlockState neighborState,
        RandomSource random,
        CallbackInfoReturnable<BlockState> cir
    ) {
        if (direction.getAxis() == Axis.Y) {
            BlockState result = (BlockState)cir.getReturnValue();
            cir.setReturnValue((BlockState)result.setValue(StairBlock.SHAPE, getStairsShape(result, level, pos)));
        }
    }
}
