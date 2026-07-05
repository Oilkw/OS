

package pryaniki.modules.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.BoundingBoxControlEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.repository.friend.FriendUtils;

public class HitBoxModule
extends ModuleStructure {
    private final SliderSettings xzExpandSetting = new SliderSettings("Расширение XZ", "Позволяет расширить хитбокс по осям XZ").setValue(0.2f).range(0.0f, 3.0f);
    private final SliderSettings yExpandSetting = new SliderSettings("Расширение Y", "Позволяет расширить хитбокс по оси Y").setValue(0.0f).range(0.0f, 3.0f);

    public HitBoxModule() {
        super("HitBox", "Hit Box", ModuleCategory.COMBAT);
        this.settings(this.xzExpandSetting, this.yExpandSetting);
    }

    @EventHandler
    public void onBoundingBoxControl(BoundingBoxControlEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            Box box = event.getBox();
            float xzExpand = this.xzExpandSetting.getValue();
            float yExpand = this.yExpandSetting.getValue();
            Box changedBox = new Box(box.minX - (double)(xzExpand / 2.0f), box.minY - (double)(yExpand / 2.0f), box.minZ - (double)(xzExpand / 2.0f), box.maxX + (double)(xzExpand / 2.0f), box.maxY + (double)(yExpand / 2.0f), box.maxZ + (double)(xzExpand / 2.0f));
            if (living != HitBoxModule.mc.player && !FriendUtils.isFriend((Entity)living)) {
                event.setBox(changedBox);
            }
        }
    }
}


