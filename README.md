# Vertical Stairs and Slabs

> This feature is also part of [ZanPro's Enhanced Core](https://github.com/ZanPro12/ZanProsEnhancedCore). Don't install both.

Fabric mod for **Minecraft 26.4** (this branch is built against the **26.4** release), version **1.3.0**.
Adds 105 vertical slab blocks and 102 vertical stair blocks. See BLOCK_LIST.md for every block ID.
The `main` branch has the older 26.3 source (1.1.1).

## 26.4 port (1.3.0)

- Updated to Minecraft 26.4-pre-3, Fabric Loader 0.20.1, Fabric API 0.168.1+26.4.
  One jar loads on 26.4 pre-releases, release candidates, 26.4 and 26.4.x.
- 26.4 API changes: `FlowingFluid#getSource()` lost its boolean argument, and
  `canPlaceLiquid` now takes a `FluidState`. Updated to match vanilla 26.4 slabs/stairs.
- **New 26.4 blocks:** vertical slabs and stairs for calcite, polished calcite, polished
  calcite brick, packed ice brick and snow brick (10 new blocks, crafted the same way as
  the others). Snow brick is mined with a shovel, the rest with a pickaxe, like vanilla.
- This branch also brings the standalone mod up to the 1.2.3 behavior
  (previously only in ZanPro's Enhanced Core): see the next section.
- `tests/BlockBehaviorChecks.java` updated for the 26.4 fluid API. All 17,748
  assertions pass on 26.4-pre-3.

## Placement and texture changes (1.1.2 - 1.2.3)

- **Textures line up:** every rotated blockstate entry has `"uvlock": true`, so grain
  and seams stay world-aligned on east/south/west-facing blocks, like vanilla stairs.
- **Straight by default:** a normally placed vertical stair continues the line you're
  building. It copies facing and side from a vertical stair directly below/above
  (the column always wins), else from one beside it in the same row. It does not
  form corners with other vertical stairs.
- **Corners on purpose:** aim at the very corner of the clicked face to place a
  corner-capable stair (block state `corners=true`). It forms inner/outer corners
  with other vertical stairs.
- **Joins with regular stairs always work:** arch and U-frame corners between regular
  and vertical stairs still form, in either build order.
- Blocks saved by older versions (no `corners` property) keep the old automatic
  corner behavior.

Note: the source for these changes was recovered by decompiling ZanPro's Enhanced Core
1.1.3, so it has no code comments.

## Water and stair-connection fixes (1.1.1)

- Solid faces now hide water using the actual slab/stair shape. The previous
  `noOcclusion` setting let water render over solid faces. Lighting now uses
  the partial shape, following vanilla stairs and slabs.
- Single vertical slabs and vertical stairs waterlog source water, just like
  vanilla single slabs/stairs. Placing them in a source does not delete the
  source; an empty bucket can remove it. Flow uses their collision shape.
- Combining two vertical slabs clears waterlogging. Double slabs now also
  reject water from buckets and fluid placement, matching vanilla double slabs.
- Vertical stairs can form inner/outer corners against suitably oriented normal
  stairs. Floor and ceiling joins are recognized on the open side of a vertical
  stair; normal stairs recognize vertical stairs above/below them.
- Both placement and neighbor updates recalculate mixed corners. Removing a
  joining stair restores the appropriate remaining shape. Facing/side/half and
  waterlogging are preserved; existing normal-stair corners keep priority.
- For the pictured U frame, face the center normal stair and the two vertical
  columns the same way, with the columns' solid halves toward the outside. The
  bottom vertical stair on each side then forms the inside floor corner.
- Existing builds may need a neighbor update (break and replace one joining
  stair) before their previously saved straight state recalculates.

## 26.3 update

- Converted all 197 block loot tables to the 26.3 format. Single slabs drop one
  slab; double slabs drop two. The explosion survival condition is retained.
- Added the complete 26.3 vanilla stair/slab material set: poplar, all 16 wool
  colors and all 16 concrete colors (66 new blocks).
- Added matching recipes, names, blockstates, inventory models and every stair
  corner model. Textures are referenced from Minecraft; no vanilla PNGs are bundled.
- Added slab/stair and material tags, including wool vibration dampening and
  the appropriate mining-tool tags for poplar and concrete.
- Updated Minecraft/Fabric/Loom dependencies. Minecraft 26.2 is no longer a
  supported target because the loot-table format differs.

## Crafting

- Vertical slabs: three matching source blocks in a vertical column, output six.
- Vertical stairs: six matching source blocks in either mirrored vertical-stair
  pattern, output four.
- Poplar uses poplar planks; wool and concrete use the matching colored full block.

## Placement

- New vertical slabs occupy the half of the block in the player's horizontal
  facing direction. Placement and double-slab combining use the existing
  predictable-placement implementation.
- Vertical stairs retain their existing orientation, left/right placement and
  corner models, with mixed normal/vertical connections added in 1.1.1.
- Existing block IDs and state properties are retained for world compatibility.

## Build

Use Java 25, Fabric Loader 0.20.0 or newer and the Fabric API for Minecraft 26.4.
The included wrapper automatically downloads Gradle 9.9.2 and verifies its official
SHA-256 checksum. The build uses Fabric Loom 1.19.7.

If Gradle picks the wrong JDK, set `org.gradle.java.home=C:/Program Files/Java/jdk-25.0.3`
in `%USERPROFILE%\.gradle\gradle.properties` (not in the project).
From this folder in Windows PowerShell, run:

```powershell
.\gradlew.bat clean build
```

On Linux/macOS, run `./gradlew clean build`. GitHub Actions also builds every
push and uploads the jar as an artifact.
The first build needs internet access to download Gradle and the dependencies.

The output mod is build/libs/VerticalStairsAndSlabs.jar.
Install on both the client and server with the Fabric API for Minecraft 26.4.

## Validation

**26.4 (this branch):** the block checks pass against the Minecraft 26.4 release +
Fabric Loader 0.20.1 with the 1.2.3 code and the 10 new 26.4 blocks (18,623 assertions;
17,748 before the new blocks). A 26.4 dedicated server starts with every mixin applied and
all recipes, loot tables and tags loaded without errors. All 3,690 rotated blockstate
entries have `"uvlock": true`.

**26.3 (1.1.1):** The updated Java sources passed direct Java 25 compilation against the official
Minecraft 26.3 classes and Fabric API. A headless Fabric 0.19.5 run on Java 25.0.3
passed 17,748 assertions using real Minecraft block classes and the applied
StairBlock mixin. Tests cover mixed corners, rotations, top/bottom joins, removal,
straight-run guards, vanilla corner priority, water state and solid-face occlusion
across all materials. The world access in these checks is a small in-memory fixture.

Resource checks passed for every model/texture reference, all 9,360 blockstate
combinations, recipes, loot-table fields, material tags and all 66 added 26.3
vanilla variants. Existing models and block/state identifiers are unchanged.

These automated checks do not replace a visual in-game test. The test harness is
included under tests; it is separate from the default Gradle build.
A complete Gradle build was attempted but blocked by this environment's network
restrictions during Loom setup; the direct compilation and Fabric runtime checks
above completed successfully.
