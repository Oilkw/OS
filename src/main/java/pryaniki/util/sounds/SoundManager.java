

package pryaniki.util.sounds;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import pryaniki.IMinecraft;
import pryaniki.util.string.PlayerInteractionHelper;

public final class SoundManager
implements IMinecraft {
    public static SoundEvent KOLOKOLNIA_KILL = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:kolokolnia_kill"));
    public static SoundEvent MOAN1 = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:moan1"));
    public static SoundEvent MOAN2 = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:moan2"));
    public static SoundEvent MOAN3 = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:moan3"));
    public static SoundEvent MOAN4 = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:moan4"));
    public static SoundEvent MODULE_DISABLE = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:module_disable"));
    public static SoundEvent MODULE_ENABLE = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:module_enable"));
    public static SoundEvent OFF = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:off"));
    public static SoundEvent ON = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:on"));
    public static SoundEvent CRIME = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:crime"));
    public static SoundEvent METALLIC = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:metallic"));
    public static SoundEvent WELCOME = SoundEvent.of((Identifier)Identifier.of((String)"pryaniki:welcome"));

    public static void init() {
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)KOLOKOLNIA_KILL.id(), (Object)KOLOKOLNIA_KILL);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MOAN1.id(), (Object)MOAN1);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MOAN2.id(), (Object)MOAN2);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MOAN3.id(), (Object)MOAN3);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MOAN4.id(), (Object)MOAN4);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MODULE_DISABLE.id(), (Object)MODULE_DISABLE);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)MODULE_ENABLE.id(), (Object)MODULE_ENABLE);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)OFF.id(), (Object)OFF);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)ON.id(), (Object)ON);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)CRIME.id(), (Object)CRIME);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)METALLIC.id(), (Object)METALLIC);
        Registry.register((Registry)Registries.SOUND_EVENT, (Identifier)WELCOME.id(), (Object)WELCOME);
    }

    public static void playSound(SoundEvent sound) {
        SoundManager.playSound(sound, 1.0f, 1.0f);
    }

    public static void playSound(SoundEvent sound, float volume, float pitch) {
        if (!PlayerInteractionHelper.nullCheck()) {
            SoundManager.mc.world.playSound((Entity)SoundManager.mc.player, SoundManager.mc.player.getBlockPos(), sound, SoundCategory.BLOCKS, volume, pitch);
        }
    }

    public static void playSoundDirect(SoundEvent sound, float volume, float pitch) {
        mc.getSoundManager().play((SoundInstance)PositionedSoundInstance.ui((SoundEvent)sound, (float)pitch, (float)volume));
    }

    private SoundManager() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}


