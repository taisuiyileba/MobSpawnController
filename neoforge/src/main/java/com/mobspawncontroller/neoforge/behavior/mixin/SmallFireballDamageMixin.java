package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
@Mixin(net.minecraft.world.entity.projectile.SmallFireball.class)
abstract class SmallFireballDamageMixin {
    @Redirect(method="onHitBlock",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z",remap=false))
    private boolean mobspawncontroller$terrain(Level level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.TERRAIN_DAMAGE) && EventHooks.canEntityGrief(level,actor);
    }
}
