package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(HandledScreen.class)
public abstract class ItemStackTooltipMixin {

    @Shadow protected Slot focusedSlot;

    private static final Pattern DIGITS = Pattern.compile("([1-9]\\d{0,2}(?:[.,]\\d{3})*)");

    @Inject(method = "render", at = @At("TAIL"))
    private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(mc.currentScreen instanceof GenericContainerScreen screen)) return;

        String title = screen.getTitle().getString().toLowerCase();
        if (!title.contains("аукцион") && !title.contains("рынок")
                && !title.contains("auction") && !title.contains("market")) return;

        if (focusedSlot == null || !focusedSlot.hasStack()) return;
        ItemStack stack = focusedSlot.getStack();
        if (stack.isEmpty()) return;

        int count = stack.getCount();
        if (count <= 1) return;

        var lore = stack.get(DataComponentTypes.LORE);
        if (lore == null || lore.lines().isEmpty()) return;

        int price = -1;
        for (Text line : lore.lines()) {
            String raw = line.getString();
            if (!raw.toLowerCase().contains("цена")) continue;
            int colon = raw.indexOf(':');
            if (colon < 0) continue;

            String after = raw.substring(colon + 1);
            int start = 0;
            while (start < after.length() && !Character.isDigit(after.charAt(start))) start++;
            if (start >= after.length()) continue;

            Matcher m = DIGITS.matcher(after.substring(start));
            if (!m.find()) continue;
            try {
                price = Integer.parseInt(m.group(1).replaceAll("[.,]", ""));
                break;
            } catch (NumberFormatException ignored) {}
        }
        if (price <= 0) return;

        long perItem = (long) Math.ceil((double) price / count);
        String label = "Цена за штуку: §a" + formatNumber(perItem);

        TextRenderer tr = mc.textRenderer;
        int w = tr.getWidth(label);
        int x = mouseX + 12;
        int y = mouseY + 14;

        if (x + w + 4 > mc.getWindow().getScaledWidth()) x = mouseX - w - 16;
        if (y + 12 > mc.getWindow().getScaledHeight()) y = mouseY - 20;

        context.fill(x - 3, y - 2, x + w + 3, y + 10, 0xF0100010);
        context.fill(x - 4, y - 2, x - 3, y + 10, 0xFF5000FF);
        context.drawTextWithShadow(tr, "§7" + label, x, y, 0xFFFFFF);
    }

    private static String formatNumber(long n) {
        String raw = String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        int off = raw.length() % 3;
        if (off > 0) sb.append(raw, 0, off);
        for (int i = off; i < raw.length(); i += 3) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(raw, i, i + 3);
        }
        return sb.toString();
    }
}
