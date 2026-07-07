package com.combatutils.util;

import org.bukkit.Material;

/** Small shared text-formatting helpers. */
public final class Format {

    private Format() {
    }

    public static String niceName(Material material) {
        String name = material.name().replace('_', ' ').toLowerCase();
        StringBuilder sb = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
            }
        }
        return sb.toString().trim();
    }
}
