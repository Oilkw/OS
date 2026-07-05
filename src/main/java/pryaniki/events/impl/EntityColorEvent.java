

package pryaniki.events.impl;

import pryaniki.events.api.events.callables.EventCancellable;

public class EntityColorEvent
extends EventCancellable {
    private int color;
    private boolean visible;

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public boolean isVisible() {
        return this.visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public EntityColorEvent(int color) {
        this.color = color;
    }
}


