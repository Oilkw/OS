

package pryaniki.util.session;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

public class SessionChanger {
    private static Consumer<Session> sessionSetter;

    public static void setSessionSetter(Consumer<Session> setter) {
        sessionSetter = setter;
    }

    public static void changeUsername(String newUsername) {
        if (sessionSetter == null || newUsername == null || newUsername.isEmpty()) {
            return;
        }
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + newUsername).getBytes());
        Session newSession = new Session(newUsername, uuid, "", Optional.empty(), Optional.empty());
        sessionSetter.accept(newSession);
    }

    public static String getCurrentUsername() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSession() != null) {
            return mc.getSession().getUsername();
        }
        return "";
    }
}


