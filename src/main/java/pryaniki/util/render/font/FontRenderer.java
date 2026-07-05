

package pryaniki.util.render.font;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pryaniki.util.render.font.FontAtlas;
import pryaniki.util.render.font.FontPipeline;

public class FontRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger((String)"pryaniki/FontRenderer");
    private final FontPipeline pipeline = new FontPipeline();
    private final Map<String, FontAtlas> fonts = new HashMap<String, FontAtlas>();
    private boolean initialized = false;

    public void loadFont(String name, String path) {
        Identifier jsonId = Identifier.of((String)"pryaniki", (String)("fonts/" + path + ".json"));
        Identifier textureId = Identifier.of((String)"pryaniki", (String)("fonts/" + path + ".png"));
        FontAtlas atlas = new FontAtlas(jsonId, textureId);
        this.fonts.put(name, atlas);
        LOGGER.info("Registered font: {} -> {}", (Object)name, (Object)path);
    }

    public void loadAllFonts(Map<String, String> registry) {
        for (Map.Entry<String, String> entry : registry.entrySet()) {
            this.loadFont(entry.getKey(), entry.getValue());
        }
    }

    public void initialize() {
        if (this.initialized) {
            return;
        }
        LOGGER.info("Initializing {} fonts...", (Object)this.fonts.size());
        long startTime = System.currentTimeMillis();
        for (Map.Entry<String, FontAtlas> entry : this.fonts.entrySet()) {
            entry.getValue().forceLoad();
        }
        this.initialized = true;
        LOGGER.info("All fonts initialized in {}ms", (Object)(System.currentTimeMillis() - startTime));
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public FontAtlas getFont(String name) {
        return this.fonts.get(name);
    }

    public void drawText(String fontName, String text, float x, float y, float size, int color) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        this.pipeline.drawText(atlas, text, x, y, size, color, 0.0f, 0, 0.0f);
    }

    public void drawText(String fontName, String text, float x, float y, float size, int color, float rotation) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        this.pipeline.drawText(atlas, text, x, y, size, color, 0.0f, 0, rotation);
    }

    public void drawTextWithOutline(String fontName, String text, float x, float y, float size, int color, float outlineWidth, int outlineColor) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        this.pipeline.drawText(atlas, text, x, y, size, color, outlineWidth, outlineColor, 0.0f);
    }

    public void drawTextWithOutline(String fontName, String text, float x, float y, float size, int color, float outlineWidth, int outlineColor, float rotation) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        this.pipeline.drawText(atlas, text, x, y, size, color, outlineWidth, outlineColor, rotation);
    }

    public void drawCenteredText(String fontName, String text, float x, float y, float size, int color) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        float width = this.pipeline.getTextWidth(atlas, text, size);
        this.pipeline.drawText(atlas, text, x - width / 2.0f, y, size, color, 0.0f, 0, 0.0f);
    }

    public void drawCenteredText(String fontName, String text, float x, float y, float size, int color, float rotation) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return;
        }
        float width = this.pipeline.getTextWidth(atlas, text, size);
        float height = this.pipeline.getTextHeight(atlas, text, size);
        float centerX = x;
        float centerY = y + height / 2.0f;
        this.pipeline.drawTextRotatedAroundPoint(atlas, text, x - width / 2.0f, y, size, color, 0.0f, 0, rotation, centerX, centerY);
    }

    public float getTextWidth(String fontName, String text, float size) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return 0.0f;
        }
        return this.pipeline.getTextWidth(atlas, text, size);
    }

    public float getLineHeight(String fontName, float size) {
        FontAtlas atlas = this.fonts.get(fontName);
        if (atlas == null) {
            return size;
        }
        return atlas.getLineHeight() / atlas.getFontSize() * size;
    }

    public void beginBatch() {
        this.pipeline.beginBatch();
    }

    public void endBatch() {
        this.pipeline.endBatch();
    }

    public void close() {
        this.pipeline.close();
        this.fonts.clear();
        this.initialized = false;
    }
}


