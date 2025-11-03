package overgame.locks.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "overgamelocks");

    public static final RegistryObject<SoundEvent> FAIL = registerSound("fail");
    public static final RegistryObject<SoundEvent> SET = registerSound("set");
    public static final RegistryObject<SoundEvent> SUCCESS = registerSound("success");
    public static final RegistryObject<SoundEvent> TAKE_RESULT = registerSound("take_result");

    private static RegistryObject<SoundEvent> registerSound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation("overgamelocks", name)));
    }

    public static void register(IEventBus eventBus) {
        SOUNDS.register(eventBus);
    }
}