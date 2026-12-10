package com.maxelectra.horsecruise.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HorseCruiseControlClient implements ClientModInitializer {

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("horsecruisecontrol", "controls")
    );

    // --- tuning knobs (change these for more/less chaos) ---
    private static final double FLY_VERTICAL = 0.6;   // blocks per tick up/down (0.6 = 12 b/s)
    private static final float TURN_SPEED = 4.0f;     // degrees per tick (4 = 80 deg/sec)
    private static final double BRAKE_FACTOR = 0.3;   // horizontal speed multiplier per tick while braking

    private static KeyMapping toggleCruiseKey;
    private static KeyMapping speedUpKey;
    private static KeyMapping speedDownKey;

    private static KeyMapping brakeKey;      // Left Arrow
    private static KeyMapping waterWalkKey;  // Right Arrow
    private static KeyMapping flyUpKey;      // O
    private static KeyMapping flyDownKey;    // L
    private static KeyMapping turnLeftKey;   // K
    private static KeyMapping turnRightKey;  // ; key

    private static boolean cruiseActive = false;
    private static boolean waterWalk = false;
    private static boolean flying = false;
    private static AbstractHorse flownHorse = null;
    private static int targetBlocksPerSec = 20;

    // Other keybinds we temporarily unbind while riding (mapping -> original key name)
    private static final Map<KeyMapping, String> stolenBindings = new HashMap<>();
    private static boolean keysClaimed = false;

    private static KeyMapping register(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                name, InputConstants.Type.KEYSYM, key, CATEGORY
        ));
    }

    @Override
    public void onInitializeClient() {
        toggleCruiseKey = register("key.horsecruisecontrol.toggle", GLFW.GLFW_KEY_C);
        speedUpKey = register("key.horsecruisecontrol.speed_up", GLFW.GLFW_KEY_UP);
        speedDownKey = register("key.horsecruisecontrol.speed_down", GLFW.GLFW_KEY_DOWN);

        brakeKey = register("key.horsecruisecontrol.brake", GLFW.GLFW_KEY_LEFT);
        waterWalkKey = register("key.horsecruisecontrol.water_walk", GLFW.GLFW_KEY_RIGHT);
        flyUpKey = register("key.horsecruisecontrol.fly_up", GLFW.GLFW_KEY_O);
        flyDownKey = register("key.horsecruisecontrol.fly_down", GLFW.GLFW_KEY_L);
        turnLeftKey = register("key.horsecruisecontrol.turn_left", GLFW.GLFW_KEY_K);
        turnRightKey = register("key.horsecruisecontrol.turn_right", GLFW.GLFW_KEY_SEMICOLON);

        // Safety net: never leave the player's real keybinds unbound on exit
        ClientLifecycleEvents.CLIENT_STOPPING.register(HorseCruiseControlClient::releaseKeys);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                releaseKeys(client);
                cruiseActive = false;
                stopFlying();
                return;
            }

            // Menus open (pause, controls screen, inventory...): give everyone's keys back
            if (client.screen != null) {
                releaseKeys(client);
                return;
            }

            if (client.player.getVehicle() instanceof AbstractHorse horse) {

                claimKeys(client);

                while (toggleCruiseKey.consumeClick()) {
                    cruiseActive = !cruiseActive;
                }
                while (speedUpKey.consumeClick()) {
                    targetBlocksPerSec = Math.min(100, targetBlocksPerSec + 5);
                }
                while (speedDownKey.consumeClick()) {
                    targetBlocksPerSec = Math.max(5, targetBlocksPerSec - 5);
                }
                while (waterWalkKey.consumeClick()) {
                    waterWalk = !waterWalk;
                }

                boolean braking = brakeKey.isDown();
                boolean up = flyUpKey.isDown();
                boolean down = flyDownKey.isDown();
                boolean forward = client.options.keyUp.isDown();

                // Turning (works any time you're on a horse, mostly useful in the air)
                float turn = 0f;
                if (turnLeftKey.isDown()) turn -= TURN_SPEED;
                if (turnRightKey.isDown()) turn += TURN_SPEED;
                if (turn != 0f) {
                    client.player.setYRot(client.player.getYRot() + turn);
                }

                double attributeSpeed = targetBlocksPerSec / 42.16;
                if (horse.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
                    horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(attributeSpeed);
                }

                // Brake / cruise cancel
                if (braking) {
                    cruiseActive = false;
                } else if (cruiseActive && client.options.keyDown.isDown()) {
                    cruiseActive = false;
                }

                // Takeoff
                if (up) {
                    flying = true;
                }

                Vec3 dm = horse.getDeltaMovement();
                double x = dm.x;
                double y = dm.y;
                double z = dm.z;

                // Flight: no gravity, O = up, L = down, otherwise hover
                if (flying) {
                    horse.setNoGravity(true);
                    flownHorse = horse;
                    horse.resetFallDistance();
                    y = up ? FLY_VERTICAL : (down ? -FLY_VERTICAL : 0.0);

                    // Landed: pressed L and touched the ground
                    if (down && !up && horse.onGround()) {
                        stopFlying();
                    }
                }

                // Forward thrust (cruise, or holding W while flying)
                boolean thrust = !braking && (cruiseActive || (flying && forward));
                if (thrust) {
                    Vec3 lookVec = Vec3.directionFromRotation(0, horse.getYRot());
                    double blocksPerTick = targetBlocksPerSec / 20.0;
                    x = lookVec.x * blocksPerTick;
                    z = lookVec.z * blocksPerTick;
                }

                if (braking) {
                    x *= BRAKE_FACTOR;
                    z *= BRAKE_FACTOR;
                }

                // Walk on water (Jesus horse)
                if (waterWalk && !flying) {
                    BlockPos pos = BlockPos.containing(horse.getX(), horse.getY() - 0.05, horse.getZ());
                    FluidState fluid = horse.level().getFluidState(pos);
                    if (fluid.is(FluidTags.WATER)) {
                        double surface = pos.getY() + fluid.getHeight(horse.level(), pos);
                        if (horse.getY() <= surface + 0.1 && y <= 0.1) {
                            // +0.08 cancels the gravity that gets applied afterwards
                            y = Mth.clamp((surface - horse.getY()) + 0.08, -0.3, 0.3);
                            horse.setOnGround(true);
                        }
                    }
                }

                horse.setDeltaMovement(x, y, z);

                StringBuilder status = new StringBuilder();
                status.append(cruiseActive ? "§a[CRUISE ON]" : "§7[MANUAL]");
                if (waterWalk) status.append(" §b[WATER WALK]");
                if (flying) status.append(" §d[FLYING]");
                if (braking) status.append(" §c[BRAKE]");

                client.player.sendOverlayMessage(
                        Component.literal("§eHorse Speed: §f" + targetBlocksPerSec + " b/s " + status)
                );

            } else {
                releaseKeys(client);
                cruiseActive = false;
                stopFlying();
            }
        });
    }

    /** While on a horse: unbind any other keybind that uses the same key as one of ours. */
    private static void claimKeys(Minecraft client) {
        if (keysClaimed) return;
        keysClaimed = true;

        List<KeyMapping> ours = List.of(
                toggleCruiseKey, speedUpKey, speedDownKey, brakeKey, waterWalkKey,
                flyUpKey, flyDownKey, turnLeftKey, turnRightKey
        );

        for (KeyMapping other : client.options.keyMappings) {
            if (ours.contains(other) || other.isUnbound()) continue;
            String otherKey = other.saveString();
            for (KeyMapping mine : ours) {
                if (!mine.isUnbound() && otherKey.equals(mine.saveString())) {
                    stolenBindings.put(other, otherKey);
                    other.setKey(InputConstants.UNKNOWN);
                    break;
                }
            }
        }
        KeyMapping.resetMapping();
    }

    /** Off the horse (or in a menu): put every keybind back exactly how it was. */
    private static void releaseKeys(Minecraft client) {
        if (!keysClaimed) return;
        keysClaimed = false;

        for (Map.Entry<KeyMapping, String> entry : stolenBindings.entrySet()) {
            entry.getKey().setKey(InputConstants.getKey(entry.getValue()));
        }
        stolenBindings.clear();
        KeyMapping.resetMapping();
    }

    private static void stopFlying() {
        flying = false;
        if (flownHorse != null) {
            flownHorse.setNoGravity(false);
            flownHorse = null;
        }
    }
}
