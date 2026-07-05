

package pryaniki.modules.module;

import pryaniki.modules.module.ModuleRepository;
import pryaniki.modules.module.ModuleStructure;

public class ModuleBuilder {
    private final ModuleRepository repository;

    public ModuleBuilder add(ModuleStructure module) {
        this.repository.registerModule(module, false);
        return this;
    }

    public ModuleBuilder hidden(ModuleStructure module) {
        this.repository.registerModule(module, true);
        return this;
    }

    public ModuleBuilder(ModuleRepository repository) {
        this.repository = repository;
    }
}


