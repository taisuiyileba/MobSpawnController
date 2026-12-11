package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(Zombie.class)
abstract class ZombieAidMixin {
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/monster/Zombie;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double mobspawncontroller$reinforcementChance(Zombie caller, Holder<Attribute> attribute) {
        return BehaviorStore.blocks(caller,BehaviorRule.ZOMBIE_REINFORCEMENTS) ? 0 : caller.getAttributeValue(attribute);
    }
}
