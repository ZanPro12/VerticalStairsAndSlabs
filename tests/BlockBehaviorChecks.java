import com.zanpro.verticalstairsandslabs.*;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;
import net.fabricmc.loader.impl.game.minecraft.Hooks;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;

/** Run inside Fabric's SERVER Knot class loader, without starting a game world. */
public final class BlockBehaviorChecks {
    private static final BlockPos POS = new BlockPos(0, 64, 0);
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static int checks;
    private static Method vanillaShape;

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Hooks.startServer(new File("."), null);
        for (Block block : ModBlocks.VERTICAL_STAIRS.values()) {
            block.getStateDefinition().getPossibleStates().forEach(BlockState::initCache);
        }
        for (Block block : ModBlocks.VERTICAL_SLABS.values()) {
            block.getStateDefinition().getPossibleStates().forEach(BlockState::initCache);
        }
        vanillaShape = StairBlock.class.getDeclaredMethod("getStairsShape", BlockState.class, BlockGetter.class, BlockPos.class);
        vanillaShape.setAccessible(true);
        check(ModBlocks.VERTICAL_STAIRS.size() == 102 && ModBlocks.VERTICAL_SLABS.size() == 105, "207 registered blocks");
        check(Arrays.stream(StairBlock.class.getDeclaredMethods()).anyMatch(m -> m.getName().contains("connectVerticalStairs")), "Mixin applied to actual vanilla class");
        connections();
        waterAndOcclusion();
        System.out.println("PASS: " + checks + " assertions against Minecraft 26.4 + Fabric, including transformed StairBlock.");
    }

    private static void connections() throws Exception {
        for (Direction facing : HORIZONTAL) {
            for (VerticalStairSide side : VerticalStairSide.values()) {
                BlockState wall = ModBlocks.VERTICAL_STAIRS.get("oak").defaultBlockState()
                        .setValue(VerticalStairsBlock.FACING, facing).setValue(VerticalStairsBlock.SIDE, side);
                Direction base = side == VerticalStairSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
                for (Half half : Half.values()) {
                    BlockState floor = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
                    Direction down = half == Half.BOTTOM ? Direction.DOWN : Direction.UP;
                    StairsShape verticalInner = half == Half.BOTTOM ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
                    StairsShape horizontalInner = side == VerticalStairSide.LEFT ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;

                    // U-frame: the bottom vertical stair meets the horizontal stair
                    // on its open side. Its stacked continuation must remain straight.
                    World world = new World();
                    world.blocks.put(POS.relative(base.getOpposite()), floor);
                    expectUpdate(wall, world, base.getOpposite(), verticalInner, "wall/floor inner join");
                    expectUpdate(wall.setValue(VerticalStairsBlock.WATERLOGGED, true), world, base.getOpposite(), verticalInner, "waterlogged join retains source");
                    BlockState joined = wall.setValue(VerticalStairsBlock.SHAPE, verticalInner);
                    check(volume(joined, world) == 0.875, "vertical inside corner fills exactly seven eighths");
                    check(StairConnections.getMixedShape(wall, world.level, POS.relative(down.getOpposite())) == StairsShape.STRAIGHT, "upper column stays straight");
                    world.blocks.clear();
                    expectUpdate(joined, world, base.getOpposite(), StairsShape.STRAIGHT, "vertical removal resets shape");

                    // Reverse arrangement: a normal stair with a vertical stair
                    // above it (or below for a top-half stair). Test the actual
                    // transformed vanilla placement helper and updateShape.
                    world.blocks.put(POS.relative(down.getOpposite()), wall);
                    check(vanillaShape.invoke(null, floor, world.level, POS) == horizontalInner, "vanilla placement helper connects");
                    expectUpdate(floor, world, down.getOpposite(), horizontalInner, "normal stair responds to vertical neighbor");
                    BlockState normalJoined = floor.setValue(StairBlock.SHAPE, horizontalInner);
                    check(volume(normalJoined, world) == 0.875, "normal inside corner fills exactly seven eighths");
                    world.blocks.clear();
                    expectUpdate(normalJoined, world, down.getOpposite(), StairsShape.STRAIGHT, "normal vertical removal resets shape");

                    // A perpendicular normal stair at the front/back supplies
                    // a vertical outer/inner turn, in both top/bottom halves.
                    BlockState perpendicular = floor.setValue(StairBlock.FACING, base);
                    world.blocks.put(POS.relative(facing), perpendicular);
                    StairsShape outer = half == Half.BOTTOM ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
                    expectUpdate(wall, world, facing, outer, "mixed outer corner");
                    check(volume(wall.setValue(VerticalStairsBlock.SHAPE, outer), world) == 0.625, "outer corner fills exactly five eighths");
                    world.blocks.put(POS.relative(down.getOpposite()), wall);
                    expectUpdate(wall, world, facing, StairsShape.STRAIGHT, "straight continuation suppresses outer corner");
                    world.blocks.clear();
                    world.blocks.put(POS.relative(facing.getOpposite()), perpendicular);
                    expectUpdate(wall, world, facing.getOpposite(), verticalInner, "mixed back inner corner");
                    world.blocks.put(POS.relative(down), wall);
                    expectUpdate(wall, world, facing.getOpposite(), StairsShape.STRAIGHT, "straight continuation suppresses inner corner");

                    // Opposite-facing stairs and solid blocks cannot cause joins.
                    world.blocks.clear();
                    world.blocks.put(POS.relative(base.getOpposite()), floor.setValue(StairBlock.FACING, facing.getOpposite()));
                    expectUpdate(wall, world, base.getOpposite(), StairsShape.STRAIGHT, "opposite-facing pair stays straight");
                    world.blocks.put(POS.relative(base.getOpposite()), Blocks.OAK_PLANKS.defaultBlockState());
                    expectUpdate(wall, world, base.getOpposite(), StairsShape.STRAIGHT, "full block is not a stair");

                    // Existing vanilla corners retain priority over a mixed join.
                    world.blocks.clear();
                    world.blocks.put(POS.relative(facing), floor.setValue(StairBlock.FACING, facing.getCounterClockWise()));
                    world.blocks.put(POS.relative(down.getOpposite()), wall);
                    check(vanillaShape.invoke(null, floor, world.level, POS) == StairsShape.OUTER_LEFT, "existing vanilla corner wins");
                }
            }
        }

        // Every material uses the same connection behavior (not just oak).
        World world = new World();
        world.blocks.put(POS.east(), Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        for (Block block : ModBlocks.VERTICAL_STAIRS.values()) {
            expectUpdate(block.defaultBlockState(), world, Direction.EAST, StairsShape.INNER_LEFT, "all 97 materials join");
        }

        // Keep the previous vertical-to-vertical corner behavior as a fallback.
        BlockState wall = ModBlocks.VERTICAL_STAIRS.get("oak").defaultBlockState();
        world.blocks.clear();
        world.blocks.put(POS.north(), wall.setValue(VerticalStairsBlock.FACING, Direction.WEST));
        expectUpdate(wall, world, Direction.NORTH, StairsShape.OUTER_LEFT, "existing vertical-only corner retained");
    }

    private static void waterAndOcclusion() {
        World world = new World();
        for (Block block : ModBlocks.VERTICAL_SLABS.values()) {
            VerticalSlabBlock slab = (VerticalSlabBlock)block;
            for (Direction facing : HORIZONTAL) {
                BlockState single = slab.defaultBlockState().setValue(VerticalSlabBlock.FACING, facing);
                BlockState doubleSlab = single.setValue(VerticalSlabBlock.DOUBLE, true);
                check(single.canOcclude(), "slab uses shape occlusion");
                check(Block.isShapeFullBlock(single.getFaceOcclusionShape(facing)), "slab solid face hides water");
                check(single.getFaceOcclusionShape(facing.getOpposite()).isEmpty(), "slab open face exposes water");
                check(single.useShapeForLightOcclusion() && !doubleSlab.useShapeForLightOcclusion(), "vanilla slab lighting policy");
                check(doubleSlab.isSolidRender() && volume(doubleSlab, world) == 1.0, "double slab is solid");
                check(slab.canPlaceLiquid(null, world.level, POS, single, Fluids.WATER.getSource()), "single slab accepts water");
                check(!slab.canPlaceLiquid(null, world.level, POS, doubleSlab, Fluids.WATER.getSource()), "double slab rejects bucket/flow water");
                check(!slab.placeLiquid(world.level, POS, doubleSlab, Fluids.WATER.getSource()), "double slab cannot be filled");
                check(!slab.canPlaceLiquid(null, world.level, POS, single, Fluids.LAVA.getSource()), "slab rejects lava");
                check(slab.placeLiquid(world.level, POS, single, Fluids.WATER.getSource()), "single slab becomes waterlogged");
                BlockState wet = world.blocks.get(POS);
                check(wet.getFluidState().is(Fluids.WATER) && wet.getFluidState().isSource(), "single slab retains vanilla source water");
                check(single.getFluidState().isEmpty(), "dry slab has no source");
            }
        }
        for (Block block : ModBlocks.VERTICAL_STAIRS.values()) {
            VerticalStairsBlock stairs = (VerticalStairsBlock)block;
            for (Direction facing : HORIZONTAL) {
                for (VerticalStairSide side : VerticalStairSide.values()) {
                    Direction base = side == VerticalStairSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
                    for (StairsShape shape : StairsShape.values()) {
                        BlockState dry = block.defaultBlockState().setValue(VerticalStairsBlock.FACING, facing)
                                .setValue(VerticalStairsBlock.SIDE, side).setValue(VerticalStairsBlock.SHAPE, shape);
                        check(dry.canOcclude() && dry.useShapeForLightOcclusion(), "stairs use vanilla shape/light occlusion");
                        check(Block.isShapeFullBlock(dry.getFaceOcclusionShape(base)), "every stair corner hides water on solid base face");
                        check(!dry.isSolidRender(), "partial stair is not an opaque full cube");
                    }
                }
            }
            BlockState dry = block.defaultBlockState();
            check(stairs.placeLiquid(world.level, POS, dry, Fluids.WATER.getSource()), "stairs accept water");
            BlockState wet = world.blocks.get(POS);
            check(wet.getFluidState().isSource(), "waterlogged stairs retain source");
            int before = world.ticks;
            wet.updateShape(world.level, world.level, POS, Direction.UP, POS.above(), Blocks.AIR.defaultBlockState(), null);
            check(world.ticks > before, "water tick scheduled after neighbor update");
            check(dry.getFluidState().isEmpty(), "dry stairs have no source");
        }
    }

    private static void expectUpdate(BlockState state, World world, Direction direction, StairsShape expected, String label) {
        BlockPos neighbor = POS.relative(direction);
        BlockState result = state.updateShape(world.level, world.level, POS, direction, neighbor, world.at(neighbor), null);
        check(result.getValue(BlockStateProperties.STAIRS_SHAPE) == expected,
                label + ": expected " + expected + ", got " + result);
        check(result.getValue(BlockStateProperties.HORIZONTAL_FACING) == state.getValue(BlockStateProperties.HORIZONTAL_FACING), "join retains facing");
        check(result.getValue(BlockStateProperties.WATERLOGGED).equals(state.getValue(BlockStateProperties.WATERLOGGED)), "join retains waterlogged state");
    }

    private static double volume(BlockState state, World world) {
        return state.getCollisionShape(world.level, POS).toAabbs().stream().mapToDouble(b -> b.getXsize() * b.getYsize() * b.getZsize()).sum();
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static final class World implements InvocationHandler {
        final Map<BlockPos, BlockState> blocks = new HashMap<>();
        final LevelAccessor level = (LevelAccessor)Proxy.newProxyInstance(BlockBehaviorChecks.class.getClassLoader(), new Class<?>[]{LevelAccessor.class}, this);
        int ticks;

        BlockState at(BlockPos pos) { return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }

        @Override public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            return switch (method.getName()) {
                case "getBlockState" -> at((BlockPos)args[0]);
                case "getFluidState" -> at((BlockPos)args[0]).getFluidState();
                case "getBlockEntity" -> null;
                case "getMinY" -> -64;
                case "getHeight" -> 384;
                case "isClientSide" -> false;
                case "setBlockAndUpdate", "setBlock" -> { blocks.put(((BlockPos)args[0]).immutable(), (BlockState)args[1]); yield true; }
                case "scheduleTick" -> { ticks++; yield null; }
                default -> {
                    if (method.isDefault()) yield InvocationHandler.invokeDefault(proxy, method, args);
                    throw new UnsupportedOperationException("Unexpected world access: " + method);
                }
            };
        }
    }
}
