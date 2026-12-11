package com.mobspawncontroller.behavior;

import com.mobspawncontroller.network.BehaviorRequest;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.resources.ResourceLocation;

/** No behavior UI or traffic on loaders without these hooks. Safe on dedicated servers. */
public final class BehaviorBridge {
    private static boolean enabled;
    private BehaviorBridge() {}
    public static void enable() { enabled=true; }
    public static boolean enabled() { return enabled; }
    public static void request(ResourceLocation mob) { if(enabled) NetworkBridge.sendToServer(new BehaviorRequest(mob,false,0)); }
    public static void save(ResourceLocation mob,int mask) { if(enabled) NetworkBridge.sendToServer(new BehaviorRequest(mob,true,mask)); }
}
