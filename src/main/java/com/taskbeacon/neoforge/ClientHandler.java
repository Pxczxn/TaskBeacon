package com.taskbeacon.neoforge;

import com.taskbeacon.common.BeaconConfig;
import com.taskbeacon.common.TaskEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = TaskBeaconMod.MOD_ID, value = Dist.CLIENT)
public final class ClientHandler {
    private ClientHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        for (TaskEvent taskEvent : TaskBeaconMod.QUEUE.drain()) {
            BeaconConfig config = currentConfig();
            NotificationRenderer.show(taskEvent, config);
        }
    }

    private static BeaconConfig currentConfig() {
        Set<String> whitelist = new HashSet<>(TaskBeaconConfig.whitelist());
        return new BeaconConfig(
                TaskBeaconConfig.PORT.get(),
                TaskBeaconConfig.TOKEN.get(),
                TaskBeaconConfig.TOAST.get(),
                TaskBeaconConfig.CHAT.get(),
                TaskBeaconConfig.SCREEN_TITLE.get(),
                whitelist
        );
    }
}
