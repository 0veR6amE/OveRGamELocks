package overgame.locks.command;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import overgame.locks.OvergameLocks;
import overgame.locks.init.ModItems;
import overgame.locks.init.ModItemsTag;

@Mod.EventBusSubscriber(modid = OvergameLocks.MODID)
public class TagDiagnostics {

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        // Этот event вызывается после полной загрузки мира и тегов
        System.out.println("=== TAG DIAGNOSTICS ON PLAYER JOIN ===");

        checkTagContent(ModItemsTag.LOCKPICKS, "lock_picks");
        checkTagContent(ModItemsTag.KEYS, "keys");
        checkTagContent(ModItemsTag.LOCKS, "locks");

        // Проверяем конкретные предметы
        ItemStack lockStack = new ItemStack(ModItems.LOCK.get());
        ItemStack pickStack = new ItemStack(ModItems.LOCKPICK.get());
        ItemStack steelpickStack = new ItemStack(ModItems.STEEL_LOCK_PICK.get());

        System.out.println("Lock is in locks tag: " + lockStack.is(ModItemsTag.LOCKS));
        System.out.println("Lockpick is in lock_picks tag: " + pickStack.is(ModItemsTag.LOCKPICKS));
        System.out.println("SteelLockpick is in lock_picks tag: " + steelpickStack.is(ModItemsTag.LOCKPICKS));
    }

    private static void checkTagContent(TagKey<Item> tag, String tagName) {
        var tagManager = ForgeRegistries.ITEMS.tags();
        if (tagManager == null) {
            System.out.println("Tag manager is null for: " + tagName);
            return;
        }

        boolean exists = tagManager.isKnownTagName(tag);
        System.out.println("Tag " + tagName + " exists: " + exists);

        if (exists) {
            var tagContents = tagManager.getTag(tag);
            System.out.println("Tag " + tagName + " contains " + tagContents.stream().count() + " items");
        }
    }
}