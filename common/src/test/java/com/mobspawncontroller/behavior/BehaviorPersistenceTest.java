package com.mobspawncontroller.behavior;
import com.mobspawncontroller.command.MobSpawnManager;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class BehaviorPersistenceTest {
    @TempDir Path dir;
    @AfterEach void clean(){MobSpawnManager.clearAll();}
    @Test void persistClearAndIgnoreUnknown() throws Exception {
        var id=ResourceLocation.tryParse("minecraft:zombie");var file=dir.resolve("rules.json");
        MobSpawnManager.clearAll();MobSpawnManager.setSavePath(file);
        int mask=BehaviorRule.ITEM_DROPS.bit()|BehaviorRule.ATTACK_PLAYERS.bit();
        BehaviorStore.set(id,mask);MobSpawnManager.save();MobSpawnManager.clearAll();MobSpawnManager.load();
        assertEquals(mask,BehaviorStore.get(id));assertTrue(Files.readString(file).contains("item_drops"));
        BehaviorStore.read(id,JsonParser.parseString("[\"future_unknown\",4,\"xp_drops\"]"));
        assertEquals(BehaviorRule.XP_DROPS.bit(),BehaviorStore.get(id));
        MobSpawnManager.clear(id);MobSpawnManager.save();assertFalse(Files.readString(file).contains("restricted_behaviors"));
    }
    @Test void restrictionsNeverForceAnOriginalBehavior() {
        var id=ResourceLocation.tryParse("minecraft:pig");MobSpawnManager.clearAll();assertEquals(0,BehaviorStore.get(id));
        BehaviorStore.set(id,1<<25);assertEquals(0,BehaviorStore.get(id));
        int bits=0;for(var r:BehaviorRule.values()){assertEquals(0,bits&r.bit());bits|=r.bit();}assertEquals(BehaviorRule.allMask(),bits);
    }
}
