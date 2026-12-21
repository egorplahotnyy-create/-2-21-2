package dev.visualclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.Map;
import java.util.stream.Stream;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path MAIN = FabricLoader.getInstance().getConfigDir().resolve("visualclient.json");
    private static final Path PROFILES = FabricLoader.getInstance().getConfigDir().resolve("visualclient");

    public static final String[] THEMES = {"Aqua", "Purple", "Red", "Green", "Orange", "Rainbow"};
    private static final int[] COLORS = {0xFF35D0FF, 0xFFB06CFF, 0xFFFF5566, 0xFF55E080, 0xFFFF7A1A};
    private static final int[] COLORS2 = {0xFF7B5CFF, 0xFFFF6CC8, 0xFFFFA05A, 0xFF35D0FF, 0xFFFFB347};

    public static final String[] TARGET_STYLES = {"Card", "Slim", "Ring"};
    public static final String[] SWING_MODES = {"Spin", "Roll", "Flip", "3D"};
    public static final String[] TALLIK_MODES = {"HP", "Always", "Smart"};
    public static final String[] TRAJ_MODES = {"All", "Mine", "Others"};
    public static final int[] ZOOMS = {2, 3, 4, 6, 8};
    public static final double KILLER_RANGE = 6.0;

    public static int theme = 4;
    /** Стиль HUD: 0 классический, 1 плоский (как в Catlavan-подобных клиентах). */
    public static int hudStyle = 0;
    /** Скорость полёта Freecam (базовая 0.1). */
    public static float freecamSpeed = 0.1f;
    /** Команда принятия дружбы без слэша; ник добавляется в конец. */
    public static String friendCommand = "friend accept";
    public static int zoom = 4;
    private static final TreeSet<String> WHITELIST = new TreeSet<>();
    public static String discordId = "";
    public static int tallikHealth = 8;
    public static int tallikMode = 2;
    public static int targetStyle = 0;
    public static int swingMode = 0;
    public static int swingScale = 70;
    public static String npNick = "Protected", npDonate = "";
    /** ViewModel: X, Y, Z и размер в десятых долях. */
    public static int[] vm = {0, 0, 0, 10};
    public static int trajMode = 0;
    public static int optimizerFps = 60;
    /** Выбранные аксессуары: крылья, меч, тотем, броня. 0 = нет. */
    public static int[] accessories = new int[4];
    /** Размер HUD: от 0.5 до 2.0. */
    public static float hudScale = 1.0f;
    /** Размер ESP-меток: от 0.5 до 2.5. */
    public static float espScale = 1.0f;
    /** Скорость полёта gm1 (ванильная 0.05). */
    public static float gm1Speed = 0.05f;
    private static final Map<Integer, String> COM_BINDS = new LinkedHashMap<>();
    /** Интервал AutoDuel в секундах и команда заявки (без слэша). */
    public static int autoDuelSeconds = 8;
    public static String duelCommand = "duel";
    /** Офлайн-ник, выбранный в Switch account, и сохранённые ники. */
    public static String offlineNick = "";
    private static final java.util.LinkedHashSet<String> ACCOUNTS = new java.util.LinkedHashSet<>();
    private static final TreeSet<String> STAFF = new TreeSet<>();

    private static final class Data {
        int theme;
        int hudStyle;
        float freecamSpeed = 0.1f;
        String friendCommand = "friend accept";
        int zoom = 4;
        List<String> whitelist = new ArrayList<>();
        List<Marks.Mark> marks = new ArrayList<>();
        String discordId = "";
        int tallikHealth = 8;
        int tallikMode = 2;
        int targetStyle = 0;
        int swingMode = 0;
        int swingScale = 70;
        String npNick = "Protected", npDonate = "";
        int[] vm = {0, 0, 0, 10};
        int trajMode = 0;
        int optimizerFps = 60;
        int[] accessories;
        float hudScale = 1.0f;
        float espScale = 1.0f;
        float gm1Speed = 0.05f;
        int autoDuelSeconds = 8;
        String duelCommand = "duel";
        String offlineNick = "";
        List<String> accounts = new ArrayList<>();
        List<String> staff = new ArrayList<>();
        Map<String, String> commandBinds = new LinkedHashMap<>();
        Map<String, Entry> modules = new HashMap<>();
    }

    private static final class Entry {
        boolean enabled;
        int x, y;
        Integer key;
    }

    public static void setHudScale(float value) {
        hudScale = Math.round(Math.max(0.5f, Math.min(2.0f, value)) * 10f) / 10f;
    }

    public static void setEspScale(float value) {
        espScale = Math.round(Math.max(0.5f, Math.min(2.5f, value)) * 10f) / 10f;
    }

    public static void setGm1Speed(float value) {
        gm1Speed = Math.round(Math.max(0.05f, Math.min(1.0f, value)) * 100f) / 100f;
    }

    public static Map<Integer, String> comBinds() {
        return new LinkedHashMap<>(COM_BINDS);
    }

    public static void comBindPut(int key, String command) {
        COM_BINDS.put(key, command);
        save();
    }

    public static boolean comBindRemove(int key) {
        boolean removed = COM_BINDS.remove(key) != null;
        if (removed) save();
        return removed;
    }

    public static void setFreecamSpeed(float value) {
        freecamSpeed = Math.round(Math.max(0.1f, Math.min(5.0f, value)) * 100f) / 100f;
    }

    public static List<String> accounts() {
        return new ArrayList<>(ACCOUNTS);
    }

    public static void accountAdd(String nick) {
        ACCOUNTS.add(nick);
        save();
    }

    public static void accountRemove(String nick) {
        ACCOUNTS.remove(nick);
        save();
    }

    public static boolean isStaff(String nick) {
        return nick != null && STAFF.contains(nick.toLowerCase(Locale.ROOT));
    }

    public static boolean staffAdd(String nick) {
        boolean added = STAFF.add(nick.toLowerCase(Locale.ROOT));
        if (added) save();
        return added;
    }

    public static boolean staffRemove(String nick) {
        boolean removed = STAFF.remove(nick.toLowerCase(Locale.ROOT));
        if (removed) save();
        return removed;
    }

    public static void staffClear() {
        STAFF.clear();
        save();
    }

    public static List<String> staff() {
        return new ArrayList<>(STAFF);
    }

    public static boolean isWhitelisted(String nick) {
        return nick != null && WHITELIST.contains(nick.toLowerCase(Locale.ROOT));
    }

    public static boolean whitelistAdd(String nick) {
        boolean added = WHITELIST.add(nick.toLowerCase(Locale.ROOT));
        if (added) save();
        return added;
    }

    public static boolean whitelistRemove(String nick) {
        boolean removed = WHITELIST.remove(nick.toLowerCase(Locale.ROOT));
        if (removed) save();
        return removed;
    }

    public static void whitelistClear() {
        WHITELIST.clear();
        save();
    }

    public static List<String> whitelist() {
        return new ArrayList<>(WHITELIST);
    }

    public static int accent() {
        if (theme < COLORS.length) return COLORS[theme];
        float hue = (System.currentTimeMillis() % 4000L) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    /** Вторая точка градиента темы. */
    public static int accent2() {
        if (theme < COLORS2.length) return COLORS2[theme];
        float hue = ((System.currentTimeMillis() % 4000L) / 4000f + 0.18f) % 1f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    /** Цвет градиента темы, t от 0 до 1. */
    public static int grad(float t) {
        t = Math.max(0f, Math.min(1f, t));
        if (theme < COLORS.length) return Ui.mix(COLORS[theme], COLORS2[theme], t);
        float hue = ((System.currentTimeMillis() % 4000L) / 4000f + t * 0.18f) % 1f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    public static int accentDark() {
        return Ui.mix(accent(), 0xFF000000, 0.55f);
    }

    public static void load() {
        read(MAIN);
    }

    public static void save() {
        if (Panic.on) return;
        write(MAIN);
    }

    private static String clean(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]{1,32}") ? name : "default";
    }

    public static String saveProfile(String name) {
        name = clean(name);
        try {
            Files.createDirectories(PROFILES);
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось создать папку конфигов", e);
        }
        write(PROFILES.resolve(name + ".json"));
        write(MAIN);
        return name;
    }

    public static boolean loadProfile(String name) {
        Path file = PROFILES.resolve(clean(name) + ".json");
        if (!Files.exists(file)) return false;
        read(file);
        write(MAIN);
        return true;
    }

    public static List<String> profiles() {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(PROFILES)) return names;
        try (Stream<Path> files = Files.list(PROFILES)) {
            files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .forEach(n -> names.add(n.substring(0, n.length() - 5)));
        } catch (IOException ignored) {
        }
        return names;
    }

    public static void deleteProfile(String name) {
        try {
            Files.deleteIfExists(PROFILES.resolve(clean(name) + ".json"));
        } catch (java.io.IOException ignored) {
        }
    }

    private static void read(Path file) {
        if (!Files.exists(file)) return;
        try {
            Data data = GSON.fromJson(Files.readString(file), Data.class);
            if (data == null) return;
            theme = Math.floorMod(data.theme, THEMES.length);
            hudStyle = Math.floorMod(data.hudStyle, 2);
            setFreecamSpeed(data.freecamSpeed <= 0f ? 0.1f : data.freecamSpeed);
            friendCommand = data.friendCommand == null || data.friendCommand.isBlank() ? "friend accept" : data.friendCommand.trim();
            zoom = Math.max(2, Math.min(8, data.zoom));
            WHITELIST.clear();
            if (data.whitelist != null) {
                for (String n : data.whitelist) if (n != null && !n.isBlank()) WHITELIST.add(n.toLowerCase(Locale.ROOT));
            }
            if (data.marks != null) Marks.load(data.marks);
            discordId = data.discordId == null ? "" : data.discordId.trim();
            tallikHealth = Math.max(1, Math.min(19, data.tallikHealth));
            tallikMode = Math.floorMod(data.tallikMode, TALLIK_MODES.length);
            targetStyle = Math.floorMod(data.targetStyle, TARGET_STYLES.length);
            swingMode = Math.floorMod(data.swingMode, SWING_MODES.length);
            swingScale = Math.max(40, Math.min(100, data.swingScale));
            if (data.npNick != null) npNick = data.npNick;
            if (data.npDonate != null) npDonate = data.npDonate;
            if (data.vm != null && data.vm.length == 4) vm = data.vm.clone();
            trajMode = Math.floorMod(data.trajMode, TRAJ_MODES.length);
            optimizerFps = Math.max(30, Math.min(240, data.optimizerFps));
            for (int i = 0; i < 4; i++) {
                accessories[i] = data.accessories != null && i < data.accessories.length ? Math.floorMod(data.accessories[i], 4) : 0;
            }
            setHudScale(data.hudScale <= 0f ? 1.0f : data.hudScale);
            setEspScale(data.espScale <= 0f ? 1.0f : data.espScale);
            setGm1Speed(data.gm1Speed <= 0f ? 0.05f : data.gm1Speed);
            autoDuelSeconds = Math.max(3, Math.min(60, data.autoDuelSeconds <= 0 ? 8 : data.autoDuelSeconds));
            duelCommand = data.duelCommand == null || data.duelCommand.isBlank() ? "duel" : data.duelCommand.trim();
            offlineNick = data.offlineNick == null ? "" : data.offlineNick.trim();
            ACCOUNTS.clear();
            if (data.accounts != null) ACCOUNTS.addAll(data.accounts);
            STAFF.clear();
            if (data.staff != null) {
                for (String n : data.staff) if (n != null && !n.isBlank()) STAFF.add(n.toLowerCase(Locale.ROOT));
            }
            COM_BINDS.clear();
            if (data.commandBinds != null) {
                data.commandBinds.forEach((k, v) -> {
                    try {
                        COM_BINDS.put(Integer.parseInt(k), v);
                    } catch (NumberFormatException ignored) {
                    }
                });
            }
            for (Module m : Module.values()) {
                Entry e = data.modules.get(m.name());
                if (e == null) continue;
                m.enabled = e.enabled;
                m.x = e.x;
                m.y = e.y;
                if (e.key != null) m.key = e.key;
            }
        } catch (IOException | RuntimeException e) {
            VisualClient.LOGGER.warn("Не удалось прочитать конфиг {}", file, e);
        }
    }

    private static void write(Path file) {
        Data data = new Data();
        data.theme = theme;
        data.hudStyle = hudStyle;
        data.freecamSpeed = freecamSpeed;
        data.friendCommand = friendCommand;
        data.zoom = zoom;
        data.whitelist = new ArrayList<>(WHITELIST);
        data.marks = Marks.all();
        data.discordId = discordId;
        data.tallikHealth = tallikHealth;
        data.tallikMode = tallikMode;
        data.targetStyle = targetStyle;
        data.swingMode = swingMode;
        data.swingScale = swingScale;
        data.npNick = npNick;
        data.npDonate = npDonate;
        data.vm = vm.clone();
        data.trajMode = trajMode;
        data.optimizerFps = optimizerFps;
        data.accessories = accessories.clone();
        data.hudScale = hudScale;
        data.espScale = espScale;
        data.gm1Speed = gm1Speed;
        data.autoDuelSeconds = autoDuelSeconds;
        data.duelCommand = duelCommand;
        data.offlineNick = offlineNick;
        data.accounts = new ArrayList<>(ACCOUNTS);
        data.staff = new ArrayList<>(STAFF);
        COM_BINDS.forEach((k, v) -> data.commandBinds.put(String.valueOf(k), v));
        for (Module m : Module.values()) {
            Entry e = new Entry();
            e.enabled = m.enabled;
            e.x = m.x;
            e.y = m.y;
            e.key = m.key;
            data.modules.put(m.name(), e);
        }
        try {
            Files.writeString(file, GSON.toJson(data));
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось сохранить конфиг {}", file, e);
        }
    }
}
