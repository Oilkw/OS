

package pryaniki.mixin;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.Initialization;
import pryaniki.client.draggables.Drag;

@Mixin(value={ChatScreen.class})
public abstract class ChatScreenMixin
extends Screen {
    protected ChatScreenMixin(Text title) {
        super(title);
    }

    @Inject(method={"render"}, at={@At(value="TAIL")})
    private void onRender(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
        Drag.onDraw(context, mouseX, mouseY, deltaTicks, true);
    }

    @Inject(method={"mouseClicked"}, at={@At(value="HEAD")}, cancellable=true)
    private void onMouseClicked(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        int mouseX = (int)click.x();
        int mouseY = (int)click.y();
        int button = click.button();
        if (Initialization.getInstance() != null && Initialization.getInstance().getManager() != null && Initialization.getInstance().getManager().getHudManager() != null && Initialization.getInstance().getManager().getHudManager().mouseClicked(mouseX, mouseY, button)) {
            cir.setReturnValue(true);
            return;
        }
        Drag.onMouseClick(click);
        if (Drag.isDragging()) {
            cir.setReturnValue(true);
        }
    }

    public boolean mouseReleased(Click click) {
        Drag.onMouseRelease(click);
        return super.mouseReleased(click);
    }

    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        return super.mouseDragged(click, offsetX, offsetY);
    }

    public void removed() {
        Drag.resetDragging();
        super.removed();
    }

    public void close() {
        Drag.resetDragging();
        super.close();
    }
}



