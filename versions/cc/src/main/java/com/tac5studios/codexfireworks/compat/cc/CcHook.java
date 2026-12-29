package com.tac5studios.codexfireworks.compat.cc;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Adds the CC: Tweaked peripherals when CC: Tweaked is installed. For the Minecraft versions it has a build for. */
public final class CcHook {

    /** This jar has the peripherals, so features.toml gets their switch. */
    public static final boolean BUILT = true;

    private CcHook() {}

    public static void register(RegisterCapabilitiesEvent e) {
        if (ModList.get().isLoaded("computercraft")) CcCompat.register(e);
    }
}
