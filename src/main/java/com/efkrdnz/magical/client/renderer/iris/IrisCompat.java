package com.efkrdnz.magical.client.renderer.iris;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import org.slf4j.Logger;

/**
 * Iris through its public API and reflection alone, so the mod neither needs Iris nor breaks
 * without it. Asked every frame, so the lookups are done once and kept.
 */
public final class IrisCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] API_CLASSES = {
            "net.irisshaders.iris.api.v0.IrisApi",
            "net.coderbot.iris.api.v0.IrisApi"
    };

    private static volatile boolean initialized;
    private static boolean available;
    private static Object irisApi;
    private static Method shaderPackInUse;
    private static Method renderingShadowPass;

    private IrisCompat() {}

    /** True only while Iris is rendering with a shader pack. */
    public static boolean isShaderPackInUse() {
        initialize();
        return invoke(shaderPackInUse);
    }

    /** True while Iris is drawing the world from its shadow camera. */
    public static boolean isRenderingShadowPass() {
        initialize();
        return invoke(renderingShadowPass);
    }

    private static boolean invoke(Method method) {
        if (!available || method == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(method.invoke(irisApi));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    private static synchronized void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        for (String className : API_CLASSES) {
            try {
                Class<?> api = Class.forName(className);
                irisApi = api.getMethod("getInstance").invoke(null);
                shaderPackInUse = api.getMethod("isShaderPackInUse");
                renderingShadowPass = api.getMethod("isRenderingShadowPass");
                available = true;
                LOGGER.info("[magical] Iris detected ({}); world shaders are replayed after the pack while one is active.", className);
                return;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                irisApi = null;
                shaderPackInUse = null;
                renderingShadowPass = null;
            }
        }
        available = false;
    }
}
