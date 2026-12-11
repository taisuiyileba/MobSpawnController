package com.mobspawncontroller.forge.behavior;

import com.mobspawncontroller.behavior.*;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.forge.behavior.mixin.BehaviorMobAccess;
import com.mobspawncontroller.forge.behavior.mixin.BehaviorTargetAccess;
import com.mobspawncontroller.network.*;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.EventPriority;
import static com.mobspawncontroller.behavior.BehaviorRule.*;

public final class ForgeBehaviors {
    private ForgeBehaviors() {}
    public static void register() {
        BehaviorBridge.enable();
        var bus=MinecraftForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST,ForgeBehaviors::explosion);
        bus.addListener(ForgeBehaviors::breakBlock);
        bus.addListener(ForgeBehaviors::trample);
        bus.addListener(EventPriority.LOWEST,ForgeBehaviors::aid);
        bus.addListener(ForgeBehaviors::mount);
        bus.addListener(EventPriority.LOWEST,ForgeBehaviors::drops);
        bus.addListener(EventPriority.LOWEST,ForgeBehaviors::experience);
    }

    public static boolean validEdit(int supported,int requested) { return (requested & ~supported)==0; }
    public static void handle(BehaviorRequest p,ServerPlayer player) {
        if (player==null || !player.hasPermissions(2)) return;
        var type=BuiltInRegistries.ENTITY_TYPE.getOptional(p.mobId()).orElse(null);
        if (type==null) return;
        Entity example=type.create(player.serverLevel()); // Only on an OP editor request, never scan the level.
        if (!(example instanceof Mob mob)) return;
        int allowed=supported(mob), previous=BehaviorStore.get(p.mobId());
        if (p.write() && validEdit(allowed,p.restrictedMask()) && previous!=p.restrictedMask()) {
            BehaviorStore.set(p.mobId(),p.restrictedMask());
            MobSpawnManager.save();
            NetworkBridge.sendToPlayer(player, ClientboundSyncRulesPayload.current());
        }
        NetworkBridge.sendToPlayer(player,new BehaviorSync(p.mobId(),allowed,BehaviorStore.get(p.mobId()) & allowed));
    }

    public static int supported(Mob mob) {
        int mask=TERRAIN_DAMAGE.bit()|FARMLAND.bit()|ITEM_PICKUP.bit()|PORTALS.bit()|MOUNTING.bit()
                |SPAWNER_NO_AI.bit()|ITEM_DROPS.bit()|XP_DROPS.bit();
        if ((mob instanceof Zombie && !(mob instanceof Husk) || mob instanceof AbstractSkeleton || mob instanceof Phantom) && !mob.fireImmune()) mask|=SUN_BURN.bit();
        if (mob instanceof Zombie) mask|=ZOMBIE_REINFORCEMENTS.bit();
        if (mob instanceof net.minecraft.world.entity.npc.Villager) mask|=VILLAGER_FARMING.bit();
        if (mob instanceof net.minecraft.world.entity.animal.SnowGolem) mask|=SNOW_GOLEM_TRAIL.bit();
        if (mob instanceof net.minecraft.world.entity.animal.Chicken) mask|=CHICKEN_EGGS.bit();
        if (mob instanceof EnderMan) mask|=ENDERMAN_BLOCKS.bit();
        if (mob instanceof Slime) mask|=SLIME_SPLIT.bit();
        for(var wrapped:((BehaviorMobAccess)mob).mobspawncontroller$targets().getAvailableGoals()) {
            if(wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal &&
                    Player.class.isAssignableFrom(((BehaviorTargetAccess)goal).mobspawncontroller$targetType())) {
                mask|=ATTACK_PLAYERS.bit(); break;
            }
        }
        return mask;
    }

    private static void explosion(ExplosionEvent.Detonate event) {
        LivingEntity owner=event.getExplosion().getIndirectSourceEntity();
        if (BehaviorStore.blocks(owner,TERRAIN_DAMAGE)) event.getAffectedBlocks().clear();
    }
    private static void breakBlock(LivingDestroyBlockEvent event) {
        if (BehaviorStore.blocks(event.getEntity(),TERRAIN_DAMAGE)) event.setCanceled(true);
    }
    private static void aid(ZombieEvent.SummonAidEvent event) {
        if (BehaviorStore.blocks(event.getEntity(),ZOMBIE_REINFORCEMENTS)) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }
    private static void trample(BlockEvent.FarmlandTrampleEvent event) {
        if (BehaviorStore.blocks(event.getEntity(),FARMLAND)) event.setCanceled(true);
    }
    private static void mount(EntityMountEvent event) {
        Entity vehicle=event.getEntityBeingMounted();
        if(event.isMounting() && (vehicle instanceof Boat || vehicle instanceof AbstractMinecart)
                && BehaviorStore.blocks(event.getEntityMounting(),MOUNTING)) event.setCanceled(true);
    }
    private static void drops(LivingDropsEvent event) {
        if (BehaviorStore.blocks(event.getEntity(),ITEM_DROPS)) event.getDrops().clear();
    }
    private static void experience(LivingExperienceDropEvent event) {
        if (BehaviorStore.blocks(event.getEntity(),XP_DROPS)) event.setDroppedExperience(0);
    }
}
