package dev.visualclient.gui;

import dev.visualclient.Accessories;
import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Выбор аксессуаров по картинкам. Повторный клик по выбранному снимает его. */
public class AccessoriesScreen extends Screen {
    private final Screen parent;

    public AccessoriesScreen(Screen parent) {
        super(Text.literal("Accessories"));
        this.parent = parent;
    }

    private int left(int i) {
        return width / 2 - 68 + i * 62;
    }

    private int top(int k) {
        return 24 + k * Math.min(48, (height - 56) / 4);
    }

    @Override
    protected void init() {
        for (int k = 0; k < Accessories.KINDS.length; k++) {
            for (int i = 0; i < 3; i++) {
                int kind = k, choice = i + 1;
                addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
                    Config.accessories[kind] = Config.accessories[kind] == choice ? 0 : choice;
                    Module.ACCESSORIES.enabled = true;
                    Config.save();
                }).dimensions(left(i), top(k), 58, 40).build());
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(width / 2 - 60, height - 26, 120, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xE0101018);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Accessories", width / 2, 8, Config.accent());
        for (int k = 0; k < Accessories.KINDS.length; k++) {
            ctx.drawTextWithShadow(textRenderer, Accessories.TITLES[k], width / 2 - 116, top(k) + 16, 0xFFFFFFFF);
            for (int i = 0; i < 3; i++) {
                Identifier image = Identifier.of("visualclient",
                        "textures/acc/" + Accessories.KINDS[k] + "_" + Accessories.IDS[k][i] + ".png");
                int x = left(i), y = top(k);
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, image, x + 13, y + 4, 0f, 0f, 32, 32, 32, 32);
                if (Config.accessories[k] == i + 1) ctx.fill(x + 4, y + 37, x + 54, y + 39, Config.accent());
            }
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
