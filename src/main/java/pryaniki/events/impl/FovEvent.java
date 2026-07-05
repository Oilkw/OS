

package pryaniki.events.impl;

import pryaniki.events.api.events.callables.EventCancellable;

public class FovEvent
extends EventCancellable {
    private int fov;

    public int getFov() {
        return this.fov;
    }

    public void setFov(int fov) {
        this.fov = fov;
    }
}


