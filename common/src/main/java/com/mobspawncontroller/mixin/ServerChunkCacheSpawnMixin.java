package com.mobspawncontroller.mixin;

import com.mobspawncontroller.natural.NaturalSpawnBoost;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheSpawnMixin {
    @Shadow @Final private ServerLevel level;

    @Redirect(method = "tickChunks(Lnet/minecraft/util/profiling/ProfilerFiller;J)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;getFilteredSpawningCategories("
                    + "Lnet/minecraft/world/level/NaturalSpawner$SpawnState;ZZZ)Ljava/util/List;"))
    private List<MobCategory> mobspawncontroller$filterCategories(NaturalSpawner.SpawnState state,
                                                                  boolean friendly, boolean hostile, boolean persistent) {
        ServerLevel previous = NaturalSpawnBoost.useLevel(level);
        try {
            return NaturalSpawner.getFilteredSpawningCategories(state, friendly, hostile, persistent);
        } finally {
            NaturalSpawnBoost.restoreLevel(previous);
        }
    }

    @Redirect(method = "tickSpawningChunk", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;spawnForChunk("
                    + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;"
                    + "Lnet/minecraft/world/level/NaturalSpawner$SpawnState;Ljava/util/List;)V"))
    private void mobspawncontroller$spawnWithLocalCaps(ServerLevel level, LevelChunk chunk,
                                                        NaturalSpawner.SpawnState state, List<MobCategory> categories) {
        ServerLevel previous = NaturalSpawnBoost.useLevel(level);
        try {
            NaturalSpawner.spawnForChunk(level, chunk, state, categories);
        } finally {
            NaturalSpawnBoost.restoreLevel(previous);
        }
    }
}
