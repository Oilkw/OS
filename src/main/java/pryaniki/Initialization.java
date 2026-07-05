

package pryaniki;

import net.fabricmc.api.ClientModInitializer;
import pryaniki.manager.Manager;

public class Initialization
implements ClientModInitializer {
    private static Initialization instance;
    private Manager manager;

    public void onInitializeClient() {
    }

    public void init() {
        instance = this;
        this.manager = new Manager();
        this.manager.init();
    }

    public static Initialization getInstance() {
        return instance;
    }

    public Manager getManager() {
        return this.manager;
    }
}


