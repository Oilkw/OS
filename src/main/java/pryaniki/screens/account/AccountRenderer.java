package pryaniki.screens.account;

import java.util.List;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pryaniki.util.ColorUtil;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;

public class AccountRenderer {


    private static final int C_HEADER_TL  = 0x141A27;
    private static final int C_HEADER_TR  = 0x182030;
    private static final int C_HEADER_BL  = 0x101520;
    private static final int C_BG_TL      = 0x0D1018;
    private static final int C_BG_TR      = 0x101420;
    private static final int C_BG_BL      = 0x080C12;
    private static final int C_OUTLINE    = 0x253648;
    private static final int C_ACCENT_TL  = 0x142238;
    private static final int C_ACCENT_TR  = 0x1A2C48;
    private static final int C_ACCENT_BL  = 0x0E1A2C;
    private static final int C_RED_TL     = 0x2A1010;
    private static final int C_RED_TR     = 0x2E1414;
    private static final int C_RED_BL     = 0x200C0C;
    private static final int C_RED_OUT    = 0x5A2A2A;


    public static final float PANEL_W = 280f;
    public static final float PANEL_H = 220f;



    /**
     * Renders the full alt-manager panel centred at (panelX, panelY).
     */
    public void renderPanel(float panelX, float panelY, float alpha,
                            String nicknameText, boolean nickFocused,
                            String activeAccountName, String activeAccountDate, Identifier activeAccountSkin,
                            List<AccountEntry> accounts, float scrollOffset,
                            float mouseX, float mouseY, long currentTime,
                            int guiScale) {

        float w = PANEL_W;
        float h = PANEL_H;
        float x = panelX;
        float y = panelY;

        int bgAlpha      = (int)(alpha * 140f);
        int headerAlpha  = (int)(alpha * 160f);
        int outlineAlpha = (int)(alpha * 110f);
        int titleAlpha   = (int)(alpha * 255f);
        int subAlpha     = (int)(alpha * 160f);


        Render2D.blur(x, y, w, h, 15f, 8f, withAlpha(0x060810, (int)(alpha * 80f)));
        Render2D.gradientRect(x, y, w, h,
            new int[]{withAlpha(C_BG_TL, bgAlpha), withAlpha(C_BG_TR, bgAlpha),
                      withAlpha(C_BG_BL, bgAlpha), withAlpha(C_BG_BL, bgAlpha)}, 8f);


        float headerH = 26f;
        Render2D.gradientRect(x, y, w, headerH,
            new int[]{withAlpha(C_HEADER_TL, headerAlpha), withAlpha(C_HEADER_TR, headerAlpha),
                      withAlpha(C_HEADER_BL, headerAlpha), withAlpha(C_HEADER_BL, headerAlpha)},
            8f, 8f, 0f, 0f);


        Render2D.outline(x, y, w, h, 1f, withAlpha(C_OUTLINE, outlineAlpha), 8f);


        Fonts.BOLD.drawCentered("Account Manager", x + w / 2f, y + 8f, 8f, withAlpha(0xFFFFFF, titleAlpha));


        float rowY    = y + headerH + 8f;
        float fieldX  = x + 8f;
        float addBtnW = 14f;
        float rndBtnW = 30f;
        float gap     = 4f;
        float fieldW  = w - 16f - addBtnW - gap - rndBtnW - gap;
        float rowH    = 14f;

        renderNicknameField(fieldX, rowY, fieldW, rowH, alpha, nicknameText, nickFocused, currentTime);

        float addX = fieldX + fieldW + gap;
        boolean addHov = isMouseOver(mouseX, mouseY, addX, rowY, addBtnW, rowH);
        renderAddButton(addX, rowY, addBtnW, rowH, alpha, addHov, titleAlpha);

        float rndX = addX + addBtnW + gap;
        boolean rndHov = isMouseOver(mouseX, mouseY, rndX, rowY, rndBtnW, rowH);
        renderSmallButton(rndX, rowY, rndBtnW, rowH, alpha, rndHov, "Rand", titleAlpha, false);


        float listY  = rowY + rowH + 6f;
        float listH  = h - (listY - y) - 30f;
        float listW  = w - 16f;
        float listX  = x + 8f;

        renderAccountList(listX, listY, listW, listH, alpha, accounts, scrollOffset,
                          mouseX, mouseY, guiScale);


        float btnY   = y + h - 22f;
        float btnH   = 16f;
        float loginW = w - 16f - 40f - gap;
        float backW  = 40f;


        boolean loginHov = isMouseOver(mouseX, mouseY, x + 8f, btnY, loginW, btnH);
        String loginLabel = activeAccountName.isEmpty() ? "Select account" : "Login: " + activeAccountName;
        renderWideButton(x + 8f, btnY, loginW, btnH, alpha, loginHov, loginLabel, titleAlpha, false);


        boolean backHov = isMouseOver(mouseX, mouseY, x + 8f + loginW + gap, btnY, backW, btnH);
        renderWideButton(x + 8f + loginW + gap, btnY, backW, btnH, alpha, backHov, "Back", titleAlpha, true);
    }



