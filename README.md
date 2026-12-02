# Vertical Stairs and Slabs

> This feature is also part of [ZanPro's Enhanced Core](https://github.com/ZanPro12/ZanProsEnhancedCore). Don't install both.

Fabric mod for Minecraft 26.3, version 1.1.1. Adds 100 vertical slab blocks and
97 vertical stair blocks. See BLOCK_LIST.md for every block ID.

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

Use Java 25, Fabric Loader
0.19.5 or newer and the Fabric API for Minecraft 26.3. The included wrapper
automatically downloads Gradle 9.6.0 and verifies its official SHA-256 checksum.
The build uses Fabric Loom 1.17.21.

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
Install on both the client and server with the Fabric API for Minecraft 26.3.

## Validation

The updated Java sources passed direct Java 25 compilation against the official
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
