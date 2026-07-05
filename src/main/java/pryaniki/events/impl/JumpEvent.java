

package pryaniki.events.impl;

import net.minecraft.entity.player.PlayerEntity;
import pryaniki.events.api.events.callables.EventCancellable;

public class JumpEvent
extends EventCancellable {
    private PlayerEntity player;

    public PlayerEntity getPlayer() {
        return this.player;
    }

    public JumpEvent(PlayerEntity player) {
        this.player = player;
    }
}


