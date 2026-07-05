

package pryaniki.events.impl;

import pryaniki.events.api.events.callables.EventCancellable;

public class FogEvent
extends EventCancellable {
    private float distance;
    private int color;

    public float getDistance() {
        return this.distance;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color;
    }
}
