package com.trollmod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class TrollMod implements ClientModInitializer {
    private String target = null; // takip edilen arkadaş
    private boolean dance = false;
    private int ticks = 0;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> {
            dispatcher.register(ClientCommands.literal("heykel")
                .then(ClientCommands.argument("isim", StringArgumentType.word()).executes(c -> {
                    stop(Minecraft.getInstance());
                    target = StringArgumentType.getString(c, "isim");
                    c.getSource().sendFeedback(Component.literal("§a" + target + " takip ediliyor. Durdurmak için /dur"));
                    return 1;
                })));
            dispatcher.register(ClientCommands.literal("dans").executes(c -> {
                stop(Minecraft.getInstance());
                dance = true;
                return 1;
            }));
            dispatcher.register(ClientCommands.literal("dur").executes(c -> {
                stop(Minecraft.getInstance());
                return 1;
            }));
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null) {
                target = null;
                dance = false;
                return;
            }
            ticks++;
            if (dance) {
                mc.player.setYRot(mc.player.getYRot() + 30);
                mc.options.keyShift.setDown(ticks % 6 < 3);
                if (ticks % 5 == 0) mc.player.swing(InteractionHand.MAIN_HAND);
                mc.options.keyJump.setDown(ticks % 20 < 2);
            }
            if (target != null) follow(mc);
        });
    }

    private void stop(Minecraft mc) {
        target = null;
        dance = false;
        mc.options.keyShift.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyUp.setDown(false);
    }

    private void follow(Minecraft mc) {
        mc.options.keyUp.setDown(false);
        mc.options.keyJump.setDown(false);

        Player friend = null;
        for (Player p : mc.level.players()) {
            if (p != mc.player && p.getName().getString().equalsIgnoreCase(target)) friend = p;
        }
        if (friend == null) return; // yakında değil

        Vec3 me = mc.player.getEyePosition();
        Vec3 diff = friend.getEyePosition().subtract(me);

        // sana bakıyorsa heykel gibi don
        Vec3 toMe = diff.scale(-1).normalize();
        if (friend.getLookAngle().dot(toMe) > 0.8 && friend.hasLineOfSight(mc.player)) return;

        double flat = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90);
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(diff.y, flat)));

        if (flat > 2.5) {
            mc.options.keyUp.setDown(true);
            if (mc.player.horizontalCollision) mc.options.keyJump.setDown(true);
        }
    }
}
