package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

/** Команды в чате, начинающиеся с точки. Сообщения с точкой на сервер не уходят. */
public final class Commands {
    /** Возвращает true, если сообщение можно отправлять на сервер. */
    public static boolean handle(String message) {
        if (!message.startsWith(".")) return true;
        String[] a = message.substring(1).trim().split("\\s+");
        // После .pizdec работает только .prova, остальные сообщения уходят как обычный чат
        if (Panic.on) {
            if (!a[0].equalsIgnoreCase("prova")) return true;
            Panic.restore();
            say("§aJude Client снова включён, всё возвращено как было");
            return false;
        }
        switch (a[0].toLowerCase()) {
            case "cfg" -> cfg(a);
            case "bind" -> bind(a);
            case "bindcom" -> bindcom(message);
            case "toggle", "t" -> toggle(a);
            case "discord" -> discord(a);
            case "discordprov" -> discordprov(a);
            case "wl", "whitelist" -> whitelist(a);
            case "tallik" -> tallik(a);
            case "gps" -> gps(a);
            case "hud", "hudsize" -> hud(a);
            case "esp" -> esp(a);
            case "fly" -> fly(a);
            case "staff" -> staff(a);
            case "freecam", "fc" -> freecam(a);
            case "tpyes" -> tpyes(a);
            case "autoduel", "duel" -> autoduel(a);
            case "gm" -> gm(a);
            case "jv" -> jv(a);
            case "nick" -> nick(a);
            case "disco" -> Disco.toggle();
            case "np" -> np(a);
            case "pizdec" -> Panic.run();
            case "prova" -> say("§7Мод уже включён. .pizdec выключает всё, .prova возвращает");
            case "help", "" -> help();
            default -> say("§cНеизвестная команда. Список: .help");
        }
        return false;
    }

    /** Выполняет текст как в чате: «/команда», «.команда клиента» или обычное сообщение. */
    public static void run(MinecraftClient mc, String text) {
        if (mc.player == null) return;
        if (text.startsWith(".")) handle(text);
        else if (text.startsWith("/")) mc.player.networkHandler.sendChatCommand(text.substring(1));
        else mc.player.networkHandler.sendChatMessage(text);
    }

