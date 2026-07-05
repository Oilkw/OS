

package pryaniki.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import pryaniki.Initialization;
import pryaniki.modules.module.ModuleStructure;

public final class Instance {
    private static final ConcurrentMap<Class<? extends ModuleStructure>, ModuleStructure> instanceModules = new ConcurrentHashMap<Class<? extends ModuleStructure>, ModuleStructure>();

    public static <T extends ModuleStructure> T get(Class<T> clazz) {
        return (T)((ModuleStructure)clazz.cast(instanceModules.computeIfAbsent(clazz, instance -> Initialization.getInstance().getManager().getModuleProvider().get(instance))));
    }

    public static <T extends ModuleStructure> T get(String module) {
        return Initialization.getInstance().getManager().getModuleProvider().get(module);
    }

    private Instance() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}


