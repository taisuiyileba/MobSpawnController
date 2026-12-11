package com.mobspawncontroller.client;

import com.mobspawncontroller.behavior.BehaviorBridge;
import com.mobspawncontroller.client.gui.MobSpawnControllerScreen;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BehaviorEditorFilterTest {
    @Test void navigationFilterAndLateServerSync() throws ReflectiveOperationException {
        var capability=BehaviorBridge.class.getDeclaredField("enabled");
        capability.setAccessible(true);boolean before=capability.getBoolean(null);
        try {
            capability.setBoolean(null,false);
            var tab=Class.forName("com.mobspawncontroller.client.gui.MobSpawnEditScreen$DetailTab");
            assertTrue(Arrays.stream(tab.getEnumConstants()).anyMatch(x->x.toString().equals("BEHAVIOR")));
            Class.forName("com.mobspawncontroller.client.gui.MobSpawnEditScreen")
                    .getDeclaredMethod("onBehaviorReceived",ResourceLocation.class,int.class,int.class);
            String configured = "gui.mobspawncontroller.filter.behavior_modified";
            String unconfigured = "gui.mobspawncontroller.filter.behavior_unmodified";
            var options = MobSpawnControllerScreen.class.getDeclaredField("attributeStatusOptions");
            var selected = MobSpawnControllerScreen.class.getDeclaredField("selectedAttributeStatus");
            var matches = MobSpawnControllerScreen.class.getDeclaredMethod("matchesAttributeFilter", ResourceLocation.class);
            options.setAccessible(true);
            selected.setAccessible(true);
            matches.setAccessible(true);

            var disabledOptions = (List<?>) options.get(new MobSpawnControllerScreen());
            if (disabledOptions.contains(configured) || disabledOptions.contains(unconfigured)) {
                throw new AssertionError("Behavior filters require behavior support");
            }
            BehaviorBridge.enable();
            BehaviorBridge.setClientPeerSupport(() -> false);
            assertFalse(((List<?>)options.get(new MobSpawnControllerScreen())).contains(configured),
                    "new Fabric client connected to old server has no behavior controls");
            assertTrue(BehaviorBridge.enabled(), "client negotiation does not disable integrated-server rules");
            BehaviorBridge.setClientPeerSupport(() -> true);
            var screen = new MobSpawnControllerScreen();
            if (!((List<?>) options.get(screen)).containsAll(List.of(configured, unconfigured))) {
                throw new AssertionError("Missing behavior filters");
            }

            var zombie = ResourceLocation.fromNamespaceAndPath("minecraft", "zombie");
            var cow = ResourceLocation.fromNamespaceAndPath("minecraft", "cow");
            selected.set(screen, unconfigured);
            if ((boolean) matches.invoke(screen, zombie)) throw new AssertionError("Classified a mob before rule sync");
            screen.onBehaviorMobsReceived(Set.of(zombie));
            if ((boolean) matches.invoke(screen, zombie) || !(boolean) matches.invoke(screen, cow)) {
                throw new AssertionError("Unconfigured behavior filter did not use the synced mob IDs");
            }
            selected.set(screen, configured);
            if (!(boolean) matches.invoke(screen, zombie) || (boolean) matches.invoke(screen, cow)) {
                throw new AssertionError("Configured behavior filter did not use the synced mob IDs");
            }
            screen.onBehaviorMobsReceived(Set.of());
            if ((boolean) matches.invoke(screen, zombie)) throw new AssertionError("Behavior filter kept a cleared mob");
        } finally {BehaviorBridge.setClientPeerSupport(() -> true);capability.setBoolean(null,before);}
    }
}
