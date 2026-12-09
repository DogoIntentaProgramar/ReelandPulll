package com.TNTStudios.reelandpull;

import com.TNTStudios.reelandpull.network.ModNetworking;
import com.TNTStudios.reelandpull.server.FishingServerEvents;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(Reelandpull.MODID)
public class Reelandpull {
    public static final String MODID = "reelandpull";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Reelandpull(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modEventBus.addListener(ModNetworking::register);
        NeoForge.EVENT_BUS.register(FishingServerEvents.class);
    }
}