    private void renderAccountList(float x, float y, float w, float h, float alpha,
                                   List<AccountEntry> accounts, float scrollOffset,
                                   float mouseX, float mouseY, int guiScale) {
        int titleAlpha = (int)(alpha * 255f);
        float cardW    = (w - 5f) / 2f;
        float cardH    = 36f;
        float cardGap  = 5f;

        Scissor.enable(x, y, w, h, guiScale);
        for (int i = 0; i < accounts.size(); i++) {
            int col = i % 2;
            int row = i / 2;
            float cx = x + col * (cardW + cardGap);
            float cy = y + row * (cardH + cardGap) - scrollOffset;
            if (cy + cardH < y - 5f || cy > y + h + 5f) continue;
            renderAccountCard(cx, cy, cardW, cardH, accounts.get(i), alpha, mouseX, mouseY, y, h);
        }
        Scissor.disable();

        if (accounts.isEmpty()) {
            int subAlpha = (int)(alpha * 140f);
            Fonts.REGULARNEW.drawCentered("No accounts added",
                x + w / 2f, y + h / 2f, 5.5f, withAlpha(0x607080, subAlpha));
        }
    }

    private void renderAccountCard(float x, float y, float w, float h, AccountEntry account,
                                   float alpha, float mouseX, float mouseY,
                                   float listY, float listH) {
        boolean hov = isMouseOver(mouseX, mouseY, x, y, w, h) && mouseY >= listY && mouseY <= listY + listH;
        int cardAlpha = hov ? (int)(alpha * 170f) : (int)(alpha * 120f);
        int titleAlpha = (int)(alpha * 255f);

        int tl = withAlpha(hov ? 0x1A2438 : 0x121C2C, cardAlpha);
        int tr = withAlpha(hov ? 0x1E2A42 : 0x162040, cardAlpha);
        int bl = withAlpha(hov ? 0x101A2C : 0x0E1828, cardAlpha);
        Render2D.gradientRect(x, y, w, h, new int[]{tl, tr, bl, bl}, 5f);
        Render2D.outline(x, y, w, h, 0.5f, withAlpha(C_OUTLINE, (int)(alpha * 80f)), 5f);


        float faceSize = 22f;
        float faceX = x + 6f;
        float faceY = y + (h - faceSize) / 2f;
        Identifier skin = SkinManager.getSkin(account.getName());
        drawPlayerFace(skin, faceX, faceY, faceSize, withAlpha(0xFFFFFF, titleAlpha));


        float textX = faceX + faceSize + 5f;
        float nameY = faceY + 2f;
        String displayName = account.getName();
        float maxW = w - faceSize - 38f;
        if (Fonts.TEST.getWidth(displayName, 6.5f) > maxW) {
            while (Fonts.TEST.getWidth(displayName + "...", 6.5f) > maxW && displayName.length() > 2)
                displayName = displayName.substring(0, displayName.length() - 1);
            displayName += "...";
        }
        Fonts.TEST.draw(displayName, textX, nameY, 6.5f, withAlpha(0xFFFFFF, titleAlpha));
        Fonts.TEST.draw(account.getDate(), textX, nameY + 9f, 4.5f, withAlpha(0x607080, titleAlpha));


        float btnSz  = 10f;
        float btnY   = y + h - btnSz - 4f;
        float delX   = x + w - btnSz - 4f;
        float pinX   = delX - btnSz - 3f;

        boolean pinHov = isMouseOver(mouseX, mouseY, pinX, btnY, btnSz, btnSz) && mouseY >= listY && mouseY <= listY + listH;
        boolean delHov = isMouseOver(mouseX, mouseY, delX, btnY, btnSz, btnSz) && mouseY >= listY && mouseY <= listY + listH;

        int pinAlpha = pinHov ? (int)(alpha * 220f) : (int)(alpha * 150f);
        int pinBg = account.isPinned() ? withAlpha(0x4A3800, pinAlpha) : withAlpha(0x1A2030, pinAlpha);
        int pinOut = account.isPinned() ? withAlpha(0xD4A000, (int)(alpha * 180f)) : withAlpha(C_OUTLINE, (int)(alpha * 80f));
        Render2D.rect(pinX, btnY, btnSz, btnSz, pinBg, 2.5f);
        Render2D.outline(pinX, btnY, btnSz, btnSz, 0.5f, pinOut, 2.5f);
        int pinIcon = account.isPinned() ? withAlpha(0xFFCC00, titleAlpha) : withAlpha(0x8090A0, titleAlpha);
        Fonts.MAINMENUSCREEN.drawCentered("c", pinX + btnSz / 2f, btnY + 0.5f, 8f, pinIcon);

        int delAlpha = delHov ? (int)(alpha * 220f) : (int)(alpha * 150f);
        int delBg = withAlpha(delHov ? 0x3A1010 : 0x1A2030, delAlpha);
        Render2D.rect(delX, btnY, btnSz, btnSz, delBg, 2.5f);
        Render2D.outline(delX, btnY, btnSz, btnSz, 0.5f, withAlpha(delHov ? C_RED_OUT : C_OUTLINE, (int)(alpha * 80f)), 2.5f);
        int delIcon = withAlpha(delHov ? 0xFF7070 : 0x8090A0, titleAlpha);
        Fonts.GUI_ICONS.drawCentered("O", delX + btnSz / 2f, btnY + 0f, 10f, delIcon);
    }



