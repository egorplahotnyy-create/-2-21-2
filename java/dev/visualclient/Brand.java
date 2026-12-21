package dev.visualclient;

/** Название клиента, которое показывается в меню, HUD, чате, окне и Discord. */
public final class Brand {
    public static final String NAME = "Jude Client";

    /** Название клиента: заголовок окна, правый верхний угол, Discord. */
    public static final String VERSION_TEXT = "Jude Client";

    /** Строка на экране F3. */
    public static final String F3_TEXT = "Jude Client 1.21.11";

    /**
     * Application ID из discord.com/developers для статуса Discord. Можно вписать сюда перед сборкой
     * (тогда статус работает у всех сразу) или задать в игре командой .discord &lt;id&gt;.
     */
    public static final String DISCORD_APP_ID = "1584431644952240231";

    /** Имя картинки в Discord Developer Portal → Rich Presence → Art Assets (файл assets-discord/logo.png). */
    public static final String DISCORD_IMAGE = "logo";

    public static String first() {
        return "Jude";
    }

    public static String second() {
        return "Client";
    }

    public static String name() {
        return NAME;
    }

    public static String tag() {
        return "JV";
    }
}
