package pryaniki.screens.clickgui;

import pryaniki.util.animations.Easing;
import pryaniki.util.animations.Easings;

public class ClickGuiAnimation {
    private long start;
    private long duration;
    private double fromValue;
    private double value;
    private double target;
    private final Easing easing;

    public ClickGuiAnimation(long ms, float startValue, Easing easing) {
        this.start = System.currentTimeMillis();
        this.duration = ms;
        this.fromValue = startValue;
        this.value = startValue;
        this.target = startValue;
        this.easing = easing;
    }

    public void update(float newTarget) {
        if (Math.abs(newTarget - this.target) > 0.0001) {
            this.fromValue = this.value;
            this.target = newTarget;
            this.start = System.currentTimeMillis();
        }
        long elapsed = System.currentTimeMillis() - this.start;
        double progress = this.duration <= 0 ? 1.0 : Math.min(1.0, (double) elapsed / this.duration);
        double easedProgress = this.easing.ease(progress);
        this.value = this.fromValue + (this.target - this.fromValue) * easedProgress;
    }

    public float getValue() {
        return (float) this.value;
    }
}
