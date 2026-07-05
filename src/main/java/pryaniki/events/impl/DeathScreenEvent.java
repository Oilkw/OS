

package pryaniki.events.impl;

import pryaniki.events.api.events.Event;

public class DeathScreenEvent
implements Event {
    private int ticksSinceDeath;

    public int getTicksSinceDeath() {
        return this.ticksSinceDeath;
    }

    public DeathScreenEvent(int ticksSinceDeath) {
        this.ticksSinceDeath = ticksSinceDeath;
    }
}


