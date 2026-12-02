package com.zanpro.verticalstairsandslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VerticalStairsBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<VerticalStairSide> SIDE = EnumProperty.create("side", VerticalStairSide.class);
    public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    // These are normal vanilla-stair cuboids for a north-facing bottom stair.
    // The code below rotates that vanilla shape 90 degrees onto its side, so
    // corner stairs behave like regular stairs instead of becoming full-height
    // quarter columns.
    private static final Cuboid VANILLA_BASE = new Cuboid(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    private static final Cuboid VANILLA_NORTH_WEST = new Cuboid(0.0, 8.0, 0.0, 8.0, 16.0, 8.0);
    private static final Cuboid VANILLA_NORTH_EAST = new Cuboid(8.0, 8.0, 0.0, 16.0, 16.0, 8.0);
    private static final Cuboid VANILLA_SOUTH_WEST = new Cuboid(0.0, 8.0, 8.0, 8.0, 16.0, 16.0);
    private static final Cuboid VANILLA_SOUTH_EAST = new Cuboid(8.0, 8.0, 8.0, 16.0, 16.0, 16.0);

    public VerticalStairsBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(SIDE, VerticalStairSide.LEFT)
                .setValue(SHAPE, StairsShape.STRAIGHT)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();

        Direction facing = clickedFace.getAxis().isHorizontal()
                ? clickedFace.getOpposite()
                : context.getHorizontalDirection();

        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());

        BlockState state = this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(SIDE, getPlacementSide(context, facing))
                .setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);

        return state.setValue(SHAPE, getStairShape(state, context.getLevel(), context.getClickedPos()));
    }

    private static VerticalStairSide getPlacementSide(BlockPlaceContext context, Direction facing) {
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation();

        double dx = hit.x - pos.getX() - 0.5;
        double dz = hit.z - pos.getZ() - 0.5;

        Direction right = facing.getClockWise();
        double dot = dx * right.getStepX() + dz * right.getStepZ();

        return dot >= 0.0 ? VerticalStairSide.RIGHT : VerticalStairSide.LEFT;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING), state.getValue(SIDE), state.getValue(SHAPE));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING), state.getValue(SIDE), state.getValue(SHAPE));
    }

    private static VoxelShape shapeFor(Direction facing, VerticalStairSide side, StairsShape shape) {
        VoxelShape result = Shapes.empty();

        for (Cuboid vanillaBox : vanillaBoxesFor(shape)) {
            Cuboid verticalBox = rotateVanillaBoxOntoSide(vanillaBox, side);
            Cuboid finalBox = rotateNorthBoxToFacing(verticalBox, facing);
            result = Shapes.or(result, Block.box(
                    finalBox.minX, finalBox.minY, finalBox.minZ,
                    finalBox.maxX, finalBox.maxY, finalBox.maxZ
            ));
        }

        return result;
    }

    private static Cuboid[] vanillaBoxesFor(StairsShape shape) {
        return switch (shape) {
            case OUTER_LEFT -> new Cuboid[] {
                    VANILLA_BASE,
                    VANILLA_NORTH_WEST
            };
            case OUTER_RIGHT -> new Cuboid[] {
                    VANILLA_BASE,
                    VANILLA_NORTH_EAST
            };
            case INNER_LEFT -> new Cuboid[] {
                    VANILLA_BASE,
                    VANILLA_NORTH_WEST,
                    VANILLA_NORTH_EAST,
                    VANILLA_SOUTH_WEST
            };
            case INNER_RIGHT -> new Cuboid[] {
                    VANILLA_BASE,
                    VANILLA_NORTH_WEST,
                    VANILLA_NORTH_EAST,
                    VANILLA_SOUTH_EAST
            };
            default -> new Cuboid[] {
                    VANILLA_BASE,
                    VANILLA_NORTH_WEST,
                    VANILLA_NORTH_EAST
            };
        };
    }

    private static Cuboid rotateVanillaBoxOntoSide(Cuboid box, VerticalStairSide side) {
        if (side == VerticalStairSide.LEFT) {
            return new Cuboid(
                    box.minY,
                    box.minX,
                    box.minZ,
                    box.maxY,
                    box.maxX,
                    box.maxZ
            );
        }

        return new Cuboid(
                16.0 - box.maxY,
                box.minX,
                box.minZ,
                16.0 - box.minY,
                box.maxX,
                box.maxZ
        );
    }

    private static Cuboid rotateNorthBoxToFacing(Cuboid box, Direction facing) {
        return switch (facing) {
            case EAST -> new Cuboid(
                    16.0 - box.maxZ,
                    box.minY,
                    box.minX,
                    16.0 - box.minZ,
                    box.maxY,
                    box.maxX
            );
            case SOUTH -> new Cuboid(
                    16.0 - box.maxX,
                    box.minY,
                    16.0 - box.maxZ,
                    16.0 - box.minX,
                    box.maxY,
                    16.0 - box.minZ
            );
            case WEST -> new Cuboid(
                    box.minZ,
                    box.minY,
                    16.0 - box.maxX,
                    box.maxZ,
                    box.maxY,
                    16.0 - box.minX
            );
            default -> box;
        };
    }

    @Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            scheduledTickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return state.setValue(SHAPE, getStairShape(state, level, pos));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    private static StairsShape getStairShape(BlockState state, BlockGetter level, BlockPos pos) {
        StairsShape mixedShape = StairConnections.getMixedShape(state, level, pos);
        if (mixedShape != StairsShape.STRAIGHT) {
            return mixedShape;
        }

        Direction facing = state.getValue(FACING);

        BlockState frontState = level.getBlockState(pos.relative(facing));
        if (isVerticalStairs(frontState) && hasSameSide(state, frontState)) {
            Direction frontFacing = frontState.getValue(FACING);
            if (frontFacing.getAxis() != facing.getAxis() && canTakeShape(state, level, pos, frontFacing.getOpposite())) {
                return frontFacing == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            }
        }

        BlockState backState = level.getBlockState(pos.relative(facing.getOpposite()));
        if (isVerticalStairs(backState) && hasSameSide(state, backState)) {
            Direction backFacing = backState.getValue(FACING);
            if (backFacing.getAxis() != facing.getAxis() && canTakeShape(state, level, pos, backFacing)) {
                return backFacing == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
            }
        }

        return StairsShape.STRAIGHT;
    }

    private static boolean canTakeShape(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        BlockState otherState = level.getBlockState(pos.relative(direction));
        return !isVerticalStairs(otherState)
                || otherState.getValue(FACING) != state.getValue(FACING)
                || !hasSameSide(state, otherState);
    }

    private static boolean isVerticalStairs(BlockState state) {
        return state.getBlock() instanceof VerticalStairsBlock;
    }

    private static boolean hasSameSide(BlockState first, BlockState second) {
        return first.getValue(SIDE) == second.getValue(SIDE);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = state.getValue(FACING);
        Rotation rotation = mirror.getRotation(facing);

        BlockState mirrored = state.rotate(rotation);

        if (rotation != Rotation.NONE) {
            mirrored = mirrored.setValue(SIDE, state.getValue(SIDE).opposite());

            StairsShape shape = state.getValue(SHAPE);
            if (shape == StairsShape.INNER_LEFT) {
                mirrored = mirrored.setValue(SHAPE, StairsShape.INNER_RIGHT);
            } else if (shape == StairsShape.INNER_RIGHT) {
                mirrored = mirrored.setValue(SHAPE, StairsShape.INNER_LEFT);
            } else if (shape == StairsShape.OUTER_LEFT) {
                mirrored = mirrored.setValue(SHAPE, StairsShape.OUTER_RIGHT);
            } else if (shape == StairsShape.OUTER_RIGHT) {
                mirrored = mirrored.setValue(SHAPE, StairsShape.OUTER_LEFT);
            }
        }

        return mirrored;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, SHAPE, WATERLOGGED);
    }

    private static final class Cuboid {
        private final double minX;
        private final double minY;
        private final double minZ;
        private final double maxX;
        private final double maxY;
        private final double maxZ;

        private Cuboid(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }
    }
}
