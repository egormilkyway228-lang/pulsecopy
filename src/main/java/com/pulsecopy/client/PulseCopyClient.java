package com.pulsecopy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PulseCopyClient implements ClientModInitializer {

    public static class ModFeature {
        public final String id;
        public final String name;
        public final int category;
        public boolean enabled;

        public ModFeature(String id, String name, int category, boolean enabled) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.enabled = enabled;
        }
    }

    public static final Map<String, ModFeature> MODS = new LinkedHashMap<>();
    public static int themeIndex = 0;
    public static int particleMultiplier = 1;

    private static KeyBinding menuKey;
    private static LivingEntity lastTarget = null;
    private static long lastTargetTime = 0;
    private static boolean wasOnGround = true;
    private static float lastHealth = 20.0f;

    private static final List<Long> leftClicks = new ArrayList<>();
    private static final List<Long> rightClicks = new ArrayList<>();
    private static boolean wasLeftDown = false;
    private static boolean wasRightDown = false;

    static {
        // КАТЕГОРИЯ 0: HUD (12 функций)
        reg("watermark", "Watermark", 0, true);
        reg("arraylist", "ArrayList", 0, true);
        reg("keystrokes", "Keystrokes", 0, true);
        reg("cps_counter", "CPS Counter", 0, true);
        reg("target_hud", "Target HUD", 0, true);
        reg("armor_hud", "Armor HUD", 0, true);
        reg("potions_hud", "Potions HUD", 0, true);
        reg("coords_hud", "Coordinates", 0, true);
        reg("fps_hud", "FPS & Ping", 0, true);
        reg("clock_hud", "Real Time Clock", 0, true);
        reg("speed_hud", "Speedometer (BPS)", 0, true);
        reg("totem_count", "Totem Counter", 0, true);

        // КАТЕГОРИЯ 1: COMBAT (10 функций)
        reg("hit_sparks", "Hit Sparks", 1, true);
        reg("hit_hearts", "Hit Hearts", 1, true);
        reg("crit_stars", "Crit Stars", 1, true);
        reg("hit_sound", "Custom Hit Sound", 1, false);
        reg("kill_totem", "Kill Totem Pop", 1, true);
        reg("kill_lightning", "Kill Soul Rise", 1, true);
        reg("target_ring", "Target Halo Ring", 1, true);
        reg("low_hp_alert", "Low HP Vignette", 1, true);
        reg("combo_counter", "Hit Combo HUD", 1, true);
        reg("reach_display", "Hit Distance HUD", 1, true);

        // КАТЕГОРИЯ 2: PARTICLES (10 функций)
        reg("jump_circle", "Jump Circle", 2, true);
        reg("double_ring", "Double Jump Ring", 2, false);
        reg("witch_trail", "Neon Witch Trail", 2, true);
        reg("flame_trail", "Flame Footsteps", 2, false);
        reg("snow_trail", "Frost Trail", 2, false);
        reg("spark_trail", "Electric Trail", 2, false);
        reg("china_hat", "China Hat Aura", 2, true);
        reg("orbit_spheres", "Orbiting Orbs", 2, true);
        reg("sprint_burst", "Sprint Burst", 2, true);
        reg("damage_bleed", "Damage Sparks", 2, true);

        // КАТЕГОРИЯ 3: MOVEMENT & HELPER (10 функций)
        reg("auto_sprint", "Auto Sprint", 3, true);
        reg("fullbright", "Fullbright", 3, true);
        reg("custom_crosshair", "Neon Crosshair", 3, true);
        reg("dot_crosshair", "Center Dot", 3, true);
        reg("dynamic_cross", "Dynamic Crosshair", 3, false);
        reg("compass_hud", "Direction Compass", 3, true);
        reg("biome_hud", "Biome Display", 3, true);
        reg("entity_radar", "Nearby Players", 3, true);
        reg("item_counter", "Gapple & Pearl HUD", 3, true);
        reg("saturation_hud", "Hunger & Sat HUD", 3, false);

        // КАТЕГОРИЯ 4: WORLD & MISC (10 функций)
        reg("rainbow_ui", "Rainbow Accent", 4, false);
        reg("hud_border", "Neon Screen Frame", 4, false);
        reg("hotbar_highlight", "Hotbar Glow", 4, true);
        reg("air_bubbles", "Oxygen Alert", 4, true);
        reg("fire_alert", "Burning Warning", 4, true);
        reg("fall_warning", "Fall Damage Alert", 4, true);
        reg("durability_warn", "Low Armor Alert", 4, true);
        reg("chunk_hud", "Chunk Coords", 4, false);
        reg("memory_hud", "RAM Usage HUD", 4, false);
        reg("session_timer", "Session Timer", 4, true);
    }

    private static void reg(String id, String name, int cat, boolean def) {
        MODS.put(id, new ModFeature(id, name, cat, def));
    }

    public static boolean isOn(String id) {
        ModFeature m = MODS.get(id);
        return m != null && m.enabled;
    }

    public static List<ModFeature> getByCategory(int cat) {
        List<ModFeature> res = new ArrayList<>();
        for (ModFeature m : MODS.values()) {
            if (m.category == cat) res.add(m);
        }
        return res;
    }

    public static int getThemeColor() {
        if (isOn("rainbow_ui")) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f) & 0x00FFFFFF);
        }
        return switch (themeIndex) {
            case 1 -> 0xFF00B4D8; // Cyber Cyan
            case 2 -> 0xFFE63946; // Crimson Red
            case 3 -> 0xFF00E676; // Toxic Green
            case 4 -> 0xFFFF9E00; // Solar Gold
            default -> 0xFF8A2BE2; // Pulse Purple
        };
    }

    public static String getThemeName() {
        if (isOn("rainbow_ui")) return "Rainbow RGB";
        return switch (themeIndex) {
            case 1 -> "Cyber Cyan";
            case 2 -> "Crimson Red";
            case 3 -> "Matrix Green";
            case 4 -> "Solar Gold";
            default -> "Pulse Neon";
        };
    }

    private static int comboCount = 0;
    private static double lastHitDistance = 0.0;
    private static final long startTime = System.currentTimeMillis();

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pulsecopy.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "Pulse Visuals"
        ));

        // Обработка ударов
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient && entity instanceof LivingEntity target) {
                if (lastTarget == target) comboCount++;
                else comboCount = 1;

                lastTarget = target;
                lastTargetTime = System.currentTimeMillis();
                lastHitDistance = player.distanceTo(target);

                int mult = particleMultiplier;
                if (isOn("hit_sparks")) spawnBurst(world, target, ParticleTypes.ENCHANTED_HIT, 10 * mult);
                if (isOn("hit_hearts")) spawnBurst(world, target, ParticleTypes.HEART, 4 * mult);
                if (isOn("crit_stars")) spawnBurst(world, target, ParticleTypes.CRIT, 10 * mult);
                if (isOn("hit_sound")) player.playSound(SoundEvents.ENTITY_ARROW_HIT_PLAYER, 0.7f, 1.4f);
            }
            return ActionResult.PASS;
        });

        // Игровые тики
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;

            while (menuKey.wasPressed()) {
                client.setScreen(new PulseScreen());
            }

            if (isOn("fullbright")) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
            }

            if (isOn("auto_sprint") && client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.horizontalCollision) {
                client.player.setSprinting(true);
            }

            // Прыжок (Jump Circle & Double Ring)
            if (wasOnGround && !client.player.isOnGround() && client.player.getVelocity().y > 0.1) {
                if (isOn("jump_circle")) spawnRing(client, client.player.getPos(), 0.75, 24 * particleMultiplier, ParticleTypes.END_ROD);
                if (isOn("double_ring")) spawnRing(client, client.player.getPos().add(0, 0.25, 0), 1.1, 28 * particleMultiplier, ParticleTypes.WITCH);
                if (isOn("sprint_burst") && client.player.isSprinting()) {
                    for (int i = 0; i < 12; i++) {
                        client.world.addParticle(ParticleTypes.CLOUD, client.player.getX(), client.player.getY() + 0.1, client.player.getZ(), 0, 0.05, 0);
                    }
                }
            }
            wasOnGround = client.player.isOnGround();

            // Шлейфы при движении
            Vec3d vel = client.player.getVelocity();
            boolean moving = Math.abs(vel.x) > 0.01 || Math.abs(vel.z) > 0.01;
            if (moving) {
                if (isOn("witch_trail")) client.world.addParticle(ParticleTypes.WITCH, client.player.getX(), client.player.getY() + 0.15, client.player.getZ(), 0, 0.01, 0);
                if (isOn("flame_trail")) client.world.addParticle(ParticleTypes.SMALL_FLAME, client.player.getX(), client.player.getY() + 0.05, client.player.getZ(), 0, 0.01, 0);
                if (isOn("snow_trail")) client.world.addParticle(ParticleTypes.SNOWFLAKE, client.player.getX(), client.player.getY() + 0.1, client.player.getZ(), 0, 0.01, 0);
                if (isOn("spark_trail")) client.world.addParticle(ParticleTypes.ELECTRIC_SPARK, client.player.getX(), client.player.getY() + 0.2, client.player.getZ(), 0, 0.02, 0);
            }

            // China Hat Aura и Orbiting Orbs вокруг игрока
            double timeAngle = (System.currentTimeMillis() % 2000L) / 2000.0 * Math.PI * 2;
            if (isOn("china_hat")) {
                double hx = client.player.getX() + Math.cos(timeAngle * 2) * 0.45;
                double hz = client.player.getZ() + Math.sin(timeAngle * 2) * 0.45;
                client.world.addParticle(ParticleTypes.END_ROD, hx, client.player.getY() + client.player.getHeight() + 0.15, hz, 0, 0, 0);
            }
            if (isOn("orbit_spheres")) {
                for (int k = 0; k < 2; k++) {
                    double a = timeAngle + k * Math.PI;
                    double ox = client.player.getX() + Math.cos(a) * 0.85;
                    double oz = client.player.getZ() + Math.sin(a) * 0.85;
                    client.world.addParticle(ParticleTypes.SOUL_FIRE_FLAME, ox, client.player.getY() + 1.0, oz, 0, 0, 0);
                }
            }

            // Target Halo Ring вокруг текущей цели
            if (isOn("target_ring") && lastTarget != null && lastTarget.isAlive() && System.currentTimeMillis() - lastTargetTime < 4000) {
                double tx = lastTarget.getX() + Math.cos(timeAngle * 3) * 0.65;
                double tz = lastTarget.getZ() + Math.sin(timeAngle * 3) * 0.65;
                client.world.addParticle(ParticleTypes.FLAME, tx, lastTarget.getY() + 0.2, tz, 0, 0.02, 0);
            }

            // Получение урона (Damage Sparks)
            if (isOn("damage_bleed") && client.player.getHealth() < lastHealth) {
                spawnBurst(client.world, client.player, ParticleTypes.DAMAGE_INDICATOR, 8 * particleMultiplier);
            }
            lastHealth = client.player.getHealth();

            // Эффекты при убийстве
            if (lastTarget != null && !lastTarget.isAlive() && System.currentTimeMillis() - lastTargetTime < 5000) {
                if (isOn("kill_totem")) spawnBurst(client.world, lastTarget, ParticleTypes.TOTEM_OF_UNDYING, 25 * particleMultiplier);
                if (isOn("kill_lightning")) {
                    for (int i = 0; i < 20; i++) {
                        client.world.addParticle(ParticleTypes.SOUL, lastTarget.getX(), lastTarget.getY() + i * 0.15, lastTarget.getZ(), 0, 0.1, 0);
                    }
                }
                comboCount = 0;
                lastTarget = null;
            }
        });

        // Отрисовка всего HUD
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            int theme = getThemeColor();
            int sw = client.getWindow().getScaledWidth();
            int sh = client.getWindow().getScaledHeight();
            long now = System.currentTimeMillis();

            // Подсчёт CPS
            boolean lDown = client.options.attackKey.isPressed();
            boolean rDown = client.options.useKey.isPressed();
            if (lDown && !wasLeftDown) leftClicks.add(now);
            if (rDown && !wasRightDown) rightClicks.add(now);
            wasLeftDown = lDown;
            wasRightDown = rDown;
            leftClicks.removeIf(t -> now - t > 1000);
            rightClicks.removeIf(t -> now - t > 1000);

            // Неоновая рамка экрана
            if (isOn("hud_border")) {
                context.fill(0, 0, sw, 2, theme);
                context.fill(0, sh - 2, sw, sh, theme);
                context.fill(0, 0, 2, sh, theme);
                context.fill(sw - 2, 0, sw, sh, theme);
            }

            // Красная виньетка при низком HP
            if (isOn("low_hp_alert") && client.player.getHealth() <= 6.0f) {
                context.fill(0, 0, sw, 6, 0xAAFF0000);
                context.fill(0, sh - 6, sw, sh, 0xAAFF0000);
            }

            // 1. Watermark + FPS + XYZ + Clock + Speed
            if (isOn("watermark")) {
                StringBuilder sb = new StringBuilder("PULSE VISUALS");
                if (isOn("fps_hud")) sb.append(" | ").append(client.getCurrentFps()).append(" FPS");
                if (isOn("coords_hud")) {
                    sb.append(String.format(" | %d %d %d", (int) client.player.getX(), (int) client.player.getY(), (int) client.player.getZ()));
                }
                if (isOn("speed_hud")) {
                    double bps = Math.hypot(client.player.getX() - client.player.prevX, client.player.getZ() - client.player.prevZ) * 20.0;
                    sb.append(String.format(" | %.1f b/s", bps));
                }
                if (isOn("clock_hud")) {
                    sb.append(" | ").append(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                }
                String text = sb.toString();
                int w = client.textRenderer.getWidth(text);
                context.fill(8, 8, 16 + w, 24, 0xC0101016);
                context.fill(8, 8, 16 + w, 10, theme);
                context.drawTextWithShadow(client.textRenderer, text, 12, 13, 0xFFFFFFFF);
            }

            // 2. ArrayList справа
            if (isOn("arraylist")) {
                List<String> active = new ArrayList<>();
                for (ModFeature m : MODS.values()) {
                    if (m.enabled && !m.id.equals("watermark") && !m.id.equals("arraylist")) {
                        active.add(m.name);
                    }
                }
                active.sort((a, b) -> Integer.compare(client.textRenderer.getWidth(b), client.textRenderer.getWidth(a)));
                int ay = 8;
                int maxShow = Math.min(active.size(), 18);
                for (int i = 0; i < maxShow; i++) {
                    String name = active.get(i);
                    int mw = client.textRenderer.getWidth(name);
                    context.fill(sw - mw - 14, ay, sw - 6, ay + 12, 0x99101016);
                    context.fill(sw - 8, ay, sw - 6, ay + 12, theme);
                    context.drawTextWithShadow(client.textRenderer, name, sw - mw - 11, ay + 2, 0xFFFFFFFF);
                    ay += 12;
                }
            }

            // 3. Keystrokes + CPS
            if (isOn("keystrokes")) {
                drawKey(context, client, "W", 32, 32, 22, 22, client.options.forwardKey.isPressed(), theme);
                drawKey(context, client, "A", 8, 56, 22, 22, client.options.leftKey.isPressed(), theme);
                drawKey(context, client, "S", 32, 56, 22, 22, client.options.backKey.isPressed(), theme);
                drawKey(context, client, "D", 56, 56, 22, 22, client.options.rightKey.isPressed(), theme);
                if (isOn("cps_counter")) {
                    drawKey(context, client, "L:" + leftClicks.size(), 8, 80, 34, 18, lDown, theme);
                    drawKey(context, client, "R:" + rightClicks.size(), 44, 80, 34, 18, rDown, theme);
                }
                drawKey(context, client, "SPACE", 8, 100, 70, 15, client.options.jumpKey.isPressed(), theme);
            }

            // 4. Target HUD + Combo + Reach
            LivingEntity target = null;
            if (client.targetedEntity instanceof LivingEntity e && e.isAlive()) target = e;
            else if (lastTarget != null && lastTarget.isAlive() && now - lastTargetTime < 4000) target = lastTarget;

            if (isOn("target_hud") && target != null) {
                int tx = sw / 2 + 14;
                int ty = sh / 2 + 14;
                float hp = target.getHealth();
                float maxHp = Math.max(1.0f, target.getMaxHealth());
                int barW = (int) (126 * Math.min(1.0f, hp / maxHp));

                context.fill(tx, ty, tx + 136, ty + 42, 0xCC101016);
                context.fill(tx, ty, tx + 136, ty + 2, theme);
                context.drawTextWithShadow(client.textRenderer, target.getName().getString(), tx + 5, ty + 5, 0xFFFFFFFF);

                String info = String.format("%.1f HP", hp);
                if (isOn("reach_display")) info += String.format(" | %.1fm", lastHitDistance > 0 ? lastHitDistance : client.player.distanceTo(target));
                if (isOn("combo_counter") && comboCount > 0) info += " | " + comboCount + "x";
                context.drawTextWithShadow(client.textRenderer, info, tx + 5, ty + 16, 0xFFCCCCCC);

                context.fill(tx + 5, ty + 29, tx + 131, ty + 36, 0xFF252532);
                context.fill(tx + 5, ty + 29, tx + 5 + barW, ty + 36, theme);
            }

            // 5. Armor HUD
            if (isOn("armor_hud")) {
                int ax = sw / 2 + 12;
                int ay = sh - 56;
                for (ItemStack armor : client.player.getArmorItems()) {
                    if (!armor.isEmpty()) {
                        context.drawItem(armor, ax, ay);
                        context.drawStackOverlay(client.textRenderer, armor, ax, ay);
                        ax += 18;
                    }
                }
            }

            // 6. Hotbar Glow
            if (isOn("hotbar_highlight")) {
                int slot = client.player.getInventory().selectedSlot;
                int hx = sw / 2 - 91 + slot * 20;
                context.fill(hx, sh - 22, hx + 22, sh - 20, theme);
            }

            // 7. Левая нижняя панель инфо-виджетов (Totems, Gapples, Session, Biome, RAM, Chunk)
            int infoY = sh - 16;
            if (isOn("totem_count")) {
                int totems = countItem(client.player, Items.TOTEM_OF_UNDYING);
                context.drawTextWithShadow(client.textRenderer, "Totems: " + totems, 8, infoY, 0xFFFFD166);
                infoY -= 11;
            }
            if (isOn("item_counter")) {
                int gapples = countItem(client.player, Items.GOLDEN_APPLE) + countItem(client.player, Items.ENCHANTED_GOLDEN_APPLE);
                int pearls = countItem(client.player, Items.ENDER_PEARL);
                context.drawTextWithShadow(client.textRenderer, "Gapple: " + gapples + " | Pearl: " + pearls, 8, infoY, 0xFF80FFDB);
                infoY -= 11;
            }
            if (isOn("entity_radar")) {
                long playersNearby = client.world.getPlayers().stream().filter(p -> p != client.player && p.distanceTo(client.player) < 60).count();
                context.drawTextWithShadow(client.textRenderer, "Players (<60m): " + playersNearby, 8, infoY, playersNearby > 0 ? 0xFFFF5555 : 0xFFAAAAAA);
                infoY -= 11;
            }
            if (isOn("compass_hud")) {
                String dir = client.player.getHorizontalFacing().asString().toUpperCase();
                context.drawTextWithShadow(client.textRenderer, "Facing: " + dir, 8, infoY, 0xFFFFFFFF);
                infoY -= 11;
            }
            if (isOn("biome_hud")) {
                String biome = client.world.getBiome(client.player.getBlockPos()).getIdAsString().replace("minecraft:", "");
                context.drawTextWithShadow(client.textRenderer, "Biome: " + biome, 8, infoY, 0xFFBBBBBB);
                infoY -= 11;
            }
            if (isOn("session_timer")) {
                long sec = (now - startTime) / 1000;
                context.drawTextWithShadow(client.textRenderer, String.format("Session: %02d:%02d", sec / 60, sec % 60), 8, infoY, 0xFFAAAAAA);
                infoY -= 11;
            }
            if (isOn("chunk_hud")) {
                context.drawTextWithShadow(client.textRenderer, "Chunk: " + client.player.getChunkPos().x + ", " + client.player.getChunkPos().z, 8, infoY, 0xFF999999);
                infoY -= 11;
            }
            if (isOn("memory_hud")) {
                long usedMB = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
                context.drawTextWithShadow(client.textRenderer, "RAM: " + usedMB + " MB", 8, infoY, 0xFF999999);
                infoY -= 11;
            }
            if (isOn("saturation_hud")) {
                context.drawTextWithShadow(client.textRenderer, String.format("Sat: %.1f", client.player.getHungerManager().getSaturationLevel()), 8, infoY, 0xFFFFB703);
                infoY -= 11;
            }
            if (isOn("potions_hud")) {
                for (StatusEffectInstance eff : client.player.getStatusEffects()) {
                    String n = eff.getEffectType().value().getName().getString();
                    int s = eff.getDuration() / 20;
                    context.drawTextWithShadow(client.textRenderer, n + " " + (s / 60) + ":" + String.format("%02d", s % 60), 8, infoY, 0xFFE0AAFF);
                    infoY -= 11;
                }
            }

            // 8. Предупреждения по центру экрана (Огонь, Падение, Воздух, Броня)
            int warnY = sh / 2 - 36;
            if (isOn("fire_alert") && client.player.isOnFire()) {
                context.drawCenteredTextWithShadow(client.textRenderer, "! BURNING !", sw / 2, warnY, 0xFFFF4444);
                warnY -= 11;
            }
            if (isOn("fall_warning") && client.player.fallDistance > 4.0f) {
                context.drawCenteredTextWithShadow(client.textRenderer, String.format("FALL: %.1fm", client.player.fallDistance), sw / 2, warnY, 0xFFFFAA00);
                warnY -= 11;
            }
            if (isOn("air_bubbles") && client.player.getAir() < 100) {
                context.drawCenteredTextWithShadow(client.textRenderer, "LOW OXYGEN!", sw / 2, warnY, 0xFF00D4FF);
                warnY -= 11;
            }
            if (isOn("durability_warn")) {
                for (ItemStack armor : client.player.getArmorItems()) {
                    if (!armor.isEmpty() && armor.isDamageable() && (armor.getMaxDamage() - armor.getDamage()) < 35) {
                        context.drawCenteredTextWithShadow(client.textRenderer, "LOW ARMOR DURABILITY!", sw / 2, warnY, 0xFFFF5555);
                        break;
                    }
                }
            }

            // 9. Кастомный прицел (Neon Crosshair + Center Dot + Dynamic)
            int cx = sw / 2;
            int cy = sh / 2;
            int gap = isOn("dynamic_cross") && (Math.abs(client.player.getVelocity().x) > 0.02 || Math.abs(client.player.getVelocity().z) > 0.02) ? 5 : 2;
            if (isOn("custom_crosshair")) {
                context.fill(cx - gap - 4, cy, cx - gap, cy + 1, theme);
                context.fill(cx + gap + 1, cy, cx + gap + 5, cy + 1, theme);
                context.fill(cx, cy - gap - 4, cx + 1, cy - gap, theme);
                context.fill(cx, cy + gap + 1, cx + 1, cy + gap + 5, theme);
            }
            if (isOn("dot_crosshair")) {
                context.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
            }
        });
    }

    private void spawnBurst(net.minecraft.world.World world, Entity target, ParticleEffect type, int count) {
        for (int i = 0; i < count; i++) {
            double ox = (world.random.nextDouble() - 0.5) * 1.1;
            double oy = world.random.nextDouble() * Math.max(0.5, target.getHeight());
            double oz = (world.random.nextDouble() - 0.5) * 1.1;
            world.addParticle(type, target.getX() + ox, target.getY() + oy, target.getZ() + oz, 0, 0.12, 0);
        }
    }

    private void spawnRing(MinecraftClient client, Vec3d pos, double radius, int points, ParticleEffect type) {
        if (client.world == null) return;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2 * i) / points;
            double px = pos.x + Math.cos(angle) * radius;
            double pz = pos.z + Math.sin(angle) * radius;
            client.world.addParticle(type, px, pos.y + 0.05, pz, Math.cos(angle) * 0.04, 0.02, Math.sin(angle) * 0.04);
        }
    }

    private int countItem(PlayerEntity player, net.minecraft.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isOf(item)) total += st.getCount();
        }
        return total;
    }

    private void drawKey(DrawContext context, MinecraftClient client, String label, int x, int y, int w, int h, boolean pressed, int theme) {
        int color = pressed ? ((theme & 0x00FFFFFF) | 0xCC000000) : 0x99101016;
        context.fill(x, y, x + w, y + h, color);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }
}

	"entrypoints": {
		"client": [
			"com.pulsecopy.client.PulseCopyClient"
		]
	},