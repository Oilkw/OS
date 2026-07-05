package pryaniki.events.impl;

import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.events.Event;

public class EventOnMovePost implements Event {
    private double speed;
    private Vec3d movementInput;

    public EventOnMovePost(double speed, Vec3d movementInput) {
        this.speed = speed;
        this.movementInput = movementInput;
    }

    public double getSpeed() {
        return this.speed;
    }

    public void setSpeed(double speed) {
        this.speed = speed;
    }

    public Vec3d getMovementInput() {
        return this.movementInput;
    }

    public void setMovementInput(Vec3d movementInput) {
        this.movementInput = movementInput;
    }
}
