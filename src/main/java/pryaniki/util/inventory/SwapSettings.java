

package pryaniki.util.inventory;

public class SwapSettings {
    private boolean stopMovement = true;
    private boolean stopSprint = true;
    private boolean closeInventory = false;

    public static SwapSettings defaults() {
        return new SwapSettings();
    }

    public static SwapSettings instant() {
        return new SwapSettings().stopMovement(false).stopSprint(false);
    }

    public static SwapSettings instantWithStop() {
        return new SwapSettings().stopMovement(true).stopSprint(true);
    }

    public static SwapSettings legit() {
        return new SwapSettings().stopMovement(true).stopSprint(true);
    }

    public SwapSettings stopMovement(boolean value) {
        this.stopMovement = value;
        return this;
    }

    public SwapSettings stopSprint(boolean value) {
        this.stopSprint = value;
        return this;
    }

    public SwapSettings closeInventory(boolean value) {
        this.closeInventory = value;
        return this;
    }

    public SwapSettings preStopDelay(int min, int max) {
        return this;
    }

    public SwapSettings waitStopDelay(int min, int max) {
        return this;
    }

    public SwapSettings preSwapDelay(int min, int max) {
        return this;
    }

    public SwapSettings postSwapDelay(int min, int max) {
        return this;
    }

    public SwapSettings resumeDelay(int min, int max) {
        return this;
    }

    public SwapSettings velocityThreshold(double value) {
        return this;
    }

    public boolean shouldStopMovement() {
        return this.stopMovement;
    }

    public boolean shouldStopSprint() {
        return this.stopSprint;
    }

    public boolean shouldCloseInventory() {
        return this.closeInventory;
    }

    public double getVelocityThreshold() {
        return 0.05;
    }

    public int randomPreStopDelay() {
        return 0;
    }

    public int randomWaitStopDelay() {
        return 0;
    }

    public int randomPreSwapDelay() {
        return 0;
    }

    public int randomPostSwapDelay() {
        return 0;
    }

    public int randomResumeDelay() {
        return 0;
    }
}