    private static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[" + Brand.tag() + "]§r " + text), false);
    }

    private static void help() {
        say(".discordprov - написать в чат ваш ник Discord и «жду заявку в друзья»");
        say(".pizdec - выключить всё, .prova - вернуть всё обратно");
        say(".cfg save [имя], .cfg load [имя], .cfg list - конфиги");
        say(".bind <функция> <клавиша|none> - бинд функции (например .bind Killer r)");
        say(".bindcom <клавиша> <команда> - бинд на команду (например .bindcom g /spawn)");
        say(".toggle <функция> - включить или выключить");
        say(".wl add|remove <ник>, .wl list, .wl clear - белый список Killer и Zeroox");
        say(".tallik <hp> - здоровье, при котором берётся тотем (1-19)");
        say(".gps <x> <z> - стрелка над прицелом и метры до метки, .gps clear - убрать");
        say(".hud <0.5-2.0> - размер HUD (также в меню: Visual - HUDSize)");
        say(".esp <0.5-2.5> - размер меток ESP (также в меню: Visual - ESP)");
        say(".fly <0.05-1.0> - скорость полёта gm1 (по умолчанию 0.05)");
        say(".freecam <0.1-5.0> - скорость Freecam");
        say(".tpyes [list|clear|cmd <команда>] - автопринятие друзей вкл/выкл");
        say(".staff add|remove <ник>, .staff list, .staff clear - свой список стаффа для StaffList");
        say(".autoduel <3-60> - интервал сек, .autoduel cmd <команда> - команда заявки (по умолчанию duel)");
        say(".gm <0|1|2|3> - сменить режим игры (нужны права)");
        say(".nick <ник> - сменить офлайн-ник (для серверов без лицензии)");
        say(".discord [Application ID] - статус Discord: без аргумента покажет состояние");
    }

    private static void freecam(String[] a) {
        if (a.length < 2) {
            say("Скорость Freecam: §a" + Config.freecamSpeed + "§r. Использование: .freecam <0.1-5.0>");
            return;
        }
        try {
            Config.setFreecamSpeed(Float.parseFloat(a[1].replace(',', '.')));
            Config.save();
            say("Скорость Freecam: §a" + Config.freecamSpeed);
        } catch (NumberFormatException e) {
            say("§cНужно число от 0.1 до 5.0");
        }
    }

    private static void tpyes(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        switch (sub) {
            case "list" -> {
                var pending = AutoFriend.getPending();
                say(pending.isEmpty() ? "Принятых заявок нет" : "Приняты: " + String.join(", ", pending));
            }
            case "clear" -> {
                AutoFriend.clearPending();
                say("Список очищен");
            }
            case "cmd" -> {
                if (a.length < 3) { say("Сейчас: §a/" + Config.friendCommand + " <ник>"); return; }
                Config.friendCommand = String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length)).replaceFirst("^/", "");
                Config.save();
                say("Команда принятия: §a/" + Config.friendCommand + " <ник>");
            }
            default -> {
                Module.AUTO_FRIEND.enabled = !Module.AUTO_FRIEND.enabled;
                Config.save();
                say("AutoFriend: " + (Module.AUTO_FRIEND.enabled ? "§aON" : "§cOFF"));
            }
        }
    }

    private static void staff(String[] a) {
        String op = a.length > 1 ? a[1].toLowerCase() : "list";
        switch (op) {
            case "add" -> {
                if (a.length < 3) { say("Использование: .staff add <ник>"); return; }
                say(Config.staffAdd(a[2]) ? "Добавлен в стафф: §a" + a[2] : "Уже в списке");
            }
            case "remove", "del" -> {
                if (a.length < 3) { say("Использование: .staff remove <ник>"); return; }
                say(Config.staffRemove(a[2]) ? "Убран: §a" + a[2] : "Такого ника нет в списке");
            }
            case "clear" -> { Config.staffClear(); say("Список стаффа очищен"); }
            default -> say("Стафф: " + (Config.staff().isEmpty() ? "пусто" : String.join(", ", Config.staff())));
        }
    }

    private static void autoduel(String[] a) {
        if (a.length >= 3 && a[1].equalsIgnoreCase("cmd")) {
            Config.duelCommand = a[2].startsWith("/") ? a[2].substring(1) : a[2];
            Config.save();
            say("Команда дуэли: §a/" + Config.duelCommand + " <ник>");
            return;
        }
        if (a.length < 2) {
            say("AutoDuel: §a" + Config.autoDuelSeconds + "с§r, команда §a/" + Config.duelCommand
                    + "§r. Использование: .autoduel <3-60> или .autoduel cmd <команда>");
            return;
        }
        try {
            Config.autoDuelSeconds = Math.max(3, Math.min(60, Integer.parseInt(a[1])));
            Config.save();
            say("Интервал AutoDuel: §a" + Config.autoDuelSeconds + "с");
        } catch (NumberFormatException e) {
            say("§cНужно число от 3 до 60");
        }
    }


    /**
     * Команды Jude Visulas для настоящих серверных действий.
     * В одиночном мире выполняются встроенным сервером; в мультиплеере
     * отправляются как обычные vanilla-команды и требуют прав оператора.
     */
    private static void jv(String[] a) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (a.length < 2) {
            say("Использование: .jv creative | survival | sword | give <item_id> [1-64]");
            return;
        }
        String sub = a[1].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "creative", "survival" -> {
                net.minecraft.world.GameMode mode = sub.equals("creative")
                        ? net.minecraft.world.GameMode.CREATIVE : net.minecraft.world.GameMode.SURVIVAL;
                Gm1.request(mc, mode);
                say("Отправлен запрос на настоящий режим " + mode.getId()
                        + ". Сервер применит его только при наличии прав.");
            }
            case "sword" -> {
                // 1.21+ item-component syntax. This is a real server-side item,
                // not a client-side inventory illusion.
                runServerCommand(mc, "give @s minecraft:netherite_sword[minecraft:attribute_modifiers=[{id:\"jude:damage_32000\",type:\"minecraft:attack_damage\",amount:32000.0,operation:\"add_value\",slot:\"mainhand\"}]] 1",
                        "Запрошен настоящий меч с +32000 к атаке. Нужны права оператора.");
            }
            case "give" -> {
                if (a.length < 3) {
                    say("Использование: .jv give <item_id> [1-64]");
                    return;
                }
                String id = a[2].toLowerCase(java.util.Locale.ROOT);
                if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
                    say("§cУкажи ID предмета в формате minecraft:diamond.");
                    return;
                }
                int count = 1;
                if (a.length >= 4) {
                    try { count = Integer.parseInt(a[3]); }
                    catch (NumberFormatException ex) { say("§cКоличество должно быть от 1 до 64."); return; }
                }
                if (count < 1 || count > 64) {
                    say("§cКоличество должно быть от 1 до 64.");
                    return;
                }
                runServerCommand(mc, "give @s " + id + " " + count,
                        "Запрошена настоящая выдача " + id + " x" + count + ". Нужны права оператора.");
            }
            default -> say("Команды: .jv creative, .jv survival, .jv sword, .jv give <item_id> [1-64]");
        }
    }

    private static void runServerCommand(MinecraftClient mc, String command, String successMessage) {
        var integrated = mc.getServer();
        if (integrated != null && mc.player != null) {
            var serverPlayer = integrated.getPlayerManager().getPlayer(mc.player.getUuid());
            if (serverPlayer != null) {
                integrated.execute(() -> integrated.getCommandManager()
                        .executeWithPrefix(serverPlayer.getCommandSource(), command));
                say(successMessage);
                return;
            }
        }
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendChatCommand(command);
            say(successMessage);
        } else {
            say("§cНет подключения к серверу.");
        }
    }

    private static void gm(String[] a) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a.length < 2) { say("Использование: .gm <0|1|2|3>"); return; }
        net.minecraft.world.GameMode mode = switch (a[1].toLowerCase()) {
            case "0", "s", "survival" -> net.minecraft.world.GameMode.SURVIVAL;
            case "1", "c", "creative" -> net.minecraft.world.GameMode.CREATIVE;
            case "2", "a", "adventure" -> net.minecraft.world.GameMode.ADVENTURE;
            case "3", "sp", "spectator" -> net.minecraft.world.GameMode.SPECTATOR;
            default -> null;
        };
        if (mode == null) { say("§cРежимы: 0 1 2 3"); return; }
        Gm1.request(mc, mode);
        say("Запрошен режим: §a" + mode.getId());
    }

    private static void nick(String[] a) {
        if (a.length < 2) { say("Ник: §a" + Accounts.current(MinecraftClient.getInstance()) + "§r. Использование: .nick <ник>"); return; }
        say(Accounts.switchTo(MinecraftClient.getInstance(), a[1]) ? "Теперь вы: §a" + a[1] + "§r (офлайн, перезайдите на сервер)" : "§cНик: 3-16 символов, A-Z a-z 0-9 _");
    }

    private static void esp(String[] a) {
        if (a.length < 2) {
            say("Размер ESP: §ax" + Config.espScale + "§r. Использование: .esp <0.5-2.5>");
            return;
        }
        try {
            Config.setEspScale(Float.parseFloat(a[1].replace(',', '.')));
            Config.save();
            say("Размер ESP: §ax" + Config.espScale);
        } catch (NumberFormatException e) {
            say("§cНужно число от 0.5 до 2.5");
        }
    }

    private static void fly(String[] a) {
        if (a.length < 2) {
            say("Скорость полёта gm1: §a" + Config.gm1Speed + "§r. Использование: .fly <0.05-1.0>");
            return;
        }
        try {
            Config.setGm1Speed(Float.parseFloat(a[1].replace(',', '.')));
            Config.save();
            say("Скорость полёта gm1: §a" + Config.gm1Speed);
        } catch (NumberFormatException e) {
            say("§cНужно число от 0.05 до 1.0");
        }
    }

    /** .np nick <ник>, .np donate <текст, цвета через &>, .np reset. */
    private static void np(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String value = a.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length)) : "";
        value = value.replace('&', '\u00a7');
        if (sub.equals("nick") && !value.isEmpty() && value.length() <= 32) {
            Config.npNick = value;
        } else if (sub.equals("donate") && value.length() <= 32) {
            Config.npDonate = value;
        } else if (sub.equals("reset")) {
            Config.npNick = "Protected";
            Config.npDonate = "";
        } else {
            say("Использование: .np nick <ник> | .np donate <донат> | .np reset");
            return;
        }
        Module.NAME_PROTECT.enabled = true;
        Config.save();
        say("Теперь вы видите себя так: " + Config.npDonate + "§r " + Config.npNick);
    }

    private static void cfg(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String name = a.length > 2 ? a[2] : "default";
        switch (sub) {
            case "save" -> say("Конфиг сохранён: §a" + Config.saveProfile(name));
            case "load" -> say(Config.loadProfile(name) ? "Конфиг загружен: §a" + name : "§cКонфиг не найден: " + name);
            case "list" -> {
                List<String> list = Config.profiles();
                say(list.isEmpty() ? "Сохранённых конфигов нет" : "Конфиги: " + String.join(", ", list));
            }
            default -> say("Использование: .cfg save|load|list [имя]");
        }
    }

    private static void bind(String[] a) {
        if (a.length < 3) {
            say("Использование: .bind <функция> <клавиша|none>");
            return;
        }
        Module m = Module.byName(a[1]);
        int key = Binds.parse(a[2]);
        if (m == null) {
            say("§cНет такой функции: " + a[1]);
        } else if (key == -2) {
            say("§cНеизвестная клавиша: " + a[2] + " (примеры: g, f4, right.shift, none)");
        } else {
            m.key = key;
            Config.save();
            say(m.title + ": бинд " + (key < 0 ? "снят" : "§a" + Binds.name(key)));
        }
    }

    /** .bindcom <клавиша> <команда>, .bindcom list, .bindcom remove <клавиша>. */
    private static void bindcom(String message) {
        int space = message.indexOf(' ');
        String rest = space < 0 ? "" : message.substring(space + 1).trim();
        if (rest.isEmpty()) {
            say("Использование: .bindcom <клавиша> <команда>, например .bindcom g /spawn");
            say("Ещё: .bindcom list, .bindcom remove <клавиша>");
            return;
        }
        String[] t = rest.split("\\s+", 2);
        if (t[0].equalsIgnoreCase("list")) {
            Map<Integer, String> all = Config.comBinds();
            if (all.isEmpty()) say("Биндов на команды нет");
            for (Map.Entry<Integer, String> e : all.entrySet()) {
                say("[" + Binds.name(e.getKey()) + "] " + e.getValue());
            }
            return;
        }
        if (t[0].equalsIgnoreCase("remove") || t[0].equalsIgnoreCase("del")) {
            int key = t.length > 1 ? Binds.parse(t[1]) : -2;
            say(key >= 0 && Config.comBindRemove(key) ? "Бинд снят: " + Binds.name(key) : "§cТакого бинда нет");
            return;
        }
        int key = Binds.parse(t[0]);
        String command = t.length > 1 ? t[1].trim() : "";
        if (key < 0) {
            // Клавиша может стоять и в конце: .bindcom /spawn g
            int last = rest.lastIndexOf(' ');
            if (last > 0) {
                int k2 = Binds.parse(rest.substring(last + 1));
                if (k2 >= 0) {
                    key = k2;
                    command = rest.substring(0, last).trim();
                }
            }
        }
        if (key < 0 || command.isEmpty()) {
            say("§cНе понял. Пример: .bindcom g /spawn (клавиши: g, f4, right.shift)");
            return;
        }
        Config.comBindPut(key, command);
        say("Клавиша §a" + Binds.name(key) + "§r теперь выполняет: " + command);
    }

    private static void toggle(String[] a) {
        Module m = a.length > 1 ? Module.byName(a[1]) : null;
        if (m == null) {
            say("§cУкажите функцию: .toggle <функция>");
            return;
        }
        m.enabled = !m.enabled;
        Config.save();
        say(m.title + (m.enabled ? " §aON" : " §cOFF"));
    }

    private static void whitelist(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String nick = a.length > 2 ? a[2] : "";
        switch (sub) {
            case "add" -> {
                if (!nick.matches("\\w{1,16}")) say("Ник: 1-16 символов, буквы, цифры и _");
                else say(Config.whitelistAdd(nick) ? "Добавлен в белый список: §a" + nick : nick + " уже в списке");
            }
            case "remove", "del" ->
                    say(Config.whitelistRemove(nick) ? "Убран из списка: §a" + nick : "Такого ника нет в списке");
            case "clear" -> {
                Config.whitelistClear();
                say("Белый список очищен");
            }
            case "list" -> {
                List<String> list = Config.whitelist();
                say(list.isEmpty() ? "Белый список пуст" : "Белый список: " + String.join(", ", list));
            }
            default -> say("Использование: .wl add|remove <ник>, .wl list, .wl clear");
        }
    }

    private static void tallik(String[] a) {
        try {
            int hp = Integer.parseInt(a[1]);
            if (hp < 1 || hp > 19) throw new NumberFormatException();
            Config.tallikHealth = hp;
            Config.save();
            say("Tallik: тотем при здоровье §a" + hp + "§r или ниже (" + hp / 2.0 + " сердец)");
        } catch (RuntimeException e) {
            say("Tallik сейчас: " + Config.tallikHealth + " HP. Изменить: .tallik <1-19>");
        }
    }

    private static void gps(String[] a) {
        if (a.length >= 2 && a[1].equalsIgnoreCase("clear")) {
            Gps.clear();
            say("Метка убрана");
            return;
        }
        try {
            double x = Double.parseDouble(a[1]);
            double z = Double.parseDouble(a[2]);
            Gps.set(x, z);
            Module.GPS.enabled = true;
            MinecraftClient mc = MinecraftClient.getInstance();
            String dist = mc.player == null ? "" : ", до неё " + Gps.distance(mc.player) + " м";
            say("Метка поставлена: X " + (int) x + ", Z " + (int) z + dist + ". Бегите по стрелке над прицелом");
        } catch (RuntimeException e) {
            say("Использование: .gps <x> <z> или .gps clear");
        }
    }

    private static void hud(String[] a) {
        try {
            float v = Float.parseFloat(a[1].replace(',', '.'));
            Config.setHudScale(v);
            Config.save();
            say("Размер HUD: §ax" + Config.hudScale);
        } catch (RuntimeException e) {
            say("Размер HUD сейчас x" + Config.hudScale + ". Изменить: .hud <0.5-2.0>");
        }
    }

    /** .discordprov: пишет в чат «Мой дс @ник жду заявку в друзья». Ник берётся из запущенного Discord сам. */
    private static void discordprov(String[] a) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (a.length > 1) {
            sendDiscord(mc, a[1]);
            return;
        }
        say("§7Узнаю ваш ник в Discord...");
        DiscordRpc.fetchUser(name -> mc.execute(() -> {
            if (name.isEmpty()) say("§cНе удалось узнать ник: откройте приложение Discord или введите .discordprov <ник>");
            else sendDiscord(mc, name);
        }));
    }

    private static void sendDiscord(MinecraftClient mc, String name) {
        if (mc.player == null) return;
        String n = name.startsWith("@") ? name.substring(1) : name;
        mc.player.networkHandler.sendChatMessage("Мой дс @" + n + " жду заявку в друзья");
    }

    private static void discord(String[] a) {
        if (a.length < 2) {
            say("Discord: §a" + DiscordRpc.status() + "§r, ID: " + (DiscordRpc.appId().isBlank() ? "§cне задан" : "§aзадан"));
            say("Создайте приложение на discord.com/developers, скопируйте Application ID и выполните .discord <id>");
            return;
        }
        if (!a[1].matches("\\d{15,25}")) {
            say("§cApplication ID состоит только из цифр: .discord <id>");
            return;
        }
        Config.discordId = a[1];
        Config.save();
        say(Module.DISCORD.enabled ? "ID сохранён, подключаюсь к Discord (он должен быть запущен)"
                : "ID сохранён. Включите функцию Discord в меню или командой .toggle Discord");
    }
}
