package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
@Mixin(BaseSpawner.class)
abstract class SpawnerAiMixin {
    @Redirect(method="serverTick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean mobspawncontroller$spawnerAI(ServerLevel level,Entity root) {
        if (root instanceof Mob mob && BehaviorStore.blocks(mob,BehaviorRule.SPAWNER_NO_AI))mob.setNoAi(true);
        return level.tryAddFreshEntityWithPassengers(root);
    }
}
