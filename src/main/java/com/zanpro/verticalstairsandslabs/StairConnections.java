package com.zanpro.verticalstairsandslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** Connects horizontal and vertical stairs using their actual occupied halves. */
public final class StairConnections {
    private StairConnections() {}

    public static StairsShape getMixedShape(BlockState state, BlockGetter level, BlockPos pos) {
        Frame frame = frame(state);
        if (frame == null) {
            return StairsShape.STRAIGHT;
        }

        // Vanilla's front/back corner rules, expressed in the stair's own plane.
        // A horizontal stair can supply the up/down turn of a vertical stair.
        Direction turn = mixedTurn(state, level.getBlockState(pos.relative(frame.facing)), frame.base, frame);
        if (turn != null && canTurn(frame, level, pos, turn.getOpposite())) {
            return turn == frame.left ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        turn = mixedTurn(state, level.getBlockState(pos.relative(frame.facing.getOpposite())), frame.base, frame);
        if (turn != null && canTurn(frame, level, pos, turn)) {
            return turn == frame.left ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }

        // The straight shape is the union of two half blocks. An inner corner
        // can also continue the facing half while turning the base half. This
        // is the wall-to-floor / wall-to-ceiling join: beside a vertical stair,
        // or above/below a normal stair. No facing or half is changed.
        turn = mixedTurn(state, level.getBlockState(pos.relative(frame.base.getOpposite())), frame.facing, frame);
        if (turn != null && canTurn(frame, level, pos, turn)) {
            return turn == frame.left ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    private static Direction mixedTurn(BlockState state, BlockState neighbor, Direction shared, Frame current) {
        if ((state.getBlock() instanceof VerticalStairsBlock) == (neighbor.getBlock() instanceof VerticalStairsBlock)) {
            return null;
        }
        Frame other = frame(neighbor);
        if (other == null) {
            return null;
        }
        Direction turn = other.base == shared ? other.facing : other.facing == shared ? other.base : null;
        return turn == current.left || turn == current.left.getOpposite() ? turn : null;
    }

    private static boolean canTurn(Frame current, BlockGetter level, BlockPos pos, Direction direction) {
        Frame other = frame(level.getBlockState(pos.relative(direction)));
        // Continue a straight run instead of cutting into it, just like vanilla.
        return other == null || !((other.base == current.base && other.facing == current.facing)
                || (other.base == current.facing && other.facing == current.base));
    }

    private static Frame frame(BlockState state) {
        if (state.getBlock() instanceof VerticalStairsBlock) {
            Direction facing = state.getValue(VerticalStairsBlock.FACING);
            Direction base = state.getValue(VerticalStairsBlock.SIDE) == VerticalStairSide.LEFT
                    ? facing.getCounterClockWise() : facing.getClockWise();
            // Existing vertical corner models rotate vanilla's left to DOWN
            // and right to UP, for BOTH left/right base placements.
            return new Frame(base, facing, Direction.DOWN);
        }
        if (state.getBlock() instanceof StairBlock) {
            Direction facing = state.getValue(StairBlock.FACING);
            return new Frame(state.getValue(StairBlock.HALF) == Half.BOTTOM ? Direction.DOWN : Direction.UP,
                    facing, facing.getCounterClockWise());
        }
        return null;
    }

    private record Frame(Direction base, Direction facing, Direction left) {}
}
