package com.zanpro.verticalstairsandslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;

public final class StairConnections {
    private StairConnections() {
    }

    public static StairsShape getMixedShape(BlockState state, BlockGetter level, BlockPos pos) {
        StairConnections.Frame frame = frame(state);
        if (frame == null) {
            return StairsShape.STRAIGHT;
        } else {
            Direction turn = mixedTurn(state, level.getBlockState(pos.relative(frame.facing)), frame.base, frame);
            if (turn != null && canTurn(frame, level, pos, turn.getOpposite())) {
                return turn == frame.left ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            } else {
                turn = mixedTurn(state, level.getBlockState(pos.relative(frame.facing.getOpposite())), frame.base, frame);
                if (turn != null && canTurn(frame, level, pos, turn)) {
                    return turn == frame.left ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
                } else {
                    turn = mixedTurn(state, level.getBlockState(pos.relative(frame.base.getOpposite())), frame.facing, frame);
                    if (turn != null && canTurn(frame, level, pos, turn)) {
                        return turn == frame.left ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
                    } else {
                        return StairsShape.STRAIGHT;
                    }
                }
            }
        }
    }

    private static Direction mixedTurn(BlockState state, BlockState neighbor, Direction shared, StairConnections.Frame current) {
        if (state.getBlock() instanceof VerticalStairsBlock == (neighbor.getBlock() instanceof VerticalStairsBlock)) {
            return null;
        } else {
            StairConnections.Frame other = frame(neighbor);
            if (other == null) {
                return null;
            } else {
                Direction turn = other.base == shared ? other.facing : (other.facing == shared ? other.base : null);
                return turn != current.left && turn != current.left.getOpposite() ? null : turn;
            }
        }
    }

    private static boolean canTurn(StairConnections.Frame current, BlockGetter level, BlockPos pos, Direction direction) {
        StairConnections.Frame other = frame(level.getBlockState(pos.relative(direction)));
        return other == null
            || (other.base != current.base || other.facing != current.facing) && (other.base != current.facing || other.facing != current.base);
    }

    private static StairConnections.Frame frame(BlockState state) {
        if (state.getBlock() instanceof VerticalStairsBlock) {
            Direction facing = (Direction)state.getValue(VerticalStairsBlock.FACING);
            Direction base = state.getValue(VerticalStairsBlock.SIDE) == VerticalStairSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
            return new StairConnections.Frame(base, facing, Direction.DOWN);
        } else if (state.getBlock() instanceof StairBlock) {
            Direction facing = (Direction)state.getValue(StairBlock.FACING);
            return new StairConnections.Frame(
                state.getValue(StairBlock.HALF) == Half.BOTTOM ? Direction.DOWN : Direction.UP, facing, facing.getCounterClockWise()
            );
        } else {
            return null;
        }
    }

    private record Frame(Direction base, Direction facing, Direction left) {
    }
}
