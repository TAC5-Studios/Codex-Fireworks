package com.tac5studios.codexfireworks.client;

import com.tac5studios.codexfireworks.network.ShowPreviewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Fireworks;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays a whole show on this player's screen only: no rocket is used and nothing happens on the server.
 * The rockets are a spark trail that flies the way a real rocket does, then the same burst.
 */
public final class ShowPreview {

    private static final RandomSource RANDOM = RandomSource.create();

    private static ShowPreviewPayload show;
    private static int tick;
    private static final List<Rocket> FLYING = new ArrayList<>();
    /** Where the last preview's music plays; it can go on after the last rocket. */
    private static BlockPos musicAt;

    private ShowPreview() {}

    public static void start(ShowPreviewPayload p) {
        stop();
        show = p;
        tick = 0;
        musicAt = p.pos();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.translatable("gui.codex_fireworks.show_previewing"), true);
    }

    /** End the preview and its music. */
    public static void stop() {
        if (musicAt != null) ShowSounds.stop(musicAt);
        reset();
    }

    public static void reset() {
        show = null;
        musicAt = null;
        FLYING.clear();
    }

    /** Called every client tick. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (show == null || level == null || mc.isPaused()) return;
        boolean more = false;
        for (ShowPreviewPayload.Song s : show.songs()) {
            if (s.time() == tick) ShowSounds.play(show.pos(), s.music(), show.volume());
            more |= s.time() > tick;
        }
        for (ShowPreviewPayload.Shot s : show.shots()) {
            if (s.time() == tick) FLYING.add(new Rocket(level, show.pads().get(s.pad()), show.rockets().get(s.rocket())));
            more |= s.time() > tick;
        }
        FLYING.removeIf(r -> r.tick(level));
        tick++;
        if (!more && FLYING.isEmpty()) show = null;
    }

    private static final class Rocket {

        private final ItemStack stack;
        private final boolean angled;
        private final int lifetime;
        private double x, y, z, vx, vy, vz;
        private int age;

        Rocket(ClientLevel level, ShowPreviewPayload.Pad pad, ItemStack stack) {
            this.stack = stack;
            BlockPos p = pad.pos();
            x = p.getX() + 0.5;
            y = p.getY() + 1.05;
            z = p.getZ() + 0.5;
            angled = pad.angle() != 0 || pad.spread() != 0;
            if (angled) {
                double tilt = Math.toRadians(pad.angle() + (RANDOM.nextDouble() * 2 - 1) * pad.spread());
                double turn = Math.toRadians(pad.yaw() + (RANDOM.nextDouble() * 2 - 1) * pad.spread() * 3);
                vx = -Math.sin(turn) * Math.sin(tilt) * 1.1;
                vy = Math.cos(tilt) * 1.1;
                vz = Math.cos(turn) * Math.sin(tilt) * 1.1;
            } else {
                vx = RANDOM.nextGaussian() * 0.002;
                vy = 0.05;
                vz = RANDOM.nextGaussian() * 0.002;
            }
            Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
            int flight = fireworks == null ? 0 : fireworks.flightDuration();
            lifetime = 10 * (1 + flight) + RANDOM.nextInt(6) + RANDOM.nextInt(7);
            level.playLocalSound(x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 3f, 1f, false);
        }

        /** Returns true once it has burst. */
        boolean tick(ClientLevel level) {
            if (!angled) {
                vx *= 1.15;
                vy += 0.04;
                vz *= 1.15;
            }
            x += vx;
            y += vy;
            z += vz;
            level.addParticle(ParticleTypes.FIREWORK, x, y, z, RANDOM.nextGaussian() * 0.05, -vy * 0.5, RANDOM.nextGaussian() * 0.05);
            if (++age <= lifetime) return false;
            ShellRenderer.burst(stack, level, x, y, z);
            return true;
        }
    }
}
