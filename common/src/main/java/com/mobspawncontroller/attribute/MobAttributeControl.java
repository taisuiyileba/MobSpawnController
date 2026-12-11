package com.mobspawncontroller.attribute;

import net.minecraft.resources.Identifier;

public record MobAttributeControl(Identifier id, String descriptionKey, String source,
                                  ControlType type, double value, double defaultValue,
                                  double minValue, double maxValue, boolean overridden) {

    public enum ControlType {
        BOOLEAN,
        NUMBER,
        PERCENT
    }
}
