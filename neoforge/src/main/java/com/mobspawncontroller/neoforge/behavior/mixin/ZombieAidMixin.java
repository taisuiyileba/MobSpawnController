package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
// Gate only the vanilla reinforcement branch in hurtServer, never cancel damage itself.
@Mixin(Zombie.class)
abstract class ZombieAidMixin {
    @Redirect(method="hurtServer",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;isSpawningMonsters()Z"))
    private boolean mobspawncontroller$reinforcements(ServerLevel level) {
        return !BehaviorStore.blocks((Zombie)(Object)this,BehaviorRule.ZOMBIE_REINFORCEMENTS) && level.isSpawningMonsters();
    }
}