    private void renderNicknameField(float x, float y, float w, float h, float alpha,
                                     String text, boolean focused, long currentTime) {
        int titleAlpha = (int)(alpha * 255f);
        int bgAlpha    = (int)(alpha * 180f);
        int outAlpha   = focused ? (int)(alpha * 200f) : (int)(alpha * 80f);
        Render2D.gradientRect(x, y, w, h,
            new int[]{withAlpha(0x0C1018, bgAlpha), withAlpha(0x0E1420, bgAlpha),
                      withAlpha(0x080C12, bgAlpha), withAlpha(0x080C12, bgAlpha)}, 3f);
        Render2D.outline(x, y, w, h, 0.5f,
            focused ? withAlpha(0x3A6EAA, outAlpha) : withAlpha(C_OUTLINE, outAlpha), 3f);
        String display = text.isEmpty() && !focused ? "Enter nickname..." : text;
        int textCol = text.isEmpty() && !focused ? withAlpha(0x506070, titleAlpha) : withAlpha(0xD0E0F0, titleAlpha);
        Fonts.TEST.draw(display, x + 4f, y + 4f, 5.5f, textCol);
        if (focused && currentTime / 500L % 2L == 0L) {
            float cx = x + 4f + Fonts.TEST.getWidth(text, 5.5f);
            Render2D.rect(cx, y + 3f, 0.5f, h - 6f, withAlpha(0xD0E0F0, titleAlpha));
        }
    }

    private void renderAddButton(float x, float y, float w, float h, float alpha,
                                 boolean hovered, int titleAlpha) {
        int a = hovered ? (int)(alpha * 200f) : (int)(alpha * 150f);
        int bg = withAlpha(hovered ? C_ACCENT_TL : 0x141C2C, a);
        Render2D.rect(x, y, w, h, bg, 3f);
        Render2D.outline(x, y, w, h, 0.5f, withAlpha(C_OUTLINE, (int)(alpha * 100f)), 3f);
        float cx = x + w / 2f, cy = y + h / 2f, ps = 5f, pt = 1.2f;
        Render2D.rect(cx - ps / 2f, cy - pt / 2f, ps, pt, withAlpha(0xFFFFFF, titleAlpha), 0.5f);
        Render2D.rect(cx - pt / 2f, cy - ps / 2f, pt, ps, withAlpha(0xFFFFFF, titleAlpha), 0.5f);
    }

