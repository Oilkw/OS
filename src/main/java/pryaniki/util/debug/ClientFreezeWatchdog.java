package pryaniki.util.debug;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.TickEvent;
import pryaniki.util.config.impl.ConfigPath;

public final class ClientFreezeWatchdog {
    private static final long CHECK_INTERVAL_MS = 250L;
    private static final long FREEZE_THRESHOLD_MS = 6000L;
    private static final long DUMP_COOLDOWN_MS = 15000L;

    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static final AtomicLong LAST_TICK_NANOS = new AtomicLong(System.nanoTime());
    private static final AtomicLong LAST_DUMP_MS = new AtomicLong(0L);

    private static volatile Thread clientThread;

    public static void init() {
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        ClientFreezeWatchdog watchdog = new ClientFreezeWatchdog();
        EventManager.register(watchdog);

        Thread t = new Thread(ClientFreezeWatchdog::runLoop, "pryaniki-FreezeWatchdog");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static void runLoop() {
        while (true) {
            try {
                Thread.sleep(CHECK_INTERVAL_MS);
            } catch (InterruptedException e) {
                return;
            }
            Thread ct = clientThread;
            if (ct == null) {
                continue;
            }
            long sinceTickMs = (System.nanoTime() - LAST_TICK_NANOS.get()) / 1_000_000L;
            if (sinceTickMs < FREEZE_THRESHOLD_MS) {
                continue;
            }
            long nowMs = System.currentTimeMillis();
            long lastDump = LAST_DUMP_MS.get();
            if (nowMs - lastDump < DUMP_COOLDOWN_MS) {
                continue;
            }
            if (!LAST_DUMP_MS.compareAndSet(lastDump, nowMs)) {
                continue;
            }
            dumpThreads(ct, sinceTickMs);
        }
    }

    private static void dumpThreads(Thread clientThread, long stallMs) {
        StringBuilder sb = new StringBuilder(16_384);
        sb.append("==== pryaniki Freeze Dump ====\n");
        sb.append("time=").append(Instant.now()).append('\n');
        sb.append("stallMs=").append(stallMs).append('\n');
        sb.append("clientThread=").append(clientThread.getName()).append(" id=").append(clientThread.getId()).append('\n');
        sb.append('\n');

        sb.append("-- Client thread stack --\n");
        for (StackTraceElement el : clientThread.getStackTrace()) {
            sb.append("  at ").append(el).append('\n');
        }

        writeDump(sb.toString());
    }

    private static void writeDump(String dump) {
        try {
            Path dir = ConfigPath.getConfigDirectory();
            Path file = dir.resolve("freeze-dump-" + System.currentTimeMillis() + ".log");
            Files.createDirectories(dir);
            Files.writeString(
                    file,
                    dump,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE
            );
            System.out.println("[pryaniki] Freeze dump written to: " + file.toAbsolutePath());
        } catch (Exception ignored) {
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        LAST_TICK_NANOS.set(System.nanoTime());
        if (clientThread == null) {
            clientThread = Thread.currentThread();
        }
    }

    private ClientFreezeWatchdog() {
    }
}
