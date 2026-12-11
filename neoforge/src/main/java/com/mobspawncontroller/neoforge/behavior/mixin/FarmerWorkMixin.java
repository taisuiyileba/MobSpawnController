package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.server.level.ServerLevel;
@Mixin(HarvestFarmland.class)
abstract class FarmerWorkMixin {
    @Inject(method="checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;)Z",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$start(ServerLevel level,Villager farmer,CallbackInfoReturnable<Boolean> cir) {
        if(BehaviorStore.blocks(farmer,BehaviorRule.VILLAGER_FARMING)) cir.setReturnValue(false);
    }
    @Inject(method="canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;J)Z",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$continue(ServerLevel level,Villager farmer,long now,CallbackInfoReturnable<Boolean> cir) {
        if(BehaviorStore.blocks(farmer,BehaviorRule.VILLAGER_FARMING)) cir.setReturnValue(false);
    }
}
