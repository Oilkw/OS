

package pryaniki.events.impl;

import net.minecraft.entity.Entity;
import pryaniki.events.api.events.Event;

public class AttackEvent
implements Event {
    private final Entity target;

    public Entity getTarget() {
        return this.target;
    }

    public AttackEvent(Entity target) {
        this.target = target;
    }
}


