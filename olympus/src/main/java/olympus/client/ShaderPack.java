package olympus.client;

import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Whether somebody plays with a shader pack (Iris). In the sun of a pack thin colours are washed out. */
final class ShaderPack {
    private static final MethodHandle ASKED = find();

    private ShaderPack() {
    }

    private static MethodHandle find() {
        if (!ModList.get().isLoaded("iris")) return null;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(api.getMethod("getInstance").invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    static boolean on() {
        if (ASKED == null) return false;
        try {
            return (boolean) ASKED.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }
}
