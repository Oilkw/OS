

package pryaniki.events.impl;

import pryaniki.events.api.events.Event;

public class RotationUpdateEvent
implements Event {
    byte type;

    public byte getType() {
        return this.type;
    }

    public RotationUpdateEvent(byte type) {
        this.type = type;
    }
}


