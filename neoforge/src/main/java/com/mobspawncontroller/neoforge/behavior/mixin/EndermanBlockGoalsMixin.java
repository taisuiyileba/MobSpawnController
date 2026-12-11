package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.EventHooks;
@Mixin(targets={"net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal","net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal"})
abstract class EndermanBlockGoalsMixin {
    @Redirect(method="canUse",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$carrying(ServerLevel level,Entity self) {
        return !BehaviorStore.blocks(self,BehaviorRule.ENDERMAN_BLOCKS) && EventHooks.canEntityGrief(level,self);
    }
}
