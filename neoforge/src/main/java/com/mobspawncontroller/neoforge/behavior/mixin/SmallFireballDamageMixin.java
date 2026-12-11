package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.EventHooks;
@Mixin(net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball.class)
abstract class SmallFireballDamageMixin {
    @Redirect(method="onHitBlock",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$terrain(ServerLevel level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.TERRAIN_DAMAGE) && EventHooks.canEntityGrief(level,actor);
    }
}
