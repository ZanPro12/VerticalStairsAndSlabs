import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;

/** Boots Fabric transformation before loading the Minecraft-dependent checks. */
public final class LaunchChecks {
    public static void main(String[] args) throws Exception {
        ClassLoader loader = new Knot(EnvType.SERVER).init(new String[0]);
        loader.loadClass("BlockBehaviorChecks").getMethod("main", String[].class)
                .invoke(null, (Object)new String[0]);
    }
}
