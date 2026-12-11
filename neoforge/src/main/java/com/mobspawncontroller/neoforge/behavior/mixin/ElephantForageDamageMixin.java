package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.github.alexthe666.alexsmobs.entity.ai.ElephantAIForageLeaves", remap=false)
abstract class ElephantForageDamageMixin {
    @Redirect(method="breakLeaves", at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z",remap=false),require=0,remap=false)
    private boolean mobspawncontroller$terrain(Level level,Entity actor) {
        return !BehaviorStore.blocks(actor,BehaviorRule.TERRAIN_DAMAGE) && EventHooks.canEntityGrief(level,actor);
    }
}
