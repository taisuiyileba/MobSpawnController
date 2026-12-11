package com.mobspawncontroller.client.gui;

import java.util.ArrayList;
import java.util.List;

final class FeatureFilters {
    static final String PREFIX = "gui.mobspawncontroller.filter.";
    static final String ALL = PREFIX+"all_attributes";
    private static final List<String> SECTIONS = List.of("spawn_rules","attributes","natural","active","loadout","behavior");
    private FeatureFilters() {}

    static List<String> options(boolean behaviorChannel) {
        var result = new ArrayList<String>();
        result.add(ALL);
        for (String section:SECTIONS) {
            if (section.equals("behavior") && !behaviorChannel) continue;
            result.add(PREFIX+section+"_modified");
            result.add(PREFIX+section+"_unmodified");
        }
        return List.copyOf(result);
    }

    static boolean matches(String key, boolean spawnRules,boolean attributes,boolean natural,boolean active,boolean loadout,Boolean behavior) {
        return switch (key) {
            case PREFIX+"spawn_rules_modified" -> spawnRules;
            case PREFIX+"spawn_rules_unmodified" -> !spawnRules;
            case PREFIX+"attributes_modified" -> attributes;
            case PREFIX+"attributes_unmodified" -> !attributes;
            case PREFIX+"natural_modified" -> natural;
            case PREFIX+"natural_unmodified" -> !natural;
            case PREFIX+"active_modified" -> active;
            case PREFIX+"active_unmodified" -> !active;
            case PREFIX+"loadout_modified" -> loadout;
            case PREFIX+"loadout_unmodified" -> !loadout;
            case PREFIX+"behavior_modified" -> Boolean.TRUE.equals(behavior);
            case PREFIX+"behavior_unmodified" -> Boolean.FALSE.equals(behavior);
            default -> ALL.equals(key);
        };
    }
}
