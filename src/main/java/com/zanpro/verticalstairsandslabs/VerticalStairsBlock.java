package com.zanpro.verticalstairsandslabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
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
    public static final BooleanProperty CORNERS = BooleanProperty.create("corners");
    private static final double CORNER_AIM_ZONE = 0.1875;
    private static final VerticalStairsBlock.Cuboid VANILLA_BASE = new VerticalStairsBlock.Cuboid(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    private static final VerticalStairsBlock.Cuboid VANILLA_NORTH_WEST = new VerticalStairsBlock.Cuboid(0.0, 8.0, 0.0, 8.0, 16.0, 8.0);
    private static final VerticalStairsBlock.Cuboid VANILLA_NORTH_EAST = new VerticalStairsBlock.Cuboid(8.0, 8.0, 0.0, 16.0, 16.0, 8.0);
    private static final VerticalStairsBlock.Cuboid VANILLA_SOUTH_WEST = new VerticalStairsBlock.Cuboid(0.0, 8.0, 8.0, 8.0, 16.0, 16.0);
    private static final VerticalStairsBlock.Cuboid VANILLA_SOUTH_EAST = new VerticalStairsBlock.Cuboid(8.0, 8.0, 8.0, 16.0, 16.0, 16.0);
    private static final Direction[] COLUMN_SEARCH_ORDER = new Direction[]{Direction.DOWN, Direction.UP};
    private static final Direction[] ROW_SEARCH_ORDER = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public VerticalStairsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(
            (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH))
                            .setValue(SIDE, VerticalStairSide.LEFT))
                        .setValue(SHAPE, StairsShape.STRAIGHT))
                    .setValue(WATERLOGGED, false))
                .setValue(CORNERS, true)
        );
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockPos pos = context.getClickedPos();
        BlockGetter level = context.getLevel();
        boolean cornerAim = isCornerAim(context);
        BlockState template = cornerAim ? null : getLineNeighbor(level, pos, clickedFace.getOpposite());
        Direction facing;
        VerticalStairSide side;
        if (template != null) {
            facing = (Direction)template.getValue(FACING);
            side = (VerticalStairSide)template.getValue(SIDE);
        } else {
            facing = clickedFace.getAxis().isHorizontal() ? clickedFace.getOpposite() : context.getHorizontalDirection();
            side = getPlacementSide(context, facing);
        }

        FluidState fluidState = context.getLevel().getFluidState(pos);
        BlockState state = (BlockState)((BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(SIDE, side))
                .setValue(CORNERS, cornerAim))
            .setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
        return (BlockState)state.setValue(SHAPE, getStairShape(state, context.getLevel(), pos));
    }

    private static boolean isCornerAim(BlockPlaceContext context) {
        Axis normal = context.getClickedFace().getAxis();
        BlockPos pos = context.getClickedPos();
        Vec3 hit = context.getClickLocation();
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        double u = normal == Axis.X ? z : x;
        double v = normal == Axis.Y ? z : y;
        return isNearEdge(u) && isNearEdge(v);
    }

    private static boolean isNearEdge(double coordinate) {
        double c = coordinate - Math.floor(coordinate);
        return c < 0.1875 || c > 0.8125;
    }

    private static BlockState getLineNeighbor(BlockGetter level, BlockPos pos, Direction towardsClicked) {
        for (Direction direction : COLUMN_SEARCH_ORDER) {
            BlockState neighbor = level.getBlockState(pos.relative(direction));
            if (neighbor.getBlock() instanceof VerticalStairsBlock) {
                return neighbor;
            }
        }

        if (towardsClicked.getAxis().isHorizontal()) {
            BlockState clickedRow = getRowNeighbor(level, pos, towardsClicked);
            if (clickedRow != null) {
                return clickedRow;
            }
        }

        for (Direction directionx : ROW_SEARCH_ORDER) {
            BlockState row = getRowNeighbor(level, pos, directionx);
            if (row != null) {
                return row;
            }
        }

        return null;
    }

    private static BlockState getRowNeighbor(BlockGetter level, BlockPos pos, Direction direction) {
        BlockState neighbor = level.getBlockState(pos.relative(direction));
        return neighbor.getBlock() instanceof VerticalStairsBlock && direction.getAxis() != ((Direction)neighbor.getValue(FACING)).getAxis() ? neighbor : null;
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
        return shapeFor((Direction)state.getValue(FACING), (VerticalStairSide)state.getValue(SIDE), (StairsShape)state.getValue(SHAPE));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor((Direction)state.getValue(FACING), (VerticalStairSide)state.getValue(SIDE), (StairsShape)state.getValue(SHAPE));
    }

    private static VoxelShape shapeFor(Direction facing, VerticalStairSide side, StairsShape shape) {
        VoxelShape result = Shapes.empty();

        for (VerticalStairsBlock.Cuboid vanillaBox : vanillaBoxesFor(shape)) {
            VerticalStairsBlock.Cuboid verticalBox = rotateVanillaBoxOntoSide(vanillaBox, side);
            VerticalStairsBlock.Cuboid finalBox = rotateNorthBoxToFacing(verticalBox, facing);
            result = Shapes.or(result, Block.box(finalBox.minX, finalBox.minY, finalBox.minZ, finalBox.maxX, finalBox.maxY, finalBox.maxZ));
        }

        return result;
    }

    private static VerticalStairsBlock.Cuboid[] vanillaBoxesFor(StairsShape shape) {
        return switch (shape) {
            case OUTER_LEFT -> new VerticalStairsBlock.Cuboid[]{VANILLA_BASE, VANILLA_NORTH_WEST};
            case OUTER_RIGHT -> new VerticalStairsBlock.Cuboid[]{VANILLA_BASE, VANILLA_NORTH_EAST};
            case INNER_LEFT -> new VerticalStairsBlock.Cuboid[]{VANILLA_BASE, VANILLA_NORTH_WEST, VANILLA_NORTH_EAST, VANILLA_SOUTH_WEST};
            case INNER_RIGHT -> new VerticalStairsBlock.Cuboid[]{VANILLA_BASE, VANILLA_NORTH_WEST, VANILLA_NORTH_EAST, VANILLA_SOUTH_EAST};
            default -> new VerticalStairsBlock.Cuboid[]{VANILLA_BASE, VANILLA_NORTH_WEST, VANILLA_NORTH_EAST};
        };
    }

    private static VerticalStairsBlock.Cuboid rotateVanillaBoxOntoSide(VerticalStairsBlock.Cuboid box, VerticalStairSide side) {
        return side == VerticalStairSide.LEFT
            ? new VerticalStairsBlock.Cuboid(box.minY, box.minX, box.minZ, box.maxY, box.maxX, box.maxZ)
            : new VerticalStairsBlock.Cuboid(16.0 - box.maxY, box.minX, box.minZ, 16.0 - box.minY, box.maxX, box.maxZ);
    }

    private static VerticalStairsBlock.Cuboid rotateNorthBoxToFacing(VerticalStairsBlock.Cuboid box, Direction facing) {
        return switch (facing) {
            case EAST -> new VerticalStairsBlock.Cuboid(16.0 - box.maxZ, box.minY, box.minX, 16.0 - box.minZ, box.maxY, box.maxX);
            case SOUTH -> new VerticalStairsBlock.Cuboid(16.0 - box.maxX, box.minY, 16.0 - box.maxZ, 16.0 - box.minX, box.maxY, 16.0 - box.minZ);
            case WEST -> new VerticalStairsBlock.Cuboid(box.minZ, box.minY, 16.0 - box.maxX, box.maxZ, box.maxY, 16.0 - box.minX);
            default -> box;
        };
    }

    @Override
    public BlockState updateShape(
        BlockState state,
        LevelReader level,
        ScheduledTickAccess scheduledTickAccess,
        BlockPos pos,
        Direction direction,
        BlockPos neighborPos,
        BlockState neighborState,
        RandomSource random
    ) {
        if ((Boolean)state.getValue(WATERLOGGED)) {
            scheduledTickAccess.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return (BlockState)state.setValue(SHAPE, getStairShape(state, level, pos));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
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
        } else if (!(Boolean)state.getValue(CORNERS)) {
            return StairsShape.STRAIGHT;
        } else {
            Direction facing = (Direction)state.getValue(FACING);
            BlockState frontState = level.getBlockState(pos.relative(facing));
            if (isVerticalStairs(frontState) && hasSameSide(state, frontState)) {
                Direction frontFacing = (Direction)frontState.getValue(FACING);
                if (frontFacing.getAxis() != facing.getAxis() && canTakeShape(state, level, pos, frontFacing.getOpposite())) {
                    return frontFacing == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
                }
            }

            BlockState backState = level.getBlockState(pos.relative(facing.getOpposite()));
            if (isVerticalStairs(backState) && hasSameSide(state, backState)) {
                Direction backFacing = (Direction)backState.getValue(FACING);
                if (backFacing.getAxis() != facing.getAxis() && canTakeShape(state, level, pos, backFacing)) {
                    return backFacing == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
                }
            }

            return StairsShape.STRAIGHT;
        }
    }

    private static boolean canTakeShape(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        BlockState otherState = level.getBlockState(pos.relative(direction));
        return !isVerticalStairs(otherState) || otherState.getValue(FACING) != state.getValue(FACING) || !hasSameSide(state, otherState);
    }

    private static boolean isVerticalStairs(BlockState state) {
        return state.getBlock() instanceof VerticalStairsBlock;
    }

    private static boolean hasSameSide(BlockState first, BlockState second) {
        return first.getValue(SIDE) == second.getValue(SIDE);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = (Direction)state.getValue(FACING);
        Rotation rotation = mirror.getRotation(facing);
        BlockState mirrored = state.rotate(rotation);
        if (rotation != Rotation.NONE) {
            mirrored = (BlockState)mirrored.setValue(SIDE, ((VerticalStairSide)state.getValue(SIDE)).opposite());
            StairsShape shape = (StairsShape)state.getValue(SHAPE);
            if (shape == StairsShape.INNER_LEFT) {
                mirrored = (BlockState)mirrored.setValue(SHAPE, StairsShape.INNER_RIGHT);
            } else if (shape == StairsShape.INNER_RIGHT) {
                mirrored = (BlockState)mirrored.setValue(SHAPE, StairsShape.INNER_LEFT);
            } else if (shape == StairsShape.OUTER_LEFT) {
                mirrored = (BlockState)mirrored.setValue(SHAPE, StairsShape.OUTER_RIGHT);
            } else if (shape == StairsShape.OUTER_RIGHT) {
                mirrored = (BlockState)mirrored.setValue(SHAPE, StairsShape.OUTER_LEFT);
            }
        }

        return mirrored;
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, SIDE, SHAPE, WATERLOGGED, CORNERS});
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
