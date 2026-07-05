

package pryaniki.events.impl;

import pryaniki.events.api.events.callables.EventCancellable;

public class SwingDurationEvent
extends EventCancellable {
    private float animation;

    public float getAnimation() {
        return this.animation;
    }

    public void setAnimation(float animation) {
        this.animation = animation;
    }
}


