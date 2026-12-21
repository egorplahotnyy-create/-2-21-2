package dev.visualclient;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Статичный фон главного меню вместо вращающейся панорамы Minecraft. */
public final class MenuBackground {
    private static final Identifier TEXTURE = Identifier.of("visualclient", "textures/gui/menu_bg.png");
    private static final int TEX_W = 1672, TEX_H = 941;

    private MenuBackground() {}

    /** Рисует картинку на весь экран без искажений: масштаб «cover», лишнее обрезается по краям. */
    public static void draw(DrawContext ctx, int width, int height) {
        float scale = Math.max(width / (float) TEX_W, height / (float) TEX_H);
        int regionW = Math.min(TEX_W, Math.round(width / scale));
        int regionH = Math.min(TEX_H, Math.round(height / scale));
        float u = (TEX_W - regionW) / 2f;
        float v = (TEX_H - regionH) / 2f;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, u, v, width, height, regionW, regionH, TEX_W, TEX_H);
    }
}
