

package pryaniki.mixin;

import java.util.List;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={Screen.class})
public interface IScreen {
    @Accessor(value="drawables")
    public List<Drawable> getDrawables();

    @Accessor(value="children")
    public List<Element> getChildren();

    @Accessor(value="selectables")
    public List<Selectable> getSelectables();
}



