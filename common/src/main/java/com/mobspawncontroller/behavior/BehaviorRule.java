package com.mobspawncontroller.behavior;
import java.util.Locale;
/** Bit positions are an append-only network format; the config file stores stable string keys. */
public enum BehaviorRule {
    TERRAIN_DAMAGE, FARMLAND, ITEM_PICKUP, PORTALS, MOUNTING, SUN_BURN, ATTACK_PLAYERS,
    SPAWNER_NO_AI, ITEM_DROPS, XP_DROPS, ENDERMAN_BLOCKS, SLIME_SPLIT,
    ZOMBIE_REINFORCEMENTS, VILLAGER_FARMING, SNOW_GOLEM_TRAIL, CHICKEN_EGGS;
    public int bit() { return 1 << ordinal(); }
    public String key() { return name().toLowerCase(Locale.ROOT); }
    public boolean special() { return ordinal() >= ENDERMAN_BLOCKS.ordinal(); }
    public static int allMask() { return (1 << values().length)-1; }
}
