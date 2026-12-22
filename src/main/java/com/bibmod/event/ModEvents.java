  package com.bibmod.event;

import com.bibmod.BibMod;
import com.bibmod.entity.BibEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = BibMod.MOD_ID)
public class ModEvents {

    @SubscribeEvent
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player player && player.level() instanceof ServerLevel serverLevel) {
            BibEntity playersBib = null;
            for (Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof BibEntity bib && bib.isOwnedBy(player)) {
                    playersBib = bib;
                    break;
                }
            }

            if (playersBib != null && !event.getDrops().isEmpty()) {
                List<ItemStack> items = new ArrayList<>();
                for (ItemEntity drop : event.getDrops()) {
                    items.add(drop.getItem());
                }
                playersBib.storePlayerItems(items);
                event.getDrops().clear(); // Вещи не сгорят в лаве и не пропадут!
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel serverLevel) {
            for (Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof BibEntity bib && bib.isOwnedBy(player) && bib.hasSavedItems()) {
                    bib.deliverItemsTo(player);
                    player.sendSystemMessage(Component.translatable("message.bibmod.saved_items"));
                    break;
                }
            }
        }
    }
}
