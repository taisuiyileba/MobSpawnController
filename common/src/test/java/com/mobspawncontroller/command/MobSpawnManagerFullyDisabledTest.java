package com.mobspawncontroller.command;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobSpawnManagerFullyDisabledTest {

    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");

    @AfterEach
    void clearState() {
        MobSpawnManager.clearAll();
    }

    @Test
    void mobWithoutRulesIsNotFullyDisabled() {
        assertFalse(MobSpawnManager.isFullyDisabled(COW));
    }

    @Test
    void disablingEverySpawnTypeFullyDisablesMob() {
        MobSpawnManager.setAllAllowed(COW, false);
        assertTrue(MobSpawnManager.isFullyDisabled(COW));
    }

    @Test
    void oneAllowedSpawnTypeKeepsMobEnabled() {
        MobSpawnManager.setAllAllowed(COW, false);
        MobSpawnManager.setAllowed(COW, EntitySpawnReason.BREEDING, true);
        assertFalse(MobSpawnManager.isFullyDisabled(COW));
    }

    @Test
    void spawnTypesWithoutRuleCountAsAllowed() {
        for (EntitySpawnReason type : EntitySpawnReason.values()) {
            if (type != EntitySpawnReason.COMMAND) {
                MobSpawnManager.setAllowed(COW, type, false);
            }
        }
        assertFalse(MobSpawnManager.isFullyDisabled(COW));
    }
}
