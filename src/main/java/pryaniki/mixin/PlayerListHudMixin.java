

package pryaniki.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={PlayerListHud.class})
public class PlayerListHudMixin {
    private static final Pattern VANISH_MARK_PATTERN = Pattern.compile("\\[\\s*V\\s*\\]", 2);

    @Inject(method={"collectPlayerEntries"}, at={@At(value="RETURN")}, cancellable=true)
    private void hideVanishedEntries(CallbackInfoReturnable<List<PlayerListEntry>> cir) {
        List<PlayerListEntry> originalList = cir.getReturnValue();
        if (originalList == null || originalList.isEmpty()) {
            return;
        }
        ArrayList<PlayerListEntry> filtered = new ArrayList<PlayerListEntry>(originalList.size());
        for (PlayerListEntry entry : originalList) {
            String visibleName;
            Matcher matcher;
            if (entry == null || (matcher = VANISH_MARK_PATTERN.matcher(visibleName = entry.getDisplayName() != null ? entry.getDisplayName().getString() : (entry.getProfile() != null ? entry.getProfile().name() : ""))).find()) continue;
            filtered.add(entry);
        }
        cir.setReturnValue(filtered);
    }
}



