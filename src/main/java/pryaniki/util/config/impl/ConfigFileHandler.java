

package pryaniki.util.config.impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import pryaniki.util.config.impl.ConfigPath;
import pryaniki.util.config.impl.consolelogger.Logger;

public class ConfigFileHandler {
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public void createDirectories() {
        try {
            Files.createDirectories(ConfigPath.getConfigDirectory(), new FileAttribute[0]);
        }
        catch (IOException e) {
            Logger.error("AutoConfiguration: Failed to create directories!");
        }
    }

    


    public boolean write(String content) {
        this.lock.writeLock().lock();
        try {
            Path configFile = ConfigPath.getConfigFile();
            Path tempFile = configFile.resolveSibling(String.valueOf(configFile.getFileName()) + ".tmp");
            Files.writeString(tempFile, (CharSequence)content, StandardCharsets.UTF_8, new OpenOption[0]);
            Files.move(tempFile, configFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            boolean bl = true;
            return bl;
        }
        catch (IOException e) {
            Logger.error("AutoConfiguration: Write failed! " + e.getMessage());
            e.printStackTrace();
            boolean bl = false;
            return bl;
        }
        finally {
            this.lock.writeLock().unlock();
        }
    }

    public String read() {
        this.lock.readLock().lock();
        try {
            Path configFile = ConfigPath.getConfigFile();
            if (!Files.exists(configFile, new LinkOption[0])) {
                String string = null;
                return string;
            }
            String string = Files.readString(configFile, StandardCharsets.UTF_8);
            return string;
        }
        catch (IOException e) {
            Logger.error("AutoConfiguration: Read failed! " + e.getMessage());
            e.printStackTrace();
            String string = null;
            return string;
        }
        finally {
            this.lock.readLock().unlock();
        }
    }

    public boolean exists() {
        return Files.exists(ConfigPath.getConfigFile(), new LinkOption[0]);
    }

    public String readSpecificFile(Path filePath) {
        this.lock.readLock().lock();
        try {
            if (!Files.exists(filePath, new LinkOption[0])) {
                return null;
            }
            return Files.readString(filePath, StandardCharsets.UTF_8);
        }
        catch (IOException e) {
            Logger.error("AutoConfiguration: Read specific file failed! " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        finally {
            this.lock.readLock().unlock();
        }
    }
}


