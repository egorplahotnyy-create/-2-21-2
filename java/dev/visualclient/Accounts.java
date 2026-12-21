package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.util.Uuids;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Switch account: смена офлайн-ника без перезапуска игры. Подходит для серверов в offline-режиме
 * и одиночной игры. Лицензионный вход так не подделать: серверы с проверкой аккаунта такой ник не примут.
 */
public final class Accounts {
    private static final String[] A = {"Dark", "Fast", "Cool", "Neo", "Ice", "Fire", "Mega", "Wolf", "Fox", "Storm",
            "Shadow", "Blaze", "Frost", "Tiger", "Ghost", "Lucky", "Rapid", "Silent", "Crazy", "Royal"};
    private static final String[] B = {"Knight", "Hunter", "Racer", "Pilot", "Rider", "Master", "Builder", "Miner",
            "Gamer", "Player", "Ninja", "Wizard", "Archer", "Pirate", "Raven", "Falcon", "Viking", "Hero"};
    private static final Random RANDOM = new Random();

    private static Session original;
    private static boolean startupApplied;

    public static String current(MinecraftClient mc) {
        return mc.getSession().getUsername();
    }

    public static boolean validNick(String nick) {
        return nick != null && nick.matches("[A-Za-z0-9_]{3,16}");
    }

    public static String randomNick() {
        String nick = A[RANDOM.nextInt(A.length)] + B[RANDOM.nextInt(B.length)] + RANDOM.nextInt(100);
        return nick.length() > 16 ? nick.substring(0, 16) : nick;
    }

    /** Подменяет сессию клиента на офлайн-аккаунт с этим ником. */
    public static boolean switchTo(MinecraftClient mc, String nick) {
        if (!validNick(nick)) return false;
        if (original == null) original = mc.getSession();
        UUID id = Uuids.getOfflinePlayerUuid(nick);
        Session session = new Session(nick, id, "0", Optional.empty(), Optional.empty());
        if (!setSession(mc, session)) return false;
        Config.offlineNick = nick;
        Config.save();
        return true;
    }

    /** Возвращает аккаунт, с которым запущена игра. */
    public static boolean restore(MinecraftClient mc) {
        if (original == null) {
            Config.offlineNick = "";
            Config.save();
            return true;
        }
        boolean ok = setSession(mc, original);
        if (ok) {
            Config.offlineNick = "";
            Config.save();
        }
        return ok;
    }

    /** Поле с сессией ищется по типу: его имя в готовой сборке игры отличается от имени в коде. */
    private static boolean setSession(MinecraftClient mc, Session session) {
        for (Field f : MinecraftClient.class.getDeclaredFields()) {
            if (f.getType() != Session.class) continue;
            try {
                f.setAccessible(true);
                f.set(mc, session);
                return true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                VisualClient.LOGGER.warn("Не удалось сменить аккаунт", e);
            }
        }
        return false;
    }

    /** Один раз после запуска применяет ник, выбранный в прошлый раз. */
    public static void tick(MinecraftClient mc) {
        if (startupApplied) return;
        startupApplied = true;
        if (validNick(Config.offlineNick)) switchTo(mc, Config.offlineNick);
    }
}
