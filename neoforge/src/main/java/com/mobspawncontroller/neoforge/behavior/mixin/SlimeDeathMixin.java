package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.monster.Slime;
@Mixin(Slime.class)
abstract class SlimeDeathMixin {
    // This local size is only the split branch guard/divisor; never resize the actual slime or cancel removal.
    @Redirect(method="remove",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/monster/Slime;getSize()I"))
    private int mobspawncontroller$split(Slime self) {
        return BehaviorStore.blocks(self,BehaviorRule.SLIME_SPLIT)?1:self.getSize();
    }
}
