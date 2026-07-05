

package pryaniki.util.config.impl.friend;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import pryaniki.util.config.impl.consolelogger.Logger;
import pryaniki.util.repository.friend.FriendUtils;

public class FriendConfig {
    private static FriendConfig instance;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path configPath;

    private FriendConfig() {
        Path configDir = Paths.get("pryaniki", "configs");
        try {
            Files.createDirectories(configDir, new FileAttribute[0]);
        }
        catch (IOException iOException) {
            
        }
        this.configPath = configDir.resolve("friends.json");
    }

    public static FriendConfig getInstance() {
        if (instance == null) {
            instance = new FriendConfig();
        }
        return instance;
    }

    public void save() {
        try {
            JsonArray array = new JsonArray();
            for (String name : FriendUtils.getFriendNames()) {
                array.add(name);
            }
            Files.writeString(this.configPath, (CharSequence)this.gson.toJson((JsonElement)array), StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException e) {
            Logger.error("FriendConfig: Save failed! " + e.getMessage());
        }
    }

    public void load() {
        try {
            if (!Files.exists(this.configPath, new LinkOption[0])) {
                return;
            }
            String json = Files.readString(this.configPath, StandardCharsets.UTF_8);
            JsonArray array = JsonParser.parseString((String)json).getAsJsonArray();
            ArrayList<String> names = new ArrayList<String>();
            array.forEach(element -> names.add(element.getAsString()));
            FriendUtils.setFriends(names);
            Logger.success("FriendConfig: friends.json loaded successfully!");
        }
        catch (Exception e) {
            Logger.error("FriendConfig: Load failed! " + e.getMessage());
        }
    }
}


