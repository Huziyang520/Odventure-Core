package com.odventure.core.client;

import com.odventure.core.OdventureCore;

/**
 * Registers the in-game config screen through the required Neo Configuration Screen Port
 * prerequisite. Reflection keeps the mod free of a hard class reference while remaining optional-free.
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
