package dev.visualclient.gui;

import dev.visualclient.AutoFriend;
import dev.visualclient.Binds;
import dev.visualclient.Brand;
import dev.visualclient.Config;
import dev.visualclient.Marks;
import dev.visualclient.Module;
import dev.visualclient.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int GAP = 4, HEAD = 22, ROW = 15, COUNT = 7, MARKS = 4, FRIENDS = 5, CFG = 6;
    private static final int PANEL = 0xE61A1630, ROW_BG = 0x12A0A8FF, WHITE = 0xFFFFFFFF, GREY = 0xFF9A9AB8;
    private static final int ON_BG = 0x385A64F0, ACCENT = 0xFF7C7CFF, GLOW = 0x8B6CFF;
    private static final int[] scroll = new int[COUNT];
    private static Module expanded;

    private record Hit(int x, int y, int w, int h, IntConsumer action) { }

    private final List<Hit> hits = new ArrayList<>();
    private final int[] maxScroll = new int[COUNT];
    private final boolean[] down = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private Module hovered, binding;
    private TextFieldWidget search, markName, markCoords, friendNick, cfgName;
    private String status = "";
    private int statusColor = WHITE;
    private long statusUntil;
    private int clipTop, clipBottom;

    public ClickGuiScreen() {
        super(Text.literal(Brand.name()));
    }

    private int pw() { return Math.min(104, (width - 8 - GAP * (COUNT - 1)) / COUNT); }
    private int ph() { return Math.max(100, Math.min(250, height - 56)); }
    private int px(int col) { return (width - pw() * COUNT - GAP * (COUNT - 1)) / 2 + col * (pw() + GAP); }
    private int py() { return Math.max(4, (height - ph() - 44) / 2); }
    private int footY() { return py() + ph() + 6; }

    private TextFieldWidget field(TextFieldWidget old, int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x + 4, y + 3, w - 8, 11, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(max);
        f.setDrawsBackground(false);
        f.setText(old == null ? "" : old.getText());
        addDrawableChild(f);
        return f;
    }

    private void input(DrawContext ctx, TextFieldWidget f, int mx, int my, float delta) {
        Ui.rrect(ctx, f.getX() - 4, f.getY() - 3, f.getWidth() + 8, 14, 3, f.isFocused() ? 0xF02C2852 : 0xF0201C3A);
        f.render(ctx, mx, my, delta);
    }

    @Override
    protected void init() {
        search = field(search, width / 2 - 60, footY(), 120, "Поиск...", 24);
        markName = field(markName, px(MARKS) + 4, py() + HEAD, pw() - 8, "Название", 24);
        markCoords = field(markCoords, px(MARKS) + 4, py() + HEAD + 17, pw() - 8, "X Y Z", 40);
        friendNick = field(friendNick, px(FRIENDS) + 4, py() + HEAD, pw() - 8, "Ник друга", 16);
        cfgName = field(cfgName, px(CFG) + 4, py() + HEAD, pw() - 8, "Имя", 16);
        long window = GLFW.glfwGetCurrentContext();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            down[k] = window != 0 && GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
        }
    }

    private boolean typing() {
        return search.isFocused() || markName.isFocused() || markCoords.isFocused() || friendNick.isFocused() || cfgName.isFocused();
    }

    private void setStatus(String text, int color) {
        status = text;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 3500;
    }

    /** Кликабельная область: обрезается по видимой части панели. */
    private boolean area(int mx, int my, int x, int y, int w, int h, IntConsumer action) {
        int top = Math.max(y, clipTop), bottom = Math.min(y + h, clipBottom);
        if (bottom <= top) return false;
        hits.add(new Hit(x, top, w, bottom - top, action));
        return Ui.in(mx, my, x, top, w, bottom - top);
    }

    private void chipRow(DrawContext ctx, int mx, int my, int x, int y, int w, String label, boolean on, Runnable run) {
        boolean hot = area(mx, my, x, y, w, 12, b -> run.run());
        Ui.rrect(ctx, x, y, w, 12, 3, on ? Ui.alpha(ACCENT, 0x70) : hot ? 0x28FFFFFF : 0x0CFFFFFF);
        Ui.text(ctx, textRenderer, Ui.trim(textRenderer, label, w - 8), x + 4, y + 2, on ? WHITE : GREY);
    }

    private static boolean hasSettings(Module m) {
        return switch (m) {
            case OPTIMIZER, ACCESSORIES, VIEW_MODEL, ZOOM, TARGET_HUD, SWING_ANIM, TRAJECTORY, TALLIK, AUTO_DUEL, ESP, HUD_SCALE, FREECAM, GM1 -> true;
            default -> false;
        };
    }

    /** Раскрытые настройки под функцией. Возвращает новый y. */
    private int settings(DrawContext ctx, int mx, int my, int x, int y, int w, Module m) {
        List<String> names = new ArrayList<>();
        List<Boolean> on = new ArrayList<>();
        List<Runnable> run = new ArrayList<>();
        BiConsumer<String, Runnable> add = (n, r) -> { names.add(n); on.add(false); run.add(r); };
        add.accept(binding == m ? "Нажмите клавишу..." : "Бинд: " + Binds.name(m.key), () -> binding = m);
        String[] modes = null;
        int current = 0;
        IntConsumer pick = null;
        switch (m) {
            case TARGET_HUD -> { modes = Config.TARGET_STYLES; current = Config.targetStyle; pick = i -> Config.targetStyle = i; }
            case SWING_ANIM -> {
                modes = Config.SWING_MODES; current = Config.swingMode; pick = i -> Config.swingMode = i;
                add.accept("Размер: " + Config.swingScale + "%",
                        () -> Config.swingScale = Config.swingScale <= 50 ? 100 : Config.swingScale - 10);
            }
            case ACCESSORIES -> add.accept("Выбрать с картинками", () -> client.setScreen(new AccessoriesScreen(this)));
            case OPTIMIZER -> add.accept("Цель: " + Config.optimizerFps + " FPS (ступень " + dev.visualclient.Optimizer.level + ")",
                    () -> Config.optimizerFps = Config.optimizerFps < 60 ? 60 : Config.optimizerFps < 90 ? 90
                            : Config.optimizerFps < 120 ? 120 : Config.optimizerFps < 144 ? 144 : 60);
            case TRAJECTORY -> { modes = Config.TRAJ_MODES; current = Config.trajMode; pick = i -> Config.trajMode = i; }
            case TALLIK -> {
                modes = Config.TALLIK_MODES; current = Config.tallikMode; pick = i -> Config.tallikMode = i;
                add.accept("HP <= " + Config.tallikHealth,
                        () -> Config.tallikHealth = Config.tallikHealth >= 14 ? 4 : Config.tallikHealth + 2);
            }
            case ZOOM -> add.accept("Зум: x" + Config.zoom, ClickGuiScreen::nextZoom);
            case AUTO_DUEL -> add.accept("Интервал: " + Config.autoDuelSeconds + "s", () -> dev.visualclient.AutoDuel.nextInterval());
            case FREECAM -> add.accept(String.format("Скорость: %.1f", Config.freecamSpeed / 0.1f), () -> dev.visualclient.Freecam.nextSpeed());
            case GM1 -> add.accept(String.format("Скорость: %.2f", Config.gm1Speed), () -> dev.visualclient.Gm1.nextSpeed());
            case ESP -> {
                add.accept(String.format("Больше (x%.1f)", Config.espScale), () -> Config.setEspScale(Config.espScale + 0.1f));
                add.accept("Меньше", () -> Config.setEspScale(Config.espScale - 0.1f));
            }
            case HUD_SCALE -> {
                add.accept(String.format("Больше (x%.1f)", Config.hudScale), () -> Config.setHudScale(Config.hudScale + 0.1f));
                add.accept("Меньше", () -> Config.setHudScale(Config.hudScale - 0.1f));
            }
            case VIEW_MODEL -> {
                String[] axis = {"В стороны", "Вверх/вниз", "Вперёд/назад", "Размер"};
                for (int i = 0; i < 4; i++) {
                    int k = i;
                    add.accept(axis[i] + " + (" + Config.vm[i] / 10f + ")", () -> Config.vm[k] = Math.min(k == 3 ? 15 : 10, Config.vm[k] + 1));
                    add.accept(axis[i] + " -", () -> Config.vm[k] = Math.max(k == 3 ? 3 : -10, Config.vm[k] - 1));
                }
                add.accept("Сброс", () -> Config.vm = new int[]{0, 0, 0, 10});
            }
            default -> { }
        }
        if (modes != null) {
            for (int i = 0; i < modes.length; i++) {
                int index = i;
                IntConsumer p = pick;
                names.add(modes[i]);
                on.add(i == current);
                run.add(() -> p.accept(index));
            }
        }
        for (int i = 0; i < names.size(); i++) {
            chipRow(ctx, mx, my, x + 3, y, w - 6, names.get(i), on.get(i), run.get(i));
            y += 13;
        }
        return y + 2;
    }

    private int modules(DrawContext ctx, int mx, int my, int x, int y, int w, Module.Category cat) {
        String q = search.getText().trim().toLowerCase();
        for (Module m : Module.values()) {
            if (m.category != cat) continue;
            if (!q.isEmpty() && !m.title.toLowerCase().contains(q) && !m.description.toLowerCase().contains(q)) continue;
            int ry = y;
            boolean hot = area(mx, my, x, ry, w, ROW - 2, button -> {
                // ЛКМ: вкл/выкл (точки справа: настройки), ПКМ: настройки, СКМ: бинд
                if (button == 2) binding = m;
                else if (button == 1 || mx >= x + w - 14 || m == Module.HUD_SCALE) expanded = expanded == m ? null : m;
                else m.enabled = !m.enabled;
            });
            if (hot) hovered = m;
            Ui.rrect(ctx, x, ry, w, ROW - 2, 3, m.enabled ? ON_BG : hot ? 0x24FFFFFF : ROW_BG);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, m.title, w - 20), x + 5, ry + 3, m.enabled ? WHITE : 0xFFC8C8D4);
            if (hasSettings(m) || m.key >= 0) Ui.text(ctx, textRenderer, "...", x + w - 11, ry + 1, GREY);
            y += ROW;
            if (expanded == m) y = settings(ctx, mx, my, x, y, w, m);
        }
        return y;
    }

    private int marks(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (Marks.Mark m : new ArrayList<>(Marks.all())) {
            int ry = y;
            boolean hot = area(mx, my, x, ry, w, 23, b -> {
                if (mx >= x + w - 14) {
                    Marks.remove(m);
                    setStatus("Метка удалена: " + m.name, 0xFFFFC857);
                } else {
                    Marks.select(m);
                    setStatus("Ведём к метке: " + m.name, 0xFF55E080);
                }
            });
            Ui.rrect(ctx, x, ry, w, 23, 3, hot ? 0x24FFFFFF : ROW_BG);
            String sub = Marks.coordsText(m) + (client != null && client.player != null ? "  " + Marks.distance(m, client.player) + "м" : "");
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, m.name, w - 20), x + 5, ry + 3, WHITE);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, sub, w - 10), x + 5, ry + 13, GREY);
            Ui.text(ctx, textRenderer, "x", x + w - 9, ry + 3, 0xFFFF8899);
            y += 25;
        }
        return y;
    }

    private int friends(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (String nick : new ArrayList<>(Config.whitelist())) {
            int ry = y;
            boolean hot = area(mx, my, x, ry, w, ROW - 2, b -> {
                Config.whitelistRemove(nick);
                setStatus("Убран из друзей: " + nick, 0xFFFFC857);
            });
            Ui.rrect(ctx, x, ry, w, ROW - 2, 3, hot ? 0x40FF5566 : ROW_BG);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, nick, w - 20), x + 5, ry + 3, 0xFF8DF0AE);
            Ui.text(ctx, textRenderer, "x", x + w - 9, ry + 3, GREY);
            y += ROW;
        }
        return y;
    }

    /** Клик по имени загружает конфиг, по крестику удаляет. */
    private int configs(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (String name : Config.profiles()) {
            boolean hot = area(mx, my, x, y, w, ROW - 2, b -> {
                if (mx >= x + w - 14) {
                    Config.deleteProfile(name);
                    setStatus("Удалён: " + name, 0xFFFFC857);
                } else if (Config.loadProfile(name)) {
                    Config.save();
                    setStatus("Загружен: " + name, 0xFF55E080);
                }
            });
            Ui.rrect(ctx, x, y, w, ROW - 2, 3, hot ? 0x24FFFFFF : ROW_BG);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, name, w - 20), x + 5, y + 3, WHITE);
            Ui.text(ctx, textRenderer, "x", x + w - 9, y + 3, 0xFFFF8899);
            y += ROW;
        }
        return y;
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, String label, Runnable run) {
        boolean hot = area(mx, my, x, y, w, 14, b -> run.run());
        Ui.rrect(ctx, x, y, w, 14, 3, hot ? Ui.alpha(ACCENT, 0x80) : Ui.alpha(ACCENT, 0x40));
        Ui.ctext(ctx, textRenderer, Ui.trim(textRenderer, label, w - 4), x + w / 2, y + 3, WHITE);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        hits.clear();
        hovered = null;
        ctx.fill(0, 0, width, height, 0x60000000);
        Module.Category[] cats = Module.Category.values();
        int w = pw(), top = py(), bottom = top + ph();
        for (int col = 0; col < COUNT; col++) {
            int x = px(col);
            clipTop = 0;
            clipBottom = height;
            // Сияние: несколько прозрачных слоёв, к краю всё слабее
            for (int k = 7; k >= 1; k--) Ui.rrect(ctx, x - k, top - k, w + 2 * k, ph() + 2 * k, 7 + k, Ui.alpha(GLOW, 0x07));
            Ui.rrect(ctx, x - 1, top - 1, w + 2, ph() + 2, 8, Ui.alpha(GLOW, 0x38));
            Ui.rrect(ctx, x, top, w, ph(), 7, PANEL);
            String title = col < cats.length ? cats[col].label : col == MARKS ? "Метки" : col == FRIENDS ? "Друзья" : "Конфиги";
            Ui.btext(ctx, textRenderer, title, x + (w - Ui.btw(textRenderer, title)) / 2, top + 7, WHITE);
            int start = top + HEAD;
            if (col == MARKS) {
                input(ctx, markName, mouseX, mouseY, delta);
                input(ctx, markCoords, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, x + 4, start + 34, w - 8, "Добавить", this::doneMark);
                start += 52;
            } else if (col == FRIENDS) {
                input(ctx, friendNick, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, x + 4, start + 17, w - 8, "Добавить", this::doneFriend);
                start += 35;
            } else if (col == CFG) {
                input(ctx, cfgName, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, x + 4, start + 17, w - 8, "Сохранить", () -> {
                    String n = cfgName.getText().isBlank() ? "default" : cfgName.getText().trim();
                    setStatus("Сохранено: " + Config.saveProfile(n), 0xFF55E080);
                });
                start += 35;
            }
            clipTop = start;
            clipBottom = bottom - 4;
            ctx.enableScissor(x, clipTop, x + w, clipBottom);
            int y = start - scroll[col];
            int end = col < cats.length ? modules(ctx, mouseX, mouseY, x + 4, y, w - 8, cats[col])
                    : col == MARKS ? marks(ctx, mouseX, mouseY, x + 4, y, w - 8)
                    : col == FRIENDS ? friends(ctx, mouseX, mouseY, x + 4, y, w - 8)
                    : configs(ctx, mouseX, mouseY, x + 4, y, w - 8);
            ctx.disableScissor();
            maxScroll[col] = Math.max(0, end + scroll[col] - clipBottom);
            scroll[col] = Math.min(scroll[col], maxScroll[col]);
        }

        clipTop = 0;
        clipBottom = height;
        input(ctx, search, mouseX, mouseY, delta);
        int right = width / 2 + 66, left = width / 2 - 66;
        button(ctx, mouseX, mouseY, left - 76, footY(), 76, "HUD: " + (Config.hudStyle == 1 ? "Flat" : "Glass"),
                () -> Config.hudStyle = 1 - Config.hudStyle);
        button(ctx, mouseX, mouseY, right, footY(), 82, "Theme: " + Config.THEMES[Config.theme],
                () -> Config.theme = (Config.theme + 1) % Config.THEMES.length);
        button(ctx, mouseX, mouseY, right + 86, footY(), 52, "Edit HUD",
                () -> client.setScreen(new HudEditorScreen(this)));
        String info = System.currentTimeMillis() < statusUntil ? status
                : hovered != null ? hovered.description : "ЛКМ: вкл  ПКМ: настройки  СКМ: бинд";
        Ui.ctext(ctx, textRenderer, Ui.trim(textRenderer, info, width - 8), width / 2, footY() + 20,
                System.currentTimeMillis() < statusUntil ? statusColor : GREY);
        pollKeys();
    }

    private void doneMark() {
        String err = Marks.add(markName.getText(), markCoords.getText());
        if (err != null) {
            setStatus(err, 0xFFFF5566);
            return;
        }
        setStatus("Метка поставлена", 0xFF55E080);
        markName.setText("");
        markCoords.setText("");
    }

    private void doneFriend() {
        String nick = friendNick.getText().trim();
        if (!nick.matches("[A-Za-z0-9_]{1,16}")) {
            setStatus("Ник: 1-16 символов, латиница, цифры, _", 0xFFFF5566);
            return;
        }
        if (Config.isWhitelisted(nick)) {
            Config.whitelistRemove(nick);
            setStatus("Убран из друзей: " + nick, 0xFFFFC857);
        } else {
            Config.whitelistAdd(nick);
            setStatus("Добавлен в друзья: " + nick, 0xFF55E080);
        }
        friendNick.setText("");
    }

    /** Нажатие клавиши над функцией назначает бинд; закрытие по клавише меню (I). */
    private void pollKeys() {
        long window = GLFW.glfwGetCurrentContext();
        if (window == 0) return;
        if (typing()) {
            for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) down[k] = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
            return;
        }
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean d = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
            if (d && !down[k]) {
                if (k == GLFW.GLFW_KEY_I || k == dev.visualclient.VisualClient.guiKeyCode()) {
                    close();
                    return;
                }
                Module t = binding != null ? binding : hovered;
                if (t != null && k != GLFW.GLFW_KEY_ESCAPE) {
                    t.key = (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE) ? -1 : k;
                    binding = null;
                }
            }
            down[k] = d;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        TextFieldWidget picked = null;
        for (TextFieldWidget f : new TextFieldWidget[]{search, markName, markCoords, friendNick, cfgName}) {
            f.setFocused(false);
            if (Ui.in(mx, my, f.getX(), f.getY(), f.getWidth(), f.getHeight())) picked = f;
        }
        setFocused(picked);
        if (picked != null) {
            picked.setFocused(true);
            return picked.mouseClicked(click, doubled);
        }
        for (Hit h : hits) {
            if (Ui.in(mx, my, h.x(), h.y(), h.w(), h.h())) {
                h.action().accept(click.button());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    /** Колесо прокручивает ту панель, над которой курсор. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        for (int col = 0; col < COUNT; col++) {
            if (Ui.in(mouseX, mouseY, px(col), py(), pw(), ph())) {
                scroll[col] = Math.max(0, Math.min(maxScroll[col], scroll[col] - (int) Math.signum(vertical) * ROW));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private static void nextZoom() {
        int i = 0;
        while (i < Config.ZOOMS.length && Config.ZOOMS[i] <= Config.zoom) i++;
        Config.zoom = Config.ZOOMS[i % Config.ZOOMS.length];
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
