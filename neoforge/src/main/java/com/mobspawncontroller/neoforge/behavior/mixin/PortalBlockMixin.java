package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
@Mixin({NetherPortalBlock.class,EndPortalBlock.class})
abstract class PortalBlockMixin {
    @Inject(method="entityInside",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$portal(BlockState state,Level level,BlockPos pos,Entity entity,InsideBlockEffectApplier effects,boolean precise,CallbackInfo ci) {
        if(BehaviorStore.blocks(entity,BehaviorRule.PORTALS))ci.cancel();
    }
}