    private void renderSmallButton(float x, float y, float w, float h, float alpha,
                                   boolean hovered, String label, int titleAlpha, boolean danger) {
        int a = hovered ? (int)(alpha * 200f) : (int)(alpha * 150f);
        int bg = danger
            ? withAlpha(hovered ? C_RED_TL : 0x1A1010, a)
            : withAlpha(hovered ? C_ACCENT_TL : 0x141C2C, a);
        int out = danger
            ? withAlpha(hovered ? C_RED_OUT : C_OUTLINE, (int)(alpha * 100f))
            : withAlpha(C_OUTLINE, (int)(alpha * 100f));
        Render2D.rect(x, y, w, h, bg, 3f);
        Render2D.outline(x, y, w, h, 0.5f, out, 3f);
        int textCol = danger
            ? withAlpha(hovered ? 0xFF8080 : 0xC09090, titleAlpha)
            : withAlpha(hovered ? 0xFFFFFF : 0xA0B8D0, titleAlpha);
        float lw = Fonts.REGULARNEW.getWidth(label, 5.5f);
        Fonts.REGULARNEW.draw(label, x + (w - lw) / 2f, y + (h - Fonts.REGULARNEW.getHeight(5.5f)) / 2f, 5.5f, textCol);
    }

    private void renderWideButton(float x, float y, float w, float h, float alpha,
                                  boolean hovered, String label, int titleAlpha, boolean danger) {
        int a = hovered ? (int)(alpha * 200f) : (int)(alpha * 150f);
        int tl, tr, bl;
        int out;
        if (danger) {
            tl = withAlpha(hovered ? C_RED_TL : 0x1A1010, a);
            tr = withAlpha(hovered ? C_RED_TR : 0x1E1414, a);
            bl = withAlpha(hovered ? C_RED_BL : 0x140C0C, a);
            out = withAlpha(hovered ? C_RED_OUT : C_OUTLINE, (int)(alpha * 110f));
        } else {
            tl = withAlpha(hovered ? C_ACCENT_TL : C_HEADER_TL, a);
            tr = withAlpha(hovered ? C_ACCENT_TR : C_HEADER_TR, a);
            bl = withAlpha(hovered ? C_ACCENT_BL : C_HEADER_BL, a);
            out = withAlpha(C_OUTLINE, (int)(alpha * 110f));
        }
        Render2D.gradientRect(x, y, w, h, new int[]{tl, tr, bl, bl}, 5f);
        Render2D.outline(x, y, w, h, 0.5f, out, 5f);
        int textCol = danger
            ? withAlpha(hovered ? 0xFF8080 : 0xC09090, titleAlpha)
            : withAlpha(hovered ? 0xFFFFFF : 0xC0D8F0, titleAlpha);
        float lw = Fonts.REGULARNEW.getWidth(label, 6f);
        float lh = Fonts.REGULARNEW.getHeight(6f);
        Fonts.REGULARNEW.draw(label, x + (w - lw) / 2f, y + (h - lh) / 2f, 6f, textCol);
    }



    public void drawPlayerFace(Identifier skin, float x, float y, float size, int color) {
        Render2D.texture(skin, x, y, size, size, 0.125f, 0.125f, 0.25f, 0.25f, color, 0f, 3f);
        float hs = size * 1.12f;
        float ho = (hs - size) / 2f;
        Render2D.texture(skin, x - ho, y - ho, hs, hs, 0.625f, 0.125f, 0.75f, 0.25f, color, 0f, 3f);
    }



    public boolean isMouseOver(float mouseX, float mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    public int withAlpha(int color, int alpha) {
        return (color & 0xFFFFFF) | (MathHelper.clamp(alpha, 0, 255) << 24);
    }
}
