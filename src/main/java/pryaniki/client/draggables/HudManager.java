

package pryaniki.client.draggables;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import pryaniki.events.impl.PacketEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.screens.hud.ArmorHud;
import pryaniki.screens.hud.CoolDowns;
import pryaniki.screens.hud.HotKeys;
import pryaniki.screens.hud.Info;
import pryaniki.screens.hud.Notifications;
import pryaniki.screens.hud.Potions;
import pryaniki.screens.hud.Staff;
import pryaniki.screens.hud.TargetHud;
import pryaniki.screens.hud.Watermark;
import pryaniki.screens.hud.test;
import pryaniki.util.config.impl.drag.DragConfig;

public class HudManager {
    private final List<HudElement> elements = new ArrayList<HudElement>();
    private boolean initialized = false;

    public void initElements() {
        if (this.initialized) {
            return;
        }
        this.register(new ArmorHud());
        this.register(new Watermark());
        this.register(new HotKeys());
        this.register(new Notifications());
        this.register(new test());
        this.register(new Potions());
        this.register(new CoolDowns());
        this.register(new TargetHud());
        this.register(new Info());
        this.register(new Staff());
        this.initialized = true;
        DragConfig.getInstance().load();
    }

    public void register(HudElement element) {
        this.elements.add(element);
    }

    public void onPacket(PacketEvent e) {
        for (HudElement element : this.elements) {
            element.onPacket(e);
        }
    }

    public void render(DrawContext context, float tickDelta, int mouseX, int mouseY) {
        Hud hud = Hud.getInstance();
        if (hud == null || !hud.isState()) {
            return;
        }
        for (HudElement element : this.elements) {
            if (!this.isElementEnabled(element)) continue;
            element.render(context, tickDelta);
        }
    }

    public void tick() {
        for (HudElement element : this.elements) {
            if (!this.isElementEnabled(element)) continue;
            element.tick();
        }
    }

    private boolean isElementEnabled(HudElement element) {
        Hud hud = Hud.getInstance();
        if (hud == null || !hud.isState()) {
            return false;
        }
        String name = element.getName();
        return hud.interfaceSettings.isSelected(name);
    }

    public HudElement getElementAt(double mouseX, double mouseY) {
        for (int i = this.elements.size() - 1; i >= 0; --i) {
            HudElement element = this.elements.get(i);
            if (!this.isElementEnabled(element) || !element.visible() || !(mouseX >= (double)element.getX()) || !(mouseX <= (double)(element.getX() + element.getWidth())) || !(mouseY >= (double)element.getY()) || !(mouseY <= (double)(element.getY() + element.getHeight()))) continue;
            return element;
        }
        return null;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (HudElement element : this.elements) {
            if (!this.isElementEnabled(element) || !element.mouseClicked(mouseX, mouseY, button)) continue;
            return true;
        }
        return false;
    }

    public void saveConfig() {
        DragConfig.getInstance().save();
    }

    public void loadConfig() {
        DragConfig.getInstance().load();
    }

    public List<HudElement> getElements() {
        return this.elements;
    }

    public List<HudElement> getEnabledElements() {
        ArrayList<HudElement> enabled = new ArrayList<HudElement>();
        for (HudElement element : this.elements) {
            if (!this.isElementEnabled(element)) continue;
            enabled.add(element);
        }
        return enabled;
    }

    public boolean isInitialized() {
        return this.initialized;
    }
}


