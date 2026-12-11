package com.mobspawncontroller.behavior;

import com.google.gson.*;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/** Server-authoritative, keyed by registered type. A missing rule never forces a behavior on. */
public final class BehaviorStore {
    public static final String CONFIG_KEY="restricted_behaviors";
    private static final Map<ResourceLocation,Integer> restrictions = new ConcurrentHashMap<>();
    private BehaviorStore() {}
    public static boolean blocks(Entity actor, BehaviorRule rule) {
        if (restrictions.isEmpty() || !(actor instanceof Mob) || actor.level().isClientSide()) return false;
        return (get(BuiltInRegistries.ENTITY_TYPE.getKey(actor.getType())) & rule.bit())!=0;
    }
    public static int get(ResourceLocation id) { return restrictions.getOrDefault(id,0); }

    public static Set<ResourceLocation> configuredMobs() {
        return Set.copyOf(restrictions.keySet());
    }

    public static void set(ResourceLocation id, int mask) {
        int valid=mask & BehaviorRule.allMask();
        if (valid==0) restrictions.remove(id); else restrictions.put(id,valid);
    }
    public static void clear() { restrictions.clear(); }
    public static void write(JsonObject root) {
        restrictions.forEach((id,mask)->{
            JsonObject mob=root.has(id.toString())?root.getAsJsonObject(id.toString()):new JsonObject();
            JsonArray list=new JsonArray();
            for(BehaviorRule rule:BehaviorRule.values()) if((mask&rule.bit())!=0)list.add(rule.key());
            mob.add(CONFIG_KEY,list); root.add(id.toString(),mob);
        });
    }
    public static void read(ResourceLocation id, JsonElement json) {
        if(!json.isJsonArray())return;
        int mask=0;
        for(var entry:json.getAsJsonArray()) if(entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString())
            for(var rule:BehaviorRule.values()) if(rule.key().equals(entry.getAsString())) mask|=rule.bit();
        set(id,mask);
    }
}
