# Headless block behavior checks

`BlockBehaviorChecks.java` exercises actual Minecraft 26.3 classes and the
transformed vanilla StairBlock. `LaunchChecks.java` initializes Fabric first;
running BlockBehaviorChecks directly without Fabric will not apply the mixin.

The checks passed with Java 25.0.3, Fabric Loader 0.19.5 and Fabric API
0.160.5+26.3. They use a minimal in-memory LevelAccessor fixture; they do not
start a server world or test the graphical client. Bucket inventory interactions
and live fluid propagation are outside the fixture's scope.

For a developer rerun, compile both test sources with Java 25 against the built
mod, unobfuscated Minecraft 26.3 server jar, Fabric Loader and their dependencies.
Run LaunchChecks with the test classes, server jar, Loader and dependencies on
the classpath, setting `fabric.gameJarPath` to the unbundled server jar and
`fabric.addMods` to the built mod jar and Fabric API jar (separated by the
platform's path separator). These tests are separate from `gradlew clean build`.

## Visual checks in Minecraft

1. Rebuild the pictured U frame with both vertical columns and the center normal
   stair facing the same direction. Place the normal stair first, then last.
   Only the bottom vertical block in each column should make the floor corner.
2. Place normal stairs at the bottom of the columns instead. Add vertical stairs
   directly above them; the normal stairs should make the corresponding corners.
   Repeat upside down with top-half normal stairs and vertical stairs below them.
3. Remove a joining stair and check that the corner resets. Repeat with waterlogged
   stairs and with both left/right sides, in each horizontal facing direction.
4. Put a vertical slab/stair in source water. Its open space should hold water,
   while its solid faces hide water. An empty bucket should drain it, as in vanilla.
5. Combine two waterlogged vertical slabs. The full block should be dry and should
   reject bucket water and flowing water. Compare with a vanilla double slab.
