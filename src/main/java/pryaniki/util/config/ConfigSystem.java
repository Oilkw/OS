

package pryaniki.util.config;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import pryaniki.util.config.impl.ConfigFileHandler;
import pryaniki.util.config.impl.ConfigPath;
import pryaniki.util.config.impl.ConfigSerializer;
import pryaniki.util.config.impl.autosaver.ConfigAutoSaver;
import pryaniki.util.config.impl.consolelogger.Logger;

public class ConfigSystem {
    private static ConfigSystem instance;
    private final ConfigSerializer serializer;
    private final ConfigFileHandler fileHandler;
    private final ConfigAutoSaver autoSaver;
    private final AtomicBoolean initialized;
    private final AtomicBoolean saving;
    private final AtomicBoolean dirty;

    public ConfigSystem() {
        instance = this;
        this.serializer = new ConfigSerializer();
        this.fileHandler = new ConfigFileHandler();
        this.autoSaver = new ConfigAutoSaver(this::save);
        this.initialized = new AtomicBoolean(false);
        this.saving = new AtomicBoolean(false);
        this.dirty = new AtomicBoolean(false);
    }

    public static ConfigSystem getInstance() {
        return instance;
    }

    public void init() {
        if (this.initialized.compareAndSet(false, true)) {
            ConfigPath.init();
            this.fileHandler.createDirectories();
            this.load();
            this.autoSaver.start();
            this.registerShutdownHook();
            Logger.success("AutoConfiguration: System initialized!");
        }
    }

    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Logger.info("AutoConfiguration: Shutdown detected, saving...");
            this.shutdown();
        }, "pryaniki-ConfigShutdown"));
    }

    public void save() {
        if (!this.initialized.get()) {
            return;
        }
        if (!this.dirty.get()) {
            return;
        }
        if (!this.saving.compareAndSet(false, true)) {
            return;
        }
        try {
            String data = this.serializer.serialize();
            boolean success = this.fileHandler.write(data);
            if (success) {
                this.dirty.set(false);
                Logger.success("AutoConfiguration: autoconfig.json saved successfully!");
            } else {
                Logger.error("AutoConfiguration: autoconfig.json save failed!");
            }
        }
        catch (Exception e) {
            Logger.error("AutoConfiguration: Save error! " + e.getMessage());
        }
        finally {
            this.saving.set(false);
        }
    }

    public CompletableFuture<Void> saveAsync() {
        return CompletableFuture.runAsync(this::save);
    }

    public void load() {
        if (!this.fileHandler.exists()) {
            Logger.info("AutoConfiguration: No config found, creating new...");
            this.dirty.set(true);
            this.save();
            return;
        }
        try {
            String data = this.fileHandler.read();
            if (data != null && !data.isEmpty()) {
                this.serializer.deserialize(data);
                this.dirty.set(false);
                Logger.success("AutoConfiguration: autoconfig.json loaded successfully!");
            }
        }
        catch (Exception e) {
            Logger.error("AutoConfiguration: Load error! " + e.getMessage());
        }
    }

    public void markDirty() {
        if (!this.initialized.get()) {
            return;
        }
        this.dirty.set(true);
    }

    public void shutdown() {
        if (!this.initialized.get()) {
            return;
        }
        this.autoSaver.shutdown();
        this.dirty.set(true);
        this.save();
        Logger.success("AutoConfiguration: Shutdown complete!");
    }

    public void reload() {
        this.load();
        Logger.success("AutoConfiguration: Config reloaded!");
    }

    public void loadSpecificFile(Path filePath) {
        try {
            String data = this.fileHandler.readSpecificFile(filePath);
            if (data != null && !data.isEmpty()) {
                this.serializer.deserialize(data);
                this.dirty.set(false);
                Logger.success("AutoConfiguration: Config file loaded successfully!");
            }
        }
        catch (Exception e) {
            Logger.error("AutoConfiguration: Load specific file error! " + e.getMessage());
        }
    }

    public boolean isInitialized() {
        return this.initialized.get();
    }

    public boolean isSaving() {
        return this.saving.get();
    }

    public boolean isDirty() {
        return this.dirty.get();
    }

    public ConfigAutoSaver getAutoSaver() {
        return this.autoSaver;
    }
}


