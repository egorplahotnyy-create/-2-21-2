package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Метки: название + координаты. Метка видна в мире (название и расстояние) и сразу включает GPS-стрелку.
 * Список хранится в конфиге. Ставится из меню (вкладка «Метки»).
 */
public final class Marks {
    public static final class Mark {
        public String name = "";
        public double x, y, z;
        public boolean hasY;
    }

    private static final List<Mark> LIST = new ArrayList<>();

    public static List<Mark> all() {
        return new ArrayList<>(LIST);
    }

    /** Загрузка из конфига. */
    public static void load(List<Mark> src) {
        LIST.clear();
        if (src == null) return;
        for (Mark m : src) {
            if (m != null && m.name != null && !m.name.isBlank()) LIST.add(m);
        }
    }

    /**
     * Добавляет метку. Координаты: «X Z» или «X Y Z» (разделители: пробел, запятая, точка с запятой, слэш).
     * Возвращает текст ошибки или null, если всё хорошо. Метка с тем же названием заменяется.
     */
    public static String add(String rawName, String coords) {
        String text = coords == null ? "" : coords.trim();
        if (text.isEmpty()) return "Введите координаты";
        String[] parts = text.split("[\\s,;/]+");
        if (parts.length != 2 && parts.length != 3) return "Нужно 2 или 3 числа: X Z или X Y Z";
        double[] v = new double[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                v[i] = Double.parseDouble(parts[i]);
                if (Double.isNaN(v[i]) || Double.isInfinite(v[i]) || Math.abs(v[i]) > 3.0E7) return "Слишком большое число";
            }
        } catch (NumberFormatException e) {
            return "Координаты должны быть числами";
        }
        Mark m = new Mark();
        String name = rawName == null ? "" : rawName.trim();
        if (name.length() > 24) name = name.substring(0, 24);
        m.name = name.isEmpty() ? "Метка " + (LIST.size() + 1) : name;
        if (v.length == 2) {
            m.x = v[0];
            m.z = v[1];
        } else {
            m.x = v[0];
            m.y = v[1];
            m.z = v[2];
            m.hasY = true;
        }
        final String finalName = m.name;
        LIST.removeIf(o -> o.name.equalsIgnoreCase(finalName));
        LIST.add(m);
        Config.save();
        select(m);
        return null;
    }

    public static void remove(Mark m) {
        LIST.remove(m);
        Config.save();
    }

    /** Ведёт к метке: включает GPS-стрелку над прицелом. */
    public static void select(Mark m) {
        Gps.set(m.x, m.z);
        Module.GPS.enabled = true;
    }

    public static String coordsText(Mark m) {
        return (int) Math.floor(m.x) + " " + (m.hasY ? (int) Math.floor(m.y) + " " : "") + (int) Math.floor(m.z);
    }

    public static int distance(Mark m, ClientPlayerEntity p) {
        double dx = m.x - p.getX(), dz = m.z - p.getZ();
        double dy = m.hasY ? m.y - p.getY() : 0;
        return (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    /** Названия и расстояния над точками в мире (как ESP, в экранных координатах). */
    public static void render(DrawContext ctx, MinecraftClient mc, RenderTickCounter counter) {
        if (LIST.isEmpty() || mc.player == null || mc.world == null) return;
        if (!mc.options.getPerspective().isFirstPerson()) return;
        float tp = counter.getTickProgress(true);
        Trajectory.Cam cam = new Trajectory.Cam(mc, ctx, tp);
        ClientPlayerEntity me = mc.player;
        for (Mark m : LIST) {
            double y = m.hasY ? m.y + 0.5 : me.getY() + 1.0;
            double[] pt = cam.project(new Vec3d(m.x, y, m.z));
            if (pt == null) continue;
            boolean active = Gps.isTarget(m.x, m.z);
            String label = m.name + " " + String.format(Locale.ROOT, "%dм", distance(m, me));
            int w = mc.textRenderer.getWidth(label) + 10;
            int px = (int) MathHelper.clamp(pt[0], w / 2.0 + 2, cam.w - w / 2.0 - 2);
            int py = (int) MathHelper.clamp(pt[1], 22, cam.h - 12);
            int color = active ? 0xFF55E080 : Config.accent();
            Ui.rrect(ctx, px - w / 2, py - 16, w, 13, 3, 0xC0101018);
            ctx.fill(px - w / 2 + 3, py - 4, px + w / 2 - 3, py - 3, color);
            ctx.drawTextWithShadow(mc.textRenderer, label, px - w / 2 + 5, py - 13, 0xFFFFFFFF);
            ctx.fill(px - 1, py - 1, px + 2, py + 2, color);
        }
    }
}
