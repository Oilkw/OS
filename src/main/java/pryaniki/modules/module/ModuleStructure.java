

package pryaniki.modules.module;

import net.minecraft.client.MinecraftClient;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.ModuleToggleEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.SettingRepository;
import pryaniki.screens.hud.Notifications;
import pryaniki.util.config.ConfigSystem;
import pryaniki.util.animations.Animation;
import pryaniki.util.animations.Decelerate;
import pryaniki.util.animations.Direction;

public class ModuleStructure
extends SettingRepository
implements IMinecraft {
    private final String name;
    private final String description;
    private final ModuleCategory category;
    private final Animation animation = new Decelerate().setMs(175).setValue(1.0);
    private int key = -1;
    private int type = 1;
    public boolean state;
    public boolean favorite;

    public ModuleStructure(String name, ModuleCategory category) {
        this.name = name;
        this.category = category;
        this.description = "";
    }

    public ModuleStructure(String name, String description, ModuleCategory category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public void switchState() {
        this.setState(!this.state);
    }

    public void setState(boolean state) {
        this.animation.setDirection(state ? Direction.FORWARDS : Direction.BACKWARDS);
        if (state != this.state) {
            this.state = state;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
            this.handleStateChange();
        }
    }

    public void switchFavorite() {
        this.setFavorite(!this.favorite);
    }

    public void setFavorite(boolean favorite) {
        if (this.favorite != favorite) {
            this.favorite = favorite;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
    }

    private void handleStateChange() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.world != null) {
            Hud hud = Hud.getInstance();
            Notifications notifications = Notifications.getInstance();
            if (hud != null && hud.isState() && notifications != null && hud.interfaceSettings.isSelected("Notifications")) {
                if (this.state) {
                    notifications.addNotification("Feature " + this.name + " - enabled!", 2000L);
                } else {
                    notifications.addNotification("Feature " + this.name + " - disabled!", 2000L);
                }
            }
            if (this.state) {
                this.activate();
            } else {
                this.deactivate();
            }
        }
        this.toggleSilent(this.state);
        ModuleToggleEvent event = new ModuleToggleEvent(this, this.state);
        EventManager.callEvent(event);
    }

    private void toggleSilent(boolean activate) {
        EventManager eventManager = Initialization.getInstance().getManager().getEventManager();
        if (activate) {
            EventManager.register(this);
        } else {
            EventManager.unregister(this);
        }
    }

    public void activate() {
    }

    public void deactivate() {
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public ModuleCategory getCategory() {
        return this.category;
    }

    public Animation getAnimation() {
        return this.animation;
    }

    public int getKey() {
        return this.key;
    }

    public int getType() {
        return this.type;
    }

    public boolean isState() {
        return this.state;
    }

    public boolean isFavorite() {
        return this.favorite;
    }

    public void setKey(int key) {
        if (this.key != key) {
            this.key = key;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
    }

    public void setType(int type) {
        if (this.type != type) {
            this.type = type;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
    }
}


