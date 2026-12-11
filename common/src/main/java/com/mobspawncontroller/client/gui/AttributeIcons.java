package com.mobspawncontroller.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Vanilla HUD and item art, so attribute icons also follow the player's resource pack. */
final class AttributeIcons {
    static final int SIZE = 16;
    static final int GAP = 6;
    private static final Identifier HEART_CONTAINER = minecraft("hud/heart/container");
    private static final Identifier HEART_FULL = minecraft("hud/heart/full");
    private static final Identifier ABSORBING_HEART = minecraft("hud/heart/absorbing_full");
    private static final Identifier ARMOR_FULL = minecraft("hud/armor_full");
    private static final Map<Item, ItemStack> ITEM_ICONS = new HashMap<>();

    private AttributeIcons() {
    }

    static void render(GuiGraphicsExtractor graphics, Identifier attribute, int x, int y) {
        String namespace = attribute.getNamespace();
        String path = attribute.getPath();
        if (namespace.equals("minecraft")) {
            if (path.equals("max_health") || path.equals("max_absorption")) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, x + 3, y + 3, 9, 9);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, path.equals("max_health") ? HEART_FULL : ABSORBING_HEART,
                        x + 3, y + 3, 9, 9);
                return;
            }
            if (path.equals("armor")) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_FULL, x + 3, y + 3, 9, 9);
                return;
            }
        }

        Item item = namespace.equals("minecraft") ? vanillaItem(path)
                : namespace.equals("forge") || namespace.equals("neoforge") ? platformItem(path) : null;
        if (item != null) {
            graphics.item(ITEM_ICONS.computeIfAbsent(item, ItemStack::new), x, y);
        }
    }

    private static Item vanillaItem(String path) {
        return switch (path) {
            case "armor_toughness" -> Items.DIAMOND_CHESTPLATE;
            case "attack_damage" -> Items.IRON_SWORD;
            case "attack_speed" -> Items.GOLDEN_SWORD;
            case "attack_knockback" -> Items.PISTON;
            case "knockback_resistance", "explosion_knockback_resistance" -> Items.SHIELD;
            case "movement_speed", "safe_fall_distance" -> Items.FEATHER;
            case "flying_speed" -> Items.ELYTRA;
            case "follow_range" -> Items.SPYGLASS;
            case "luck" -> Items.RABBIT_FOOT;
            case "jump_strength" -> Items.SLIME_BALL;
            case "scale" -> Items.ARMOR_STAND;
            case "gravity" -> Items.ANVIL;
            case "step_height", "movement_efficiency", "sneaking_speed" -> Items.LEATHER_BOOTS;
            case "fall_damage_multiplier" -> Items.HAY_BLOCK;
            case "oxygen_bonus" -> Items.TURTLE_HELMET;
            case "water_movement_efficiency" -> Items.TROPICAL_FISH;
            case "burning_time" -> Items.BLAZE_POWDER;
            case "block_break_speed", "mining_efficiency" -> Items.IRON_PICKAXE;
            case "block_interaction_range", "entity_interaction_range" -> Items.STICK;
            case "submerged_mining_speed" -> Items.PRISMARINE_SHARD;
            case "spawn_reinforcements" -> Items.ROTTEN_FLESH;
            default -> null;
        };
    }

    private static Item platformItem(String path) {
        return switch (path) {
            case "swim_speed" -> Items.TROPICAL_FISH;
            case "entity_gravity" -> Items.ANVIL;
            case "step_height_addition" -> Items.LEATHER_BOOTS;
            case "reach_distance" -> Items.STICK;
            case "attack_range" -> Items.TRIDENT;
            case "nametag_distance" -> Items.NAME_TAG;
            default -> null;
        };
    }

    private static Identifier minecraft(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }
}
