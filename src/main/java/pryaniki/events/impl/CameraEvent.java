

package pryaniki.events.impl;

import pryaniki.events.api.events.callables.EventCancellable;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public class CameraEvent
extends EventCancellable {
    private boolean cameraClip;
    private float distance;
    private Turns turns;

    public boolean isCameraClip() {
        return this.cameraClip;
    }

    public float getDistance() {
        return this.distance;
    }

    public Turns getTurns() {
        return this.turns;
    }

    public void setCameraClip(boolean cameraClip) {
        this.cameraClip = cameraClip;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    public void setTurns(Turns turns) {
        this.turns = turns;
    }

    public CameraEvent(boolean cameraClip, float distance, Turns turns) {
        this.cameraClip = cameraClip;
        this.distance = distance;
        this.turns = turns;
    }
}


