package com.mobspawncontroller.platform;

import java.util.function.Predicate;
import net.minecraft.world.entity.Mob;

/** Only the Forge backport installs a handler; other loaders retain their original spawn checks. */
public final class SpawnScaleBridge {
    private static Predicate<Mob> prepare = mob -> false;
    private SpawnScaleBridge() {}
    public static void install(Predicate<Mob> handler) { prepare = handler; }
    public static boolean prepare(Mob mob) { return prepare.test(mob); }
}
