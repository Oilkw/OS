package pryaniki.util.timer;

public class TimerManager {
    private static float timerSpeed = 1.0F;

    public static void setTimer(float speed) {
        timerSpeed = speed;
    }

    public static void reset() {
        timerSpeed = 1.0F;
    }

    public static float getTimer() {
        return timerSpeed;
    }
}
