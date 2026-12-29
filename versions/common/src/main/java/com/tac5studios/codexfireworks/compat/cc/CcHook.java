package com.tac5studios.codexfireworks.compat.cc;

import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Does nothing: for the Minecraft versions CC: Tweaked has no build for. The others use the copy in versions/cc. */
public final class CcHook {

    public static final boolean BUILT = false;

    private CcHook() {}

    @SuppressWarnings("unused") // the copy in versions/cc needs the parameter
    public static void register(RegisterCapabilitiesEvent e) {}
}
