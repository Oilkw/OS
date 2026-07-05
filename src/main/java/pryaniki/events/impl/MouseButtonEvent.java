package pryaniki.events.impl;

import pryaniki.events.api.events.Event;

public class MouseButtonEvent implements Event {
    private final int button;
    private final int action;
    private final long window;

    public MouseButtonEvent(long window, int button, int action) {
        this.window = window;
        this.button = button;
        this.action = action;
    }

    public int getButton() {
        return this.button;
    }

    public int getAction() {
        return this.action;
    }

    public long getWindow() {
        return this.window;
    }

    public boolean isPressed() {
        return this.action == 1;
    }

    public boolean isReleased() {
        return this.action == 0;
    }
}
