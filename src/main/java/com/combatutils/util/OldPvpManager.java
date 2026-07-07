package com.combatutils.util;

import com.combatutils.CombatUtils;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * Applies/removes an inflated attack-speed attribute base value in configured
 * worlds so hits always land at full damage, mimicking pre-1.9 combat.
 *
 * The Bukkit {@code Attribute} enum constant for attack speed was renamed from
 * {@code GENERIC_ATTACK_SPEED} to {@code ATTACK_SPEED} in newer API versions.
 * Resolving it via reflection at startup (instead of a direct enum reference)
 * means this still loads without crashing on older server builds that only
 * have the legacy name - the feature is just quietly unavailable there.
 */
public final class OldPvpManager {

    private static final double VANILLA_ATTACK_SPEED = 4.0;
    private static final Attribute ATTACK_SPEED_ATTRIBUTE = resolveAttackSpeedAttribute();

    private final CombatUtils plugin;

    public OldPvpManager(CombatUtils plugin) {
        this.plugin = plugin;
    }

    private static Attribute resolveAttackSpeedAttribute() {
        for (String name : new String[]{"ATTACK_SPEED", "GENERIC_ATTACK_SPEED"}) {
            try {
                return (Attribute) Attribute.class.getField(name).get(null);
            } catch (ReflectiveOperationException ignored) {
                // Try the next known name.
            }
        }
        return null;
    }

    public void applyFor(Player player) {
        if (ATTACK_SPEED_ATTRIBUTE == null) {
            return;
        }
        CombatUtilsConfig cfg = plugin.getCombatUtilsConfig();
        AttributeInstance attribute = player.getAttribute(ATTACK_SPEED_ATTRIBUTE);
        if (attribute == null) {
            return;
        }
        boolean shouldBeOld = cfg.isOldPvpEnabled() && cfg.isOldPvpWorld(player.getWorld().getName());
        attribute.setBaseValue(shouldBeOld ? cfg.getOldPvpAttackSpeed() : VANILLA_ATTACK_SPEED);
    }
}
