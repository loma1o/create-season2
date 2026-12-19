package friends.nature;

/** Evaluated lazily, once, on the first armor pass. Probe without initializing classes. */
public final class LegacyArmor {
    static final String V2 = "mod.azure.azurelib.common.api.client.renderer.GeoArmorRenderer";
    static final String V3 = "mod.azure.azurelib.rewrite.render.armor.AzArmorModel";
    public static final boolean PRESENT = available(V2) || available(V3);

    private static boolean available(String name) {
        try {
            Class.forName(name, false, LegacyArmor.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException missing) {
            return false;
        } catch (LinkageError | SecurityException uncertain) {
            return true;
        }
    }

    private LegacyArmor() {}
}
