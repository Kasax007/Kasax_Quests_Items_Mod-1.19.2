package net.kasax.questsicons.packfix;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Whether the world is drawn with a shader pack at this moment (Iris, when it is installed). Only for the client. */
public final class Shaders {
    /** {@code IrisApi.getInstance().isShaderPackInUse()}, or null without Iris. */
    private static final MethodHandle IN_USE = find();

    private Shaders() {
    }

    public static boolean inUse() {
        if (IN_USE == null) return false;
        try {
            return (boolean) IN_USE.invokeExact();
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static MethodHandle find() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return null;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(iris);
        } catch (ReflectiveOperationException e) {
            PackFixes.LOGGER.warn("Iris does not say whether a shader pack is in use, so no pack fix can go by it: {}", e.toString());
            return null;
        }
    }
}
