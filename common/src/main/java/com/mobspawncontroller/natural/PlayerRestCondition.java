package com.mobspawncontroller.natural;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;

/** Tests a minimum time since rest using the same player statistic as the vanilla phantom spawner. */
public final class PlayerRestCondition {

    private static final int TICKS_PER_DAY = 24_000;
    public static final int MAX_DAYS = Integer.MAX_VALUE / TICKS_PER_DAY;

    private PlayerRestCondition() {
    }

    public static Integer normalizeMinDays(Integer days) {
        return days == null || days <= 0 ? null : Math.min(days, MAX_DAYS);
    }

    public static boolean matches(Player player, int minDays) {
        return player instanceof ServerPlayer serverPlayer
                && !serverPlayer.isSpectator()
                && serverPlayer.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST))
                >= (long) minDays * TICKS_PER_DAY;
    }
}
