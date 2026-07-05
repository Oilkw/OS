

package pryaniki.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.ChatEvent;
import pryaniki.events.impl.GameLeftEvent;
import pryaniki.events.impl.WorldChangeEvent;
import pryaniki.modules.impl.render.Particles;

@Mixin(value={ClientPlayNetworkHandler.class})
public abstract class ClientPlayNetworkHandlerMixin
implements IMinecraft {
    @Shadow
    private ClientWorld world;
    @Unique
    private boolean worldNotNull;

    @Shadow
    private static ItemStack getActiveDeathProtector(PlayerEntity player) {
        return null;
    }

    @Inject(method={"sendChatMessage"}, at={@At(value="HEAD")}, cancellable=true)
    private void onSendChatMessage(String message, CallbackInfo ci) {
        ChatEvent event = new ChatEvent(message);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method={"onGameJoin"}, at={@At(value="HEAD")})
    private void onGameJoinHead(GameJoinS2CPacket packet, CallbackInfo info) {
        this.worldNotNull = this.world != null;
    }

    @Inject(method={"onGameJoin"}, at={@At(value="TAIL")})
    private void onGameJoinTail(GameJoinS2CPacket packet, CallbackInfo info) {
        if (this.worldNotNull) {
            EventManager.callEvent(GameLeftEvent.get());
        }
    }

    @Inject(method={"onGameJoin"}, at={@At(value="RETURN")})
    private void onGameJoin(GameJoinS2CPacket packet, CallbackInfo ci) {
        EventManager.callEvent(WorldChangeEvent.get());
    }

    @Inject(method={"onPlayerRespawn"}, at={@At(value="RETURN")})
    private void onPlayerRespawn(PlayerRespawnS2CPacket packet, CallbackInfo ci) {
        EventManager.callEvent(WorldChangeEvent.get());
    }

    @Inject(method={"onEntityStatus"}, at={@At(value="HEAD")}, cancellable=true)
    private void onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        Particles particlesMod;
        Entity entity;
        if (packet.getStatus() == 35 && (entity = packet.getEntity((World)ClientPlayNetworkHandlerMixin.mc.world)) != null && (particlesMod = Particles.getInstance()) != null && particlesMod.isState() && particlesMod.triggers.isSelected("Тотем")) {
            particlesMod.onTotemPop(entity);
            ClientPlayNetworkHandlerMixin.mc.world.playSoundClient(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ITEM_TOTEM_USE, entity.getSoundCategory(), 1.0f, 1.0f, false);
            if (entity == ClientPlayNetworkHandlerMixin.mc.player) {
                ClientPlayNetworkHandlerMixin.mc.gameRenderer.showFloatingItem(ClientPlayNetworkHandlerMixin.getActiveDeathProtector((PlayerEntity)ClientPlayNetworkHandlerMixin.mc.player));
            }
            ci.cancel();
        }
    }
}





