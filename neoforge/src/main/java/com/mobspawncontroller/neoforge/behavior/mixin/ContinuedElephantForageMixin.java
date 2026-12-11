package com.mobspawncontroller.neoforge.behavior.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
// Optional: no hard class reference and delegate to the mod's own check when unrestricted.
@Pseudo
@Mixin(targets="com.github.alexthe666.alexsmobs.entity.ai.ElephantAIForageLeaves",remap=false)
abstract class ContinuedElephantForageMixin {
    @WrapOperation(method="breakLeaves",at=@At(value="INVOKE",target="Lcom/github/alexthe666/alexsmobs/misc/AMPlatform;mobGriefing(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean mobspawncontroller$terrain(Level level, Entity actor, Operation<Boolean> original) {
        return !BehaviorStore.blocks(actor, BehaviorRule.TERRAIN_DAMAGE) && original.call(level,actor);
    }
}
