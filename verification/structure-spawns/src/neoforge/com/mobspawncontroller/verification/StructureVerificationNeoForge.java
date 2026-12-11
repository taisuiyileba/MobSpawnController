package com.mobspawncontroller.verification;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
@EventBusSubscriber(modid = "mobspawncontroller")
public final class StructureVerificationNeoForge {
    @SubscribeEvent public static void started(ServerStartedEvent event) {
        StructureSpawnVerification.run(event.getServer());
    }
}
