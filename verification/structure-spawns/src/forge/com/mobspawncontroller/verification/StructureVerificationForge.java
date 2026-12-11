package com.mobspawncontroller.verification;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = "mobspawncontroller")
public final class StructureVerificationForge {
    @SubscribeEvent public static void started(ServerStartedEvent event) {
        StructureSpawnVerification.run(event.getServer());
    }
}
