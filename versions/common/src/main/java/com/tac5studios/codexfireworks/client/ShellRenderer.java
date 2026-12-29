package com.tac5studios.codexfireworks.client;

import com.tac5studios.codexfireworks.shell.Shell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Called by the rocket mixin when a rocket explodes on this player's screen.
 * Draws the shell if the rocket has one and the server has the mod switched on;
 * otherwise vanilla draws the rocket's normal stars.
 */
public final class ShellRenderer {

    private ShellRenderer() {}

    /** True when this mod drew the explosion, false to let vanilla draw it. */
    public static boolean tryDraw(FireworkRocketEntity rocket, Level level, double x, double y, double z) {
        return level instanceof ClientLevel client && draw(rocket.getItem(), client, x, y, z);
    }

    /** The burst of a rocket that isn't in the world (show preview): its shell, or else its vanilla stars. */
    public static void burst(ItemStack rocket, ClientLevel level, double x, double y, double z) {
        if (draw(rocket, level, x, y, z)) return;
        Fireworks fireworks = rocket.get(DataComponents.FIREWORKS);
        List<FireworkExplosion> stars = fireworks == null ? List.of() : fireworks.explosions();
        level.createFireworks(x, y, z, 0, 0, 0, stars);
    }

    private static boolean draw(ItemStack rocket, ClientLevel level, double x, double y, double z) {
        if (!ClientSettings.enabled()) return false;
        Optional<Shell> shell = Shell.read(rocket);
        if (shell.isEmpty()) return false;
        Minecraft.getInstance().particleEngine.add(new ShellStarter(level, x, y, z, shell.get()));
        return true;
    }
}
