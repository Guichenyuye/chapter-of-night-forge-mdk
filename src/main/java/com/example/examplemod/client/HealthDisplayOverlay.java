package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【生物血量显示】测试辅助 HUD（纯客户端渲染，不影响游戏逻辑）。
 *
 * 效果：准心指到哪个生物，游戏窗口【顶部居中】就显示它的
 *   名字 + 当前血量/最大血量 + 一条按血量变色的血条
 *   （血量充足=绿，过半=橙，残血=红）——不挡准星附近视野。
 *
 * 实现原理：
 *   - Minecraft.crosshairPickEntity 是原版自带的"准心拾取实体"——游戏每帧
 *     已经算好了"准心指着谁"，我们直接读这个字段，不用自己做射线检测；
 *   - 监听 RenderGuiOverlayEvent.Post，挂 VanillaGuiOverlay.CROSSHAIR 层之后画，
 *     即"准心画完后补画我们的内容"；
 *   - 只认 LivingEntity（生物）：箭/剑气等非生物实体不显示；自己也不显示。
 */
@Mod.EventBusSubscriber(modid = com.example.examplemod.ExampleMod.MODID, value = Dist.CLIENT)
public class HealthDisplayOverlay {

    /** 血条像素宽度 */
    private static final int BAR_WIDTH = 80;
    /** 血条像素高度 */
    private static final int BAR_HEIGHT = 4;

    @SubscribeEvent
    public static void onPostOverlay(RenderGuiOverlayEvent.Post event) {
        // 只在"准心"这一层画完后画，避免重复绘制
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return; // 没进世界（比如主菜单）
        }
        if (!(mc.crosshairPickEntity instanceof LivingEntity target)) {
            return; // 准心没指着生物
        }
        if (!target.isAlive() || target == mc.player) {
            return; // 死了的/自己不显示
        }

        float hp = Math.max(0.0F, target.getHealth());
        float max = Math.max(1.0F, target.getMaxHealth());
        // 血量可能超过最大值（比如史莱姆被加 buff），比例封顶到 100%，防止血条画出屏幕
        float ratio = Math.min(1.0F, hp / max);

        Font font = mc.font;
        GuiGraphics gui = event.getGuiGraphics();
        // 顶部居中：距窗口顶 8px，水平居中（不挡准心和准星附近的视野）
        int centerX = gui.guiWidth() / 2;
        int y = 8;

        // ===== 第一行：名字 + 血量数字（半透明黑底防止看不清）=====
        String text = String.format("%s  %.1f / %.1f", target.getName().getString(), hp, max);
        int textW = font.width(text);
        gui.fill(centerX - textW / 2 - 3, y - 3, centerX + textW / 2 + 3, y + 9, 0x80000000);
        gui.drawString(font, text, centerX - textW / 2, y, 0xFFFFFF);

        // ===== 第二行：血条 =====
        int bx = centerX - BAR_WIDTH / 2;
        int by = y + 14;
        // 背景槽（深灰）
        gui.fill(bx - 1, by - 1, bx + BAR_WIDTH + 1, by + BAR_HEIGHT + 1, 0xFF202020);
        // 填充部分：按血量比例（已封顶），绿 >50%、橙 >25%、红 ≤25%
        int filled = (int) (BAR_WIDTH * ratio);
        int color;
        if (ratio > 0.5F) {
            color = 0xFF55FF55; // 绿
        } else if (ratio > 0.25F) {
            color = 0xFFFFAA00; // 橙
        } else {
            color = 0xFFFF5555; // 红
        }
        gui.fill(bx, by, bx + filled, by + BAR_HEIGHT, color);
    }
}
