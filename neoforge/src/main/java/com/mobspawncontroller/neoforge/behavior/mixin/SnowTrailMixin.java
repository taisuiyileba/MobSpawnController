package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.EventHooks;
@Mixin(SnowGolem.class)
abstract class SnowTrailMixin {
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$snow(ServerLevel level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.SNOW_GOLEM_TRAIL) && EventHooks.canEntityGrief(level,actor);
    }
}
