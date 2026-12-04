package com.example.pixhack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class PixHackClient implements ClientModInitializer {
    public static final String MOD_ID = "pixhack";

    // --- KILLAURA EINSTELLUNGEN ---
    public static boolean killAuraEnabled = false;
    public static boolean killAuraAlwaysCrit = true;
    // 0 = Alle, 1 = Nur Spieler, 2 = Nur Mobs
    public static int killAuraTargetMode = 0;
    // 0 = 3.0m, 1 = 3.5m, 2 = 4.0m, 3 = 4.5m
    public static int killAuraRangeIndex = 1;
    public static final double[] KILLAURA_RANGES = {3.0, 3.5, 4.0, 4.5};
    // 0 = Sanft (Anti-Cheat sicher), 1 = Sofort, 2 = Aus
    public static int killAuraRotateMode = 0;

    // --- FLIEGEN EINSTELLUNGEN ---
    public static boolean flyEnabled = false;
    // 0 = Normal, 1 = PaperMC, 2 = Ultra-Stealth
    public static int flyMode = 1;
    // 0 = Langsam, 1 = Mittel, 2 = Schnell
    public static int flySpeedIndex = 1;
    public static boolean flyNoFall = true;

    private static int flyTicks = 0;
    private static int ultraPulseTick = 0;

    private static final KeyBinding.Category PIXHACK_CATEGORY =
        KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pixhack.menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            PIXHACK_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new PixHackScreen());
                }
            }

            ClientPlayerEntity player = client.player;
            if (player == null || client.world == null || client.interactionManager == null) return;

            // =====================================================
            // 1. VERBESSERTE KILLAURA (Immer-Crit + Auto-Rotation)
            // =====================================================
            if (killAuraEnabled && client.currentScreen == null) {
                double maxRange = KILLAURA_RANGES[killAuraRangeIndex];
                LivingEntity target = findBestTarget(client, player, maxRange, killAuraTargetMode);

                if (target != null) {
                    // Ziel anschauen, bevor zugeschlagen wird
                    if (killAuraRotateMode == 0) {
                        aimAt(player, target, 0.45f);
                    } else if (killAuraRotateMode == 1) {
                        aimAt(player, target, 1.0f);
                    }

                    // Exakt bei 100% Cooldown zuschlagen -> maximaler Schaden
                    if (player.getAttackCooldownProgress(0.0f) >= 1.0f) {
                        if (killAuraAlwaysCrit) {
                            sendCriticalPackets(player);
                        }
                        client.interactionManager.attackEntity(player, target);
                        player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }

            // =====================================================
            // 2. FLIEGEN (Normal / PaperMC / Ultra-Stealth)
            // =====================================================
            if (flyEnabled) {
                handleFly(client, player);
            } else {
                flyTicks = 0;
                ultraPulseTick = 0;
            }

            // Automatischer NoFall-Schutz (damit man nach dem Fliegen nicht stirbt)
            if (flyNoFall && player.fallDistance > 2.2f && !player.isCreative()) {
                player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
            }
        });

        // Kompaktes Neon-HUD oben links
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            drawContext.drawTextWithShadow(client.textRenderer, "§5§lPIX§d§lHACK §7v1.6 [R-Shift]", 8, 8, 0xFFFFFFFF);
            int y = 20;

            if (killAuraEnabled) {
                String critTag = killAuraAlwaysCrit ? " §e[Crit]" : "";
                drawContext.drawTextWithShadow(
                    client.textRenderer,
                    "§c• KillAura §7(" + KILLAURA_RANGES[killAuraRangeIndex] + "m | " + getTargetModeLabel() + ")" + critTag,
                    8, y, 0xFFFFFFFF
                );
                y += 10;
            }
            if (flyEnabled) {
                drawContext.drawTextWithShadow(
                    client.textRenderer,
                    "§a• Fliegen §7(" + getFlyModeLabel() + " | " + getFlySpeedLabel() + ")",
                    8, y, 0xFFFFFFFF
                );
            }
        });
    }

    private static void handleFly(MinecraftClient client, ClientPlayerEntity player) {
        double forward = 0.0;
        double strafe = 0.0;
        if (client.options.forwardKey.isPressed()) forward += 1.0;
        if (client.options.backKey.isPressed()) forward -= 1.0;
        if (client.options.leftKey.isPressed()) strafe += 1.0;
        if (client.options.rightKey.isPressed()) strafe -= 1.0;

        double len = Math.hypot(forward, strafe);
        if (len > 0.0) {
            forward /= len;
            strafe /= len;
        }

        float yawRad = (float) Math.toRadians(player.getYaw());

        if (flyMode == 0) {
            // --- MODUS 0: NORMAL (schnell & direkt) ---
            double speed = switch (flySpeedIndex) {
                case 0 -> 0.45;
                case 2 -> 1.10;
                default -> 0.75;
            };
            double vy = 0.0;
            if (client.options.jumpKey.isPressed()) vy = speed;
            else if (client.options.sneakKey.isPressed()) vy = -speed;

            double vx = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe) * speed;
            double vz = (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe) * speed;
            player.setVelocity(vx, vy, vz);
            player.fallDistance = 0.0f;

        } else if (flyMode == 1) {
            // --- MODUS 1: PAPERMC BYPASS ---
            // Moderates Tempo unter PaperMC 'moved-too-quickly' + Micro-Drop alle 16 Ticks
            double speed = switch (flySpeedIndex) {
                case 0 -> 0.26;
                case 2 -> 0.44;
                default -> 0.34;
            };
            double vy = 0.0;
            if (client.options.jumpKey.isPressed()) vy = speed * 0.9;
            else if (client.options.sneakKey.isPressed()) vy = -speed * 0.9;

            flyTicks++;
            if (!player.isOnGround() && flyTicks >= 16) {
                flyTicks = 0;
                vy = -0.045;
            }

            double vx = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe) * speed;
            double vz = (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe) * speed;
            player.setVelocity(vx, vy, vz);
            player.fallDistance = 0.0f;

        } else {
            // --- MODUS 2: ULTRA-STEALTH ---
            // Sehr konservative Bewegung nahe Vanilla-Sprint/Glide-Limits + haeufiger Anti-Kick-Drop
            double horizSpeed = switch (flySpeedIndex) {
                case 0 -> 0.19;
                case 2 -> 0.28;
                default -> 0.23;
            };
            double vy;
            ultraPulseTick++;

            if (client.options.jumpKey.isPressed()) {
                // Kurze sanfte Aufwaerts-Impulse statt dauerhafter Y-Beschleunigung
                vy = (ultraPulseTick % 4 == 0) ? -0.032 : 0.20;
            } else if (client.options.sneakKey.isPressed()) {
                vy = -0.22;
            } else {
                // Sanfter Glide/Hover: alle 8 Ticks minimaler Sink-Tick fuer Anti-Cheat Reset
                vy = (ultraPulseTick % 8 == 0) ? -0.038 : -0.002;
            }

            double vx = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe) * horizSpeed;
            double vz = (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe) * horizSpeed;
            player.setVelocity(vx, vy, vz);

            // Alle 12 Ticks leichtes Position-Drop-Paket fuer Server-Fly-Timer Reset
            flyTicks++;
            if (!player.isOnGround() && flyTicks >= 12) {
                flyTicks = 0;
                double x = player.getX();
                double y = player.getY();
                double z = player.getZ();
                if (client.world != null && client.world.isAir(player.getBlockPos().down())) {
                    player.networkHandler.sendPacket(
                        new PlayerMoveC2SPacket.PositionAndOnGround(x, y - 0.035, z, false, false)
                    );
                }
            }
            player.fallDistance = 0.0f;
        }
    }

    private static LivingEntity findBestTarget(MinecraftClient client, ClientPlayerEntity player, double maxRange, int mode) {
        if (client.world == null) return null;
        LivingEntity best = null;
        double bestDist = maxRange;

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof LivingEntity living && living != player && living.isAlive()) {
                if (mode == 1 && !(living instanceof PlayerEntity)) continue;
                if (mode == 2 && (living instanceof PlayerEntity)) continue;

                double d = player.distanceTo(living);
                if (d < bestDist) {
                    bestDist = d;
                    best = living;
                }
            }
        }
        return best;
    }

    private static void aimAt(ClientPlayerEntity player, LivingEntity target, float smooth) {
        double dx = target.getX() - player.getX();
        double dy = (target.getY() + target.getHeight() * 0.65) - player.getEyeY();
        double dz = target.getZ() - player.getZ();
        double horizDist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizDist));

        float yawDiff = MathHelper.wrapDegrees(targetYaw - player.getYaw());
        float pitchDiff = targetPitch - player.getPitch();

        player.setYaw(player.getYaw() + yawDiff * smooth);
        player.setPitch(MathHelper.clamp(player.getPitch() + pitchDiff * smooth, -90.0f, 90.0f));
    }

    public static void sendCriticalPackets(ClientPlayerEntity player) {
        if (!player.isOnGround() || player.hasVehicle() || player.isTouchingWater() || player.isClimbing()) return;
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        // 3-Paket-Sequenz fuer zuverlaessige Packet-Criticals auf PaperMC
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, false));
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.011, z, false, false));
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, false));
    }

    public static String getTargetModeLabel() {
        return switch (killAuraTargetMode) {
            case 1 -> "Spieler";
            case 2 -> "Mobs";
            default -> "Alle";
        };
    }

    public static String getRotateModeLabel() {
        return switch (killAuraRotateMode) {
            case 1 -> "Sofort";
            case 2 -> "Aus";
            default -> "Sanft";
        };
    }

    public static String getFlyModeLabel() {
        return switch (flyMode) {
            case 0 -> "Normal";
            case 2 -> "Ultra-Stealth";
            default -> "PaperMC";
        };
    }

    public static String getFlySpeedLabel() {
        return switch (flySpeedIndex) {
            case 0 -> "Langsam";
            case 2 -> "Schnell";
            default -> "Mittel";
        };
    }
}
