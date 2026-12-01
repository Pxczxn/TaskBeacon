package com.taskbeacon.neoforge;

import com.taskbeacon.common.BeaconServer;
import com.taskbeacon.common.EventQueue;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

@Mod(TaskBeaconMod.MOD_ID)
public final class TaskBeaconMod {
    public static final String MOD_ID = "taskbeacon";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static final EventQueue QUEUE = new EventQueue();
    public static final BeaconServer SERVER = new BeaconServer(QUEUE);

    public TaskBeaconMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, TaskBeaconConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class,
                (container, parent) -> new ConfigurationScreen(container, parent));
        modEventBus.addListener(this::onCommonSetup);
        LOGGER.info("TaskBeacon initialized");
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        startServer();
    }

    public static void startServer() {
        if (SERVER.isRunning()) {
            return;
        }
        try {
            SERVER.start(TaskBeaconConfig.PORT.get(), TaskBeaconConfig.TOKEN.get());
            LOGGER.info("TaskBeacon HTTP listener started on 127.0.0.1:{}", SERVER.getBoundPort());
        } catch (IOException e) {
            LOGGER.error("Failed to start TaskBeacon HTTP listener on port {}", TaskBeaconConfig.PORT.get(), e);
        }
    }

    public static void stopServer() {
        SERVER.stop();
        LOGGER.info("TaskBeacon HTTP listener stopped");
    }
}
