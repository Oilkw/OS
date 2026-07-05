

package pryaniki.mixin;

import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pryaniki.events.api.EventManager;
import pryaniki.events.api.events.render.TextFactoryEvent;

@Mixin(value = {TextVisitFactory.class})
public class TextVisitFactoryMixin {

    @ModifyVariable(
        method = "visitFormatted(Ljava/lang/String;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
        at = @At("HEAD"),
        argsOnly = true,
        index = 0,
        require = 0
    )
    private static String modifyText1(String text) {
        return applyNameProtect(text);
    }

    @ModifyVariable(
        method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
        at = @At("HEAD"),
        argsOnly = true,
        index = 0,
        require = 0
    )
    private static String modifyText2(String text) {
        return applyNameProtect(text);
    }

    @ModifyVariable(
        method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
        at = @At("HEAD"),
        argsOnly = true,
        index = 0,
        require = 0
    )
    private static String modifyText3(String text) {
        return applyNameProtect(text);
    }

    private static String applyNameProtect(String text) {
        if (text == null || text.isEmpty()) return text;
        TextFactoryEvent event = new TextFactoryEvent(text);
        EventManager.callEvent(event);
        return event.getText();
    }
}



