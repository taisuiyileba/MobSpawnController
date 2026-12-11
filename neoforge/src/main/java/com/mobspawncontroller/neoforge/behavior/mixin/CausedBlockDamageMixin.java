package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
@Mixin(Level.class)
abstract class CausedBlockDamageMixin {
    @Inject(method="destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$actorBlockDamage(BlockPos pos,boolean drop,Entity actor,int recursion,CallbackInfoReturnable<Boolean> ci) {
        if(BehaviorStore.blocks(actor,BehaviorRule.TERRAIN_DAMAGE))ci.setReturnValue(false);
    }
}
