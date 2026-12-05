package com.odventure.core.client;

import com.odventure.core.OdventureCore;

/**
 * Optional bridge to Neo Configuration Screen Port. Reflection only, so the mod loads
 * normally when the prerequisite is absent and no third-party type is linked statically.
 */
public final class ConfigScreenCompat {
    private static final String REGISTRATION_CLASS =
            "com.huziyang.neoconfigurationscreenport.forge.ConfigScreenRegistration";

    private ConfigScreenCompat() {
    }

    public static void registerIfPresent() {
        try {
            Class<?> registration = Class.forName(REGISTRATION_CLASS);
            registration.getMethod("register", String.class).invoke(null, OdventureCore.MODID);
        } catch (Throwable ignored) {
        }
    }
}
