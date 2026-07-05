

package pryaniki.events.impl;

import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import pryaniki.events.api.events.callables.EventCancellable;

public class EventRenderEntity
extends EventCancellable {
    private final Entity entity;
    private final EntityRenderState state;
    private final EntityModel model;
    private final MatrixStack matrixStack;

    public EventRenderEntity(Entity entity, EntityRenderState state, EntityModel model, MatrixStack matrixStack) {
        this.entity = entity;
        this.state = state;
        this.model = model;
        this.matrixStack = matrixStack;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public EntityRenderState getState() {
        return this.state;
    }

    public EntityModel getModel() {
        return this.model;
    }

    public MatrixStack getMatrixStack() {
        return this.matrixStack;
    }
}
