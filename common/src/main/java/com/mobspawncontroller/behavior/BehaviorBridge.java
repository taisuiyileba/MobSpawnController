package com.mobspawncontroller.behavior;

import com.mobspawncontroller.network.BehaviorRequest;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.resources.Identifier;

/** No behavior UI or traffic on loaders without these hooks. Safe on dedicated servers. */
public final class BehaviorBridge {
    private static boolean enabled;
    private static java.util.function.BooleanSupplier editorChannel = () -> false;
    private BehaviorBridge() {}
    public static void enable() { enabled=true; }
    public static boolean enabled() { return enabled; }
    public static void setEditorChannel(java.util.function.BooleanSupplier available) { editorChannel=available; }
    public static boolean editorAvailable() { return enabled && editorChannel.getAsBoolean(); }
    public static void request(Identifier mob) { if(editorAvailable()) NetworkBridge.sendToServer(new BehaviorRequest(mob,false,0)); }
    public static void save(Identifier mob,int mask) { if(editorAvailable()) NetworkBridge.sendToServer(new BehaviorRequest(mob,true,mask)); }
}
