

package pryaniki.util.config.impl.consolelogger;

public class Logger {
    private static final String RESET = "[0m";
    private static final String GREEN_BG = "[42m";
    private static final String RED_BG = "[41m";
    private static final String BLACK = "[30m";
    private static final String WHITE = "[97m";
    private static final String BOLD = "[1m";

    public static void success(String message) {
        System.out.println("[42m[30m[1m " + message + " [0m");
    }

    public static void error(String message) {
        System.out.println("[41m[97m[1m " + message + " [0m");
    }

    public static void info(String message) {
        System.out.println("[44m[97m[1m " + message + " [0m");
    }
}


