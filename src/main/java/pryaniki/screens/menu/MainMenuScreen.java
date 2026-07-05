

package pryaniki.screens.menu;

import java.awt.Color;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pryaniki.Initialization;
import pryaniki.screens.account.AccountEntry;
import pryaniki.screens.account.AccountRenderer;
import pryaniki.util.config.impl.account.AccountConfig;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.session.SessionChanger;
import pryaniki.util.sounds.SoundManager;

public class MainMenuScreen
extends Screen {
    private static final Identifier STEVE_SKIN = Identifier.of((String)"minecraft", (String)"textures/entity/player/wide/steve.png");
    private static final float FIXED_GUI_SCALE = 2.0f;
    private static final int BUTTON_SIZE = 42;
    private static final int BUTTON_SPACING = 16;
    private static final float BLUR_RADIUS = 15.0f;
    private static final float OUTLINE_THICKNESS = 1.0f;
    private static final String[] BUTTON_ICONS = new String[]{"a", "b", "x", "s", "i"};
    private static final String[] BUTTON_LABELS = new String[]{"Singleplayer", "Multiplayer", "Accounts", "Options", "Quit Game"};
    private static final float BUTTON_WIDTH = 220.0f;
    private static final float BUTTON_HEIGHT = 24.0f;
    private static final float BUTTON_VERT_SPACING = 4.0f;
    private static final float LEFT_PANEL_WIDTH = 100.0f;
    private static final float LEFT_PANEL_TOP_HEIGHT = 100.0f;
    private static final float LEFT_PANEL_BOTTOM_HEIGHT = 58.0f;
    private static final float RIGHT_PANEL_WIDTH = 300.0f;
    private static final float RIGHT_PANEL_HEIGHT = 165.0f;
    private static final float GAP = 5.0f;
    private static final long UNLOCK_FADE_DURATION = 300L;
    private static final long MENU_APPEAR_DURATION = 800L;
    private static final long MENU_APPEAR_DELAY = 200L;
    private static final long VIEW_FADE_OUT_DURATION = 200L;
    private static final long VIEW_FADE_IN_DURATION = 250L;
    private static final float SLIDE_DISTANCE = 40.0f;
    private static final float ZOOM_INITIAL = 1.08f;
    private static final float ZOOM_NORMAL = 1.0f;
    private static final float ZOOM_SPEED = 3.0f;
    private View currentView = View.MAIN_MENU;
    private View targetView = View.MAIN_MENU;
    private TransitionPhase transitionPhase = TransitionPhase.NONE;
    private long transitionStart = 0L;
    private long screenStartTime = 0L;
    private boolean initialized = false;
    private long lastRenderTime = 0L;
    private float[] buttonScales = new float[5];
    private float[] buttonHoverProgress = new float[5];
    private int hoveredButton = -1;
    private float exitButtonRedProgress = 0.0f;
    private boolean welcomeSoundPlayed = false;
    private boolean isUnlocked = false;
    private long unlockTime = 0L;
    private float unlockTextPulse = 0.0f;
    private float currentZoom = 1.08f;
    private float targetZoom = 1.08f;
    private final AccountRenderer accountRenderer;
    private final AccountConfig accountConfig;
    private String nicknameText = "";
    private boolean nicknameFieldFocused = false;
    private float scrollOffset = 0.0f;
    private float targetScrollOffset = 0.0f;

    public MainMenuScreen() {
        super((Text)Text.literal((String)"Main Menu"));
        for (int i = 0; i < 5; ++i) {
            this.buttonScales[i] = 1.0f;
            this.buttonHoverProgress[i] = 0.0f;
        }
        this.accountRenderer = new AccountRenderer();
        this.accountConfig = AccountConfig.getInstance();
        this.accountConfig.load();
    }

    protected void init() {
        this.initialized = false;

        if (!this.isUnlocked) {
            this.isUnlocked = true;
            this.unlockTime = Util.getMeasuringTimeMs();
            this.targetZoom = 1.0f;
        }
    }

    private int getFixedScaledWidth() {
        return (int)Math.ceil((double)this.client.getWindow().getFramebufferWidth() / 2.0);
    }

    private int getFixedScaledHeight() {
        return (int)Math.ceil((double)this.client.getWindow().getFramebufferHeight() / 2.0);
    }

    private float getScaleMultiplier() {
        float currentScale = this.client.getWindow().getScaleFactor();
        return currentScale / 2.0f;
    }

    private float toFixedCoord(double coord) {
        float currentScale = this.client.getWindow().getScaleFactor();
        return (float)(coord * (double)currentScale / 2.0);
    }

    private void unlock() {
        if (!this.isUnlocked) {
            this.isUnlocked = true;
            this.unlockTime = Util.getMeasuringTimeMs();
            this.targetZoom = 1.0f;
        }
    }

    private float getUnlockTextAlpha(long currentTime) {
        if (!this.isUnlocked) {
            return 1.0f;
        }
        long elapsed = currentTime - this.unlockTime;
        return 1.0f - MathHelper.clamp((float)((float)elapsed / 300.0f), (float)0.0f, (float)1.0f);
    }

    private float getMenuProgress(long currentTime) {
        if (!this.isUnlocked) {
            return 0.0f;
        }
        long elapsed = currentTime - this.unlockTime - 200L;
        if (elapsed < 0L) {
            return 0.0f;
        }
        return MathHelper.clamp((float)((float)elapsed / 800.0f), (float)0.0f, (float)1.0f);
    }

    private float easeOutCubic(float x) {
        return 1.0f - (float)Math.pow(1.0f - x, 3.0);
    }

    private float easeInCubic(float x) {
        return x * x * x;
    }

    private float easeOutQuart(float x) {
        return 1.0f - (float)Math.pow(1.0f - x, 4.0);
    }

    private void switchToView(View view) {
        if (this.currentView != view && this.transitionPhase == TransitionPhase.NONE) {
            this.targetView = view;
            this.transitionPhase = TransitionPhase.FADE_OUT;
            this.transitionStart = Util.getMeasuringTimeMs();
        }
    }

    private void updateTransition(long currentTime) {
        if (this.transitionPhase == TransitionPhase.NONE) {
            return;
        }
        long elapsed = currentTime - this.transitionStart;
        if (this.transitionPhase == TransitionPhase.FADE_OUT) {
            if (elapsed >= 200L) {
                this.currentView = this.targetView;
                this.transitionPhase = TransitionPhase.FADE_IN;
                this.transitionStart = currentTime;
            }
        } else if (this.transitionPhase == TransitionPhase.FADE_IN && elapsed >= 250L) {
            this.transitionPhase = TransitionPhase.NONE;
        }
    }

    private float getMainMenuAlpha(long currentTime) {
        if (this.currentView == View.ALT_SCREEN && this.transitionPhase == TransitionPhase.NONE) {
            return 0.0f;
        }
        if (this.currentView == View.MAIN_MENU && this.transitionPhase == TransitionPhase.NONE) {
            return 1.0f;
        }
        long elapsed = currentTime - this.transitionStart;
        if (this.transitionPhase == TransitionPhase.FADE_OUT) {
            if (this.currentView == View.MAIN_MENU) {
                return 1.0f - this.easeInCubic(MathHelper.clamp((float)((float)elapsed / 200.0f), (float)0.0f, (float)1.0f));
            }
            return 0.0f;
        }
        if (this.transitionPhase == TransitionPhase.FADE_IN) {
            if (this.currentView == View.MAIN_MENU) {
                return this.easeOutCubic(MathHelper.clamp((float)((float)elapsed / 250.0f), (float)0.0f, (float)1.0f));
            }
            return 0.0f;
        }
        return this.currentView == View.MAIN_MENU ? 1.0f : 0.0f;
    }

    private float getAltScreenAlpha(long currentTime) {
        if (this.currentView == View.MAIN_MENU && this.transitionPhase == TransitionPhase.NONE) {
            return 0.0f;
        }
        if (this.currentView == View.ALT_SCREEN && this.transitionPhase == TransitionPhase.NONE) {
            return 1.0f;
        }
        long elapsed = currentTime - this.transitionStart;
        if (this.transitionPhase == TransitionPhase.FADE_OUT) {
            if (this.currentView == View.ALT_SCREEN) {
                return 1.0f - this.easeInCubic(MathHelper.clamp((float)((float)elapsed / 200.0f), (float)0.0f, (float)1.0f));
            }
            return 0.0f;
        }
        if (this.transitionPhase == TransitionPhase.FADE_IN) {
            if (this.currentView == View.ALT_SCREEN) {
                return this.easeOutCubic(MathHelper.clamp((float)((float)elapsed / 250.0f), (float)0.0f, (float)1.0f));
            }
            return 0.0f;
        }
        return this.currentView == View.ALT_SCREEN ? 1.0f : 0.0f;
    }

    private void drawBackground(float zoom) {
        int w = this.getFixedScaledWidth();
        int h = this.getFixedScaledHeight();
        int top    = 0xFF0A0C14;
        int bottom = 0xFF050608;
        Render2D.gradientRect(0, 0, w, h, new int[]{top, top, bottom, bottom}, 0f);
    }

    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        long currentTime = Util.getMeasuringTimeMs();
        if (!this.initialized) {
            this.screenStartTime = currentTime;
            this.lastRenderTime = currentTime;
            this.initialized = true;
        }
        float deltaTime = (float)(currentTime - this.lastRenderTime) / 1000.0f;
        this.lastRenderTime = currentTime;
        deltaTime = MathHelper.clamp((float)deltaTime, (float)0.0f, (float)0.1f);
        this.updateTransition(currentTime);
        this.unlockTextPulse += deltaTime * 3.0f;
        this.currentZoom = MathHelper.lerp((float)(deltaTime * 3.0f), (float)this.currentZoom, (float)this.targetZoom);
        float scrollSpeed = 12.0f;
        float scrollDiff = this.targetScrollOffset - this.scrollOffset;
        this.scrollOffset += scrollDiff * Math.min(1.0f, deltaTime * scrollSpeed);
        if (Math.abs(scrollDiff) < 0.1f) {
            this.scrollOffset = this.targetScrollOffset;
        }
        float unlockTextAlpha = this.getUnlockTextAlpha(currentTime);
        float menuProgress = this.easeOutQuart(this.getMenuProgress(currentTime));
        float mainAlpha = this.getMainMenuAlpha(currentTime);
        float altAlpha = this.getAltScreenAlpha(currentTime);
        if (!this.welcomeSoundPlayed && menuProgress > 0.1f) {
            SoundManager.playSoundDirect(SoundManager.WELCOME, 1.0f, 1.0f);
            this.welcomeSoundPlayed = true;
        }
        float scaledMouseX = this.toFixedCoord(mouseX);
        float scaledMouseY = this.toFixedCoord(mouseY);
        int fixedWidth = this.getFixedScaledWidth();
        int fixedHeight = this.getFixedScaledHeight();
        boolean canInteractMain = this.currentView == View.MAIN_MENU && this.transitionPhase == TransitionPhase.NONE && menuProgress > 0.8f;
        boolean canInteractAlt = this.currentView == View.ALT_SCREEN && this.transitionPhase == TransitionPhase.NONE;
        this.hoveredButton = canInteractMain ? this.getHoveredButton(scaledMouseX, scaledMouseY, fixedWidth, fixedHeight, menuProgress) : -1;
        this.updateButtonAnimations(deltaTime);
        Render2D.beginOverlay();
        this.drawBackground(this.currentZoom);
        if (mainAlpha > 0.01f) {
            this.renderMainMenuContent(fixedWidth, fixedHeight, scaledMouseX, scaledMouseY, menuProgress, mainAlpha, unlockTextAlpha, currentTime);
        }
        if (altAlpha > 0.01f) {
            this.renderAltScreenContent(fixedWidth, fixedHeight, scaledMouseX, scaledMouseY, altAlpha, currentTime);
        }
        Render2D.blur(scaledMouseX, scaledMouseY, 1.0f, 1.0f, 15.0f, 1.0f, 0x00808080);
        Render2D.endOverlay();
    }

    private void renderMainMenuContent(int screenWidth, int screenHeight, float mouseX, float mouseY, float menuProgress, float alpha, float unlockTextAlpha, long currentTime) {
        float slideOffset = (1.0f - alpha) * 20.0f;
        if (unlockTextAlpha > 0.01f && alpha > 0.5f) {
            this.renderUnlockText(unlockTextAlpha * alpha, screenWidth, screenHeight);
        }
        if (menuProgress > 0.01f) {
            this.renderTime(menuProgress * alpha, screenWidth, screenHeight, menuProgress, slideOffset);
            this.renderButtons(mouseX, mouseY, menuProgress * alpha, screenWidth, screenHeight, menuProgress, slideOffset);
        }
    }

    private void renderAltScreenContent(int screenWidth, int screenHeight, float mouseX, float mouseY, float alpha, long currentTime) {
        float w = AccountRenderer.PANEL_W;
        float h = AccountRenderer.PANEL_H;
        float panelX = (float)screenWidth / 2.0f - w / 2.0f;
        float panelY = (float)screenHeight / 2.0f - h / 2.0f;
        float slideOffset = (1.0f - alpha) * 30.0f;
        panelY += slideOffset;
        List<AccountEntry> sortedAccounts = this.accountConfig.getSortedAccounts();
        this.accountRenderer.renderPanel(
            panelX, panelY, alpha,
            this.nicknameText, this.nicknameFieldFocused,
            this.accountConfig.getActiveAccountName(),
            this.accountConfig.getActiveAccountDate(),
            this.accountConfig.getActiveAccountSkin(),
            sortedAccounts, this.scrollOffset,
            mouseX, mouseY, currentTime, 2
        );
    }

    private void updateButtonAnimations(float deltaTime) {
        for (int i = 0; i < 5; ++i) {
            float targetHover = this.hoveredButton == i ? 1.0f : 0.0f;
            this.buttonHoverProgress[i] = MathHelper.lerp((float)(deltaTime * 10.0f), (float)this.buttonHoverProgress[i], (float)targetHover);
            float targetScale = this.hoveredButton == i ? 1.08f : 1.0f;
            this.buttonScales[i] = MathHelper.lerp((float)(deltaTime * 12.0f), (float)this.buttonScales[i], (float)targetScale);
        }
        float targetRed = this.hoveredButton == 4 ? 1.0f : 0.0f;
        this.exitButtonRedProgress = MathHelper.lerp((float)(deltaTime * 8.0f), (float)this.exitButtonRedProgress, (float)targetRed);
    }

    private void renderUnlockText(float opacity, int screenWidth, int screenHeight) {
        if (opacity < 0.01f) {
            return;
        }
        float centerX = (float)screenWidth / 2.0f;
        float centerY = (float)screenHeight / 2.0f;
        String text = "Press any key to continue";
        float fontSize = 14.0f;
        float pulse = (float)Math.sin(this.unlockTextPulse) * 0.15f + 0.85f;
        int textAlpha = (int)(opacity * 255.0f * pulse);
        Fonts.REGULARNEW.drawCentered(text, centerX, centerY - 5.0f, fontSize, this.withAlpha(0xFFFFFF, textAlpha));
        float arrowY = centerY + 25.0f;
        float arrowBounce = (float)Math.sin(this.unlockTextPulse * 1.5f) * 3.0f;
        int arrowAlpha = (int)(opacity * 200.0f * pulse);
        Fonts.REGULARNEW.drawCentered("▼", centerX, arrowY + arrowBounce, fontSize, this.withAlpha(0xFFFFFF, arrowAlpha));
    }

    private void renderTime(float opacity, int screenWidth, int screenHeight, float menuProgress, float extraSlideOffset) {
        float centerX = (float)screenWidth / 2.0f;
        float slideOffset = (1.0f - menuProgress) * 40.0f + extraSlideOffset;
        float centerY = (float)screenHeight / 2.0f - 75.0f + slideOffset;
        LocalTime now = LocalTime.now();
        String timeText = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        int textAlpha = (int)(opacity * 255.0f);
        float fontSize = 48.0f;
        float textHeight = Fonts.BOLD.getHeight(fontSize);
        Fonts.BOLD.drawCentered(timeText, centerX, centerY - textHeight / 2.0f, fontSize, this.withAlpha(0xFFFFFF, textAlpha));
        String dateText = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH));
        int dateAlpha = (int)(opacity * 200.0f);
        Fonts.BOLD.drawCentered(dateText, centerX, centerY + textHeight / 2.0f + 4.0f, 12.0f, this.withAlpha(0xFFFFFF, dateAlpha));
    }

    private void renderButtons(float mouseX, float mouseY, float opacity, int screenWidth, int screenHeight, float menuProgress, float extraSlideOffset) {
        float totalButtonsHeight = 5 * BUTTON_HEIGHT + 4 * BUTTON_VERT_SPACING;
        float startX = ((float)screenWidth - BUTTON_WIDTH) / 2.0f;
        float slideOffset = (1.0f - menuProgress) * 60.0f + extraSlideOffset;
        float startY = (float)screenHeight / 2.0f + 20.0f + slideOffset;
        for (int i = 0; i < 5; ++i) {
            float buttonDelay = (float)i * 0.10f;
            float buttonProgress = MathHelper.clamp((float)((menuProgress - buttonDelay) / (1.0f - buttonDelay * 0.5f)), (float)0.0f, (float)1.0f);
            float easedProgress = this.easeOutCubic(buttonProgress);
            float buttonY = startY + (float)i * (BUTTON_HEIGHT + BUTTON_VERT_SPACING);
            float buttonOpacity = opacity * easedProgress;
            this.renderRectButton(i, startX, buttonY, buttonOpacity);
        }
    }

    private void renderRectButton(int index, float x, float y, float opacity) {
        int outlineColor;
        int bgBottomRight;
        int bgBottomLeft;
        int bgTopRight;
        int bgTopLeft;
        if (opacity < 0.01f) {
            return;
        }
        float scaleVal = this.buttonScales[index];
        float hoverProgress = this.buttonHoverProgress[index];
        float w = BUTTON_WIDTH * scaleVal;
        float h = BUTTON_HEIGHT * scaleVal;
        float drawX = x + (BUTTON_WIDTH - w) / 2.0f;
        float drawY = y + (BUTTON_HEIGHT - h) / 2.0f;
        float radius = 8.0f;
        int headerAlpha = (int)(opacity * (150.0f + hoverProgress * 50.0f));
        int outlineAlpha = (int)(opacity * (150.0f + hoverProgress * 80.0f));
        int blurAlpha = (int)(opacity * 80.0f);
        int textColor;
        if (index == 4) {
            float redLerp = this.exitButtonRedProgress;
            int rBg = MathHelper.lerp((float)redLerp, (int)20, (int)42);
            int gBg = MathHelper.lerp((float)redLerp, (int)23, (int)20);
            int bBg = MathHelper.lerp((float)redLerp, (int)31, (int)20);
            bgTopLeft = this.withAlpha(rBg << 16 | gBg << 8 | bBg, headerAlpha);
            bgTopRight = this.withAlpha(rBg + 4 << 16 | gBg + 4 << 8 | bBg + 5, headerAlpha);
            bgBottomLeft = this.withAlpha(rBg - 4 << 16 | gBg - 4 << 8 | bBg - 5, headerAlpha);
            bgBottomRight = this.withAlpha(rBg << 16 | gBg << 8 | bBg, headerAlpha);
            int outR = MathHelper.lerp((float)redLerp, (int)37, (int)90);
            int outG = MathHelper.lerp((float)redLerp, (int)42, (int)58);
            int outB = MathHelper.lerp((float)redLerp, (int)54, (int)58);
            outlineColor = this.withAlpha(outR << 16 | outG << 8 | outB, outlineAlpha);
            int iconR = 255;
            int iconG = MathHelper.lerp((float)redLerp, (int)255, (int)140);
            int iconB = MathHelper.lerp((float)redLerp, (int)255, (int)140);
            textColor = this.withAlpha(iconR << 16 | iconG << 8 | iconB, (int)(opacity * 255.0f));
        } else {
            bgTopLeft = this.withAlpha(1316639, headerAlpha);
            bgTopRight = this.withAlpha(1579812, headerAlpha);
            bgBottomLeft = this.withAlpha(1053466, headerAlpha);
            bgBottomRight = this.withAlpha(1316639, headerAlpha);
            outlineColor = this.withAlpha(2435638, outlineAlpha);
            textColor = this.withAlpha(0xFFFFFF, (int)(opacity * 255.0f));
        }
        int blurTint = this.withAlpha(395280, blurAlpha);
        Render2D.blur(drawX, drawY, w, h, 15.0f, radius, blurTint);
        int[] bgColors = new int[]{bgTopLeft, bgTopRight, bgBottomRight, bgBottomLeft};
        Render2D.gradientRect(drawX, drawY, w, h, bgColors, radius);
        Render2D.outline(drawX, drawY, w, h, 1.0f, outlineColor, radius);
        String label = BUTTON_LABELS[index];
        float fontSize = 9.0f;
        float labelWidth = Fonts.REGULARNEW.getWidth(label, fontSize);
        float labelHeight = Fonts.REGULARNEW.getHeight(fontSize);
        float centerX = drawX + w / 2.0f;
        float centerY = drawY + h / 2.0f;
        Fonts.REGULARNEW.draw(label, centerX - labelWidth / 2.0f, centerY - labelHeight / 2.0f, fontSize, textColor);
    }

    private int getHoveredButton(float mouseX, float mouseY, int screenWidth, int screenHeight, float menuProgress) {
        float startX = ((float)screenWidth - BUTTON_WIDTH) / 2.0f;
        float slideOffset = (1.0f - menuProgress) * 60.0f;
        float startY = (float)screenHeight / 2.0f + 20.0f + slideOffset;
        for (int i = 0; i < 5; ++i) {
            float buttonY = startY + (float)i * (BUTTON_HEIGHT + BUTTON_VERT_SPACING);
            if (mouseX >= startX && mouseX <= startX + BUTTON_WIDTH && mouseY >= buttonY && mouseY <= buttonY + BUTTON_HEIGHT) {
                return i;
            }
        }
        return -1;
    }

    public boolean mouseClicked(Click click, boolean doubled) {
        if (this.transitionPhase != TransitionPhase.NONE) {
            return false;
        }
        float scaledMouseX = this.toFixedCoord(click.x());
        float scaledMouseY = this.toFixedCoord(click.y());
        if (this.currentView == View.MAIN_MENU) {
            if (click.button() == 0 && this.hoveredButton >= 0) {
                this.handleMainMenuButtonClick(this.hoveredButton);
                return true;
            }
        } else if (this.currentView == View.ALT_SCREEN) {
            return this.handleAltScreenClick(scaledMouseX, scaledMouseY, click);
        }
        return super.mouseClicked(click, doubled);
    }

    private void handleMainMenuButtonClick(int index) {
        switch (index) {
            case 0: {
                this.client.setScreen((Screen)new SelectWorldScreen((Screen)this));
                break;
            }
            case 1: {
                Screen screen = this.client.options.skipMultiplayerWarning ? new MultiplayerScreen((Screen)this) : new MultiplayerWarningScreen((Screen)this);
                this.client.setScreen(screen);
                break;
            }
            case 2: {
                this.switchToView(View.ALT_SCREEN);
                break;
            }
            case 3: {
                this.client.setScreen((Screen)new OptionsScreen((Screen)this, this.client.options));
                break;
            }
            case 4: {
                this.client.scheduleStop();
            }
        }
    }

    private boolean handleAltScreenClick(float mouseX, float mouseY, Click click) {
        int sw = this.getFixedScaledWidth();
        int sh = this.getFixedScaledHeight();
        float w = AccountRenderer.PANEL_W;
        float h = AccountRenderer.PANEL_H;
        float px = (float)sw / 2.0f - w / 2.0f;
        float py = (float)sh / 2.0f - h / 2.0f;

        float headerH = 26f;
        float rowY    = py + headerH + 8f;
        float fieldX  = px + 8f;
        float addBtnW = 14f;
        float rndBtnW = 30f;
        float gap     = 4f;
        float fieldW  = w - 16f - addBtnW - gap - rndBtnW - gap;
        float rowH    = 14f;


        if (this.accountRenderer.isMouseOver(mouseX, mouseY, fieldX, rowY, fieldW, rowH)) {
            this.nicknameFieldFocused = true;
            return true;
        }
        this.nicknameFieldFocused = false;


        float addX = fieldX + fieldW + gap;
        if (this.accountRenderer.isMouseOver(mouseX, mouseY, addX, rowY, addBtnW, rowH)) {
            if (!this.nicknameText.isEmpty()) {
                this.addAccount(this.nicknameText);
                this.nicknameText = "";
            }
            return true;
        }


        float rndX = addX + addBtnW + gap;
        if (this.accountRenderer.isMouseOver(mouseX, mouseY, rndX, rowY, rndBtnW, rowH)) {
            this.addAccount(this.generateRandomNickname());
            this.nicknameText = "";
            return true;
        }


        float listY = rowY + rowH + 6f;
        float listH = h - (listY - py) - 30f;
        float listW = w - 16f;
        float listX = px + 8f;
        float cardW  = (listW - 5f) / 2f;
        float cardH  = 36f;
        float cardGap = 5f;
        float btnSz  = 10f;

        List<AccountEntry> sortedAccounts = this.accountConfig.getSortedAccounts();
        if (this.accountRenderer.isMouseOver(mouseX, mouseY, listX, listY, listW, listH)) {
            for (int i = 0; i < sortedAccounts.size(); i++) {
                int col = i % 2;
                int row = i / 2;
                float cx = listX + col * (cardW + cardGap);
                float cy = listY + row * (cardH + cardGap) - this.scrollOffset;
                if (cy + cardH < listY || cy > listY + listH) continue;

                float delX  = cx + cardW - btnSz - 4f;
                float pinX  = delX - btnSz - 3f;
                float btnY  = cy + cardH - btnSz - 4f;

                if (this.accountRenderer.isMouseOver(mouseX, mouseY, pinX, btnY, btnSz, btnSz)) {
                    AccountEntry entry = sortedAccounts.get(i);
                    entry.togglePinned();
                    if (entry.isPinned()) this.setActiveAccount(entry);
                    this.accountConfig.save();
                    return true;
                }
                if (this.accountRenderer.isMouseOver(mouseX, mouseY, delX, btnY, btnSz, btnSz)) {
                    this.accountConfig.removeAccountByIndex(i);
                    return true;
                }
                if (this.accountRenderer.isMouseOver(mouseX, mouseY, cx, cy, cardW, cardH)) {
                    this.setActiveAccount(sortedAccounts.get(i));
                    return true;
                }
            }
            return false;
        }


        float btnY   = py + h - 22f;
        float btnH   = 16f;
        float loginW = w - 16f - 40f - gap;
        float backW  = 40f;


        if (this.accountRenderer.isMouseOver(mouseX, mouseY, px + 8f, btnY, loginW, btnH)) {
            return true;
        }

        if (this.accountRenderer.isMouseOver(mouseX, mouseY, px + 8f + loginW + gap, btnY, backW, btnH)) {
            this.switchToView(View.MAIN_MENU);
            return true;
        }

        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.currentView != View.ALT_SCREEN || this.transitionPhase != TransitionPhase.NONE) {
            return false;
        }
        float smx = this.toFixedCoord(mouseX);
        float smy = this.toFixedCoord(mouseY);
        float w   = AccountRenderer.PANEL_W;
        float h   = AccountRenderer.PANEL_H;
        float px  = (float)this.getFixedScaledWidth()  / 2.0f - w / 2.0f;
        float py  = (float)this.getFixedScaledHeight() / 2.0f - h / 2.0f;
        float headerH = 26f;
        float rowH    = 14f;
        float listY   = py + headerH + 8f + rowH + 6f;
        float listH   = h - (listY - py) - 30f;
        float listW   = w - 16f;
        float listX   = px + 8f;
        if (this.accountRenderer.isMouseOver(smx, smy, listX, listY, listW, listH)) {
            float cardH  = 36f;
            float cardGap = 5f;
            int rows = (int)Math.ceil(this.accountConfig.getSortedAccounts().size() / 2.0);
            float maxScroll = Math.max(0f, rows * (cardH + cardGap) - listH);
            this.targetScrollOffset -= (float)verticalAmount * 20f;
            this.targetScrollOffset = MathHelper.clamp(this.targetScrollOffset, 0f, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public boolean keyPressed(KeyInput input) {
        if (this.transitionPhase != TransitionPhase.NONE) {
            return false;
        }
        if (this.currentView == View.MAIN_MENU) {

        } else if (this.currentView == View.ALT_SCREEN) {
            if (this.nicknameFieldFocused) {
                int keyCode = input.key();
                if (keyCode == 259) {
                    if (!this.nicknameText.isEmpty()) {
                        this.nicknameText = this.nicknameText.substring(0, this.nicknameText.length() - 1);
                    }
                    return true;
                }
                if (keyCode == 256) {
                    this.nicknameFieldFocused = false;
                    return true;
                }
                if (keyCode == 257 || keyCode == 335) {
                    if (!this.nicknameText.isEmpty()) {
                        this.addAccount(this.nicknameText);
                        this.nicknameText = "";
                    }
                    this.nicknameFieldFocused = false;
                    return true;
                }
            }
            if (input.key() == 256) {
                this.switchToView(View.MAIN_MENU);
                this.accountConfig.save();
                return true;
            }
        }
        return super.keyPressed(input);
    }

    public boolean charTyped(CharInput input) {
        int codepoint;
        if (this.currentView == View.ALT_SCREEN && this.nicknameFieldFocused && this.transitionPhase == TransitionPhase.NONE && (Character.isLetterOrDigit(codepoint = input.codepoint()) || codepoint == 95)) {
            if (this.nicknameText.length() < 16) {
                this.nicknameText = this.nicknameText + Character.toString(codepoint);
            }
            return true;
        }
        return super.charTyped(input);
    }

    private void setActiveAccount(AccountEntry account) {
        this.accountConfig.setActiveAccount(account.getName(), account.getDate(), account.getSkin());
        SessionChanger.changeUsername(account.getName());
    }

    private void addAccount(String nickname) {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        String date = now.format(formatter);
        AccountEntry entry = new AccountEntry(nickname, date, null);
        this.accountConfig.addAccount(entry);
        this.setActiveAccount(entry);
        SessionChanger.changeUsername(nickname);
    }

    private String generateRandomNickname() {
        Random random = new Random();
        StringBuilder username = new StringBuilder();
        char[] vowels = new char[]{'a', 'e', 'i', 'o', 'u'};
        char[] consonants = new char[]{'b', 'c', 'd', 'f', 'g', 'h', 'j', 'k', 'l', 'm', 'n', 'p', 'r', 's', 't', 'v', 'w', 'x', 'y', 'z'};
        String finalUsername = null;
        int attempts = 0;
        int MAX_ATTEMPTS = 10;
        List<AccountEntry> existingAccounts = this.accountConfig.getAccounts();
        do {
            username.setLength(0);
            int length = 6 + random.nextInt(5);
            boolean startWithVowel = random.nextBoolean();
            for (int i = 0; i < length; ++i) {
                if (i % 2 == 0) {
                    username.append(startWithVowel ? vowels[random.nextInt(vowels.length)] : consonants[random.nextInt(consonants.length)]);
                    continue;
                }
                username.append(startWithVowel ? consonants[random.nextInt(consonants.length)] : vowels[random.nextInt(vowels.length)]);
            }
            if (random.nextInt(100) < 30) {
                username.append(random.nextInt(100));
            }
            String tempUsername = username.substring(0, 1).toUpperCase() + username.substring(1);
            ++attempts;
            boolean exists = false;
            for (AccountEntry account : existingAccounts) {
                if (!account.getName().equalsIgnoreCase(tempUsername)) continue;
                exists = true;
                break;
            }
            if (exists) continue;
            finalUsername = tempUsername;
            break;
        } while (attempts < 10);
        if (finalUsername == null) {
            finalUsername = username.substring(0, 1).toUpperCase() + username.substring(1) + System.currentTimeMillis() % 1000L;
        }
        return finalUsername;
    }

    private Identifier getSkinTexturePath(SkinTextures skinTextures) {
        if (skinTextures == null || skinTextures.body() == null) {
            return STEVE_SKIN;
        }
        try {
            return skinTextures.body().texturePath();
        }
        catch (Exception e) {
            return STEVE_SKIN;
        }
    }

    private Identifier getSkinForPlayer(String playerName) {
        if (this.client == null || this.client.player == null || this.client.player.networkHandler == null) {
            return STEVE_SKIN;
        }
        for (PlayerListEntry entry : this.client.player.networkHandler.getPlayerList()) {
            if (entry.getProfile() == null || !entry.getProfile().name().equalsIgnoreCase(playerName)) continue;
            try {
                SkinTextures skinTextures = entry.getSkinTextures();
                Identifier skin = this.getSkinTexturePath(skinTextures);
                if (skin == null || skin.equals((Object)STEVE_SKIN)) continue;
                return skin;
            }
            catch (Exception exception) {
            }
        }
        return STEVE_SKIN;
    }

    private Identifier getLocalPlayerSkin() {
        if (this.client == null || this.client.player == null || this.client.player.networkHandler == null) {
            return STEVE_SKIN;
        }
        try {
            PlayerListEntry entry = this.client.player.networkHandler.getPlayerListEntry(this.client.player.getUuid());
            if (entry != null) {
                SkinTextures skinTextures = entry.getSkinTextures();
                return this.getSkinTexturePath(skinTextures);
            }
        }
        catch (Exception exception) {
            
        }
        return STEVE_SKIN;
    }

    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        this.drawBackground(this.currentZoom);
    }

    public boolean shouldCloseOnEsc() {
        return false;
    }

    public boolean shouldPause() {
        return false;
    }

    private int withAlpha(int color, int alpha) {
        return color & 0xFFFFFF | MathHelper.clamp((int)alpha, (int)0, (int)255) << 24;
    }

    private static enum View {
        MAIN_MENU,
        ALT_SCREEN;

    }

    private static enum TransitionPhase {
        NONE,
        FADE_OUT,
        FADE_IN;

    }
}

