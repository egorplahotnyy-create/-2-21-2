package dev.visualclient.gui;

import dev.visualclient.Accounts;
import dev.visualclient.Brand;
import dev.visualclient.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Switch account: смена офлайн-ника и список сохранённых ников. */
public class AccountScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;
    private String status = "";
    private int statusColor = 0xFFA0A0AC;

    public AccountScreen(Screen parent) {
        super(Text.literal("Switch account"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = Math.max(20, height / 2 - 100);

        field = new TextFieldWidget(textRenderer, cx - 100, y + 40, 200, 20, Text.literal("Ник"));
        field.setMaxLength(16);
        field.setText(Accounts.current(client));
        addDrawableChild(field);
        setInitialFocus(field);

        addDrawableChild(ButtonWidget.builder(Text.literal("Применить"), b -> apply(field.getText()))
                .dimensions(cx - 100, y + 66, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Случайный ник"), b -> {
            field.setText(Accounts.randomNick());
            apply(field.getText());
        }).dimensions(cx + 2, y + 66, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить в список"), b -> {
            String nick = field.getText().trim();
            if (!Accounts.validNick(nick)) {
                say("Ник: 3-16 символов, буквы, цифры и _", false);
                return;
            }
            Config.accountAdd(nick);
            client.setScreen(new AccountScreen(parent));
        }).dimensions(cx - 100, y + 90, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Мой аккаунт"), b -> {
            boolean ok = Accounts.restore(client);
            if (ok) field.setText(Accounts.current(client));
            say(ok ? "Возвращён аккаунт, с которым запущена игра" : "Не удалось вернуть аккаунт", ok);
        }).dimensions(cx + 2, y + 90, 98, 20).build());

        List<String> saved = Config.accounts();
        int shown = Math.min(5, saved.size());
        for (int i = 0; i < shown; i++) {
            String nick = saved.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal(nick), b -> {
                field.setText(nick);
                apply(nick);
            }).dimensions(cx - 100, y + 126 + i * 22, 170, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("x"), b -> {
                Config.accountRemove(nick);
                client.setScreen(new AccountScreen(parent));
            }).dimensions(cx + 74, y + 126 + i * 22, 26, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(cx - 100, height - 28, 200, 20).build());
    }

    private void apply(String raw) {
        String nick = raw.trim();
        if (!Accounts.validNick(nick)) {
            say("Ник: 3-16 символов, буквы, цифры и _", false);
            return;
        }
        if (Accounts.switchTo(client, nick)) {
            say("Теперь вы играете как " + nick + ". Работает на серверах в offline-режиме", true);
        } else {
            say("Не удалось сменить аккаунт", false);
        }
    }

    private void say(String text, boolean ok) {
        status = text;
        statusColor = ok ? 0xFF55E080 : 0xFFFF5566;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xE0101018, 0xE0181028);
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2;
        int y = Math.max(20, height / 2 - 100);
        ctx.drawCenteredTextWithShadow(textRenderer, Brand.name() + "  ·  Switch account", cx, y, Config.accent());
        ctx.drawCenteredTextWithShadow(textRenderer, "Сейчас: " + Accounts.current(client) + " (offline)", cx, y + 16, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Ник", cx - 100, y + 30, 0xFF8A8A96);
        if (!Config.accounts().isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Сохранённые ники", cx - 100, y + 114, 0xFF8A8A96);
        }
        if (!status.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, status, cx, height - 42, statusColor);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
