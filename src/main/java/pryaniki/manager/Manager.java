

package pryaniki.manager;

import pryaniki.client.draggables.HudManager;
import pryaniki.command.CommandManager;
import pryaniki.events.api.EventManager;
import pryaniki.modules.impl.combat.aura.striking.StrikerConstructor;
import pryaniki.modules.module.ModuleRepository;
import pryaniki.screens.clickgui.ClickGui;
import pryaniki.util.config.ConfigSystem;
import pryaniki.util.config.impl.bind.BindConfig;
import pryaniki.util.config.impl.blockesp.BlockESPConfig;
import pryaniki.util.config.impl.drag.DragConfig;
import pryaniki.util.config.impl.friend.FriendConfig;
import pryaniki.util.config.impl.prefix.PrefixConfig;
import pryaniki.util.config.impl.proxy.ProxyConfig;
import pryaniki.util.config.impl.staff.StaffConfig;
import pryaniki.util.modules.ModuleProvider;
import pryaniki.util.modules.ModuleSwitcher;
import pryaniki.util.render.font.FontInitializer;
import pryaniki.util.render.shader.RenderCore;
import pryaniki.util.render.shader.Scissor;
import pryaniki.util.repository.macro.MacroRepository;
import pryaniki.util.repository.way.WayRepository;
import pryaniki.util.tps.TPSCalculate;
import pryaniki.util.debug.ClientFreezeWatchdog;

public class Manager {
    public StrikerConstructor attackPerpetrator = new StrikerConstructor();
    private EventManager eventManager;
    private RenderCore renderCore;
    private Scissor scissor;
    private ModuleProvider moduleProvider;
    private ModuleRepository moduleRepository;
    private ModuleSwitcher moduleSwitcher;
    private ClickGui clickgui;
    private ConfigSystem configSystem;
    private CommandManager commandManager;
    private TPSCalculate tpsCalculate;
    private HudManager hudManager = new HudManager();

    public void init() {
        MacroRepository.getInstance().init();
        WayRepository.getInstance().init();
        BlockESPConfig.getInstance().load();
        FriendConfig.getInstance().load();
        PrefixConfig.getInstance().load();
        StaffConfig.getInstance().load();
        ProxyConfig.getInstance().load();
        DragConfig.getInstance().load();
        BindConfig.getInstance();
        FontInitializer.register();
        this.tpsCalculate = new TPSCalculate();
        this.clickgui = new ClickGui();
        this.eventManager = new EventManager();
        this.renderCore = new RenderCore();
        this.scissor = new Scissor();
        this.hudManager = new HudManager();
        this.hudManager.initElements();
        this.moduleRepository = new ModuleRepository();
        this.moduleRepository.setup();
        this.moduleProvider = new ModuleProvider(this.moduleRepository.modules());
        this.moduleSwitcher = new ModuleSwitcher(this.moduleRepository.modules(), this.eventManager);
        this.configSystem = new ConfigSystem();
        this.configSystem.init();
        this.commandManager = new CommandManager();
        this.commandManager.init();
    }

    public StrikerConstructor getAttackPerpetrator() {
        return this.attackPerpetrator;
    }

    public EventManager getEventManager() {
        return this.eventManager;
    }

    public RenderCore getRenderCore() {
        return this.renderCore;
    }

    public Scissor getScissor() {
        return this.scissor;
    }

    public ModuleProvider getModuleProvider() {
        return this.moduleProvider;
    }

    public ModuleRepository getModuleRepository() {
        return this.moduleRepository;
    }

    public ModuleSwitcher getModuleSwitcher() {
        return this.moduleSwitcher;
    }

    public ClickGui getClickgui() {
        return this.clickgui;
    }

    public ConfigSystem getConfigSystem() {
        return this.configSystem;
    }

    public CommandManager getCommandManager() {
        return this.commandManager;
    }

    public TPSCalculate getTpsCalculate() {
        return this.tpsCalculate;
    }

    public HudManager getHudManager() {
        return this.hudManager;
    }
}


