package com.example.examplemod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 【技能说明 tooltip 工具】（2026-11-26 用户指定）。
 *
 * 夜之章所有带特殊效果的武器/饰品，物品提示统一改成两段式：
 *   - 平时只显示一行暗灰色提示"按住 Alt 查看详细效果"；
 *   - 按住 Alt 时展开"主动 / 被动"详细说明。
 *
 * 用法：在各物品的 appendHoverText 里调用 appendSkillTooltip，
 * 把详细行传进来即可。行构造用 active()/passive() 保证配色统一。
 *
 * 【Screen 引用说明】Screen 是客户端类，但 appendSkillTooltip 只会在
 * 客户端渲染 tooltip 时被调用（服务端永远不会执行这个方法），安全。
 */
public class SkillTooltip {

    /** 悬浮提示里"按住 Alt"的默认提示行文案 */
    public static final String HINT = "按住 Alt 查看详细效果";

    /**
     * 往 tooltip 里追加技能说明。
     * @param tooltips    物品现有的 tooltip 行列表
     * @param detailLines 按住 Alt 时展开的详细行（用 active()/passive() 构造）
     */
    public static void appendSkillTooltip(List<Component> tooltips, Component... detailLines) {
        if (Screen.hasAltDown()) {
            tooltips.add(Component.literal("✦ 夜之章 · 技能说明 ✦").withStyle(ChatFormatting.DARK_PURPLE));
            for (Component line : detailLines) {
                tooltips.add(line);
            }
        } else {
            tooltips.add(Component.literal(HINT).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** 构造"主动"行：青色标签 + 灰色描述 */
    public static Component active(String text) {
        return Component.literal("主动 ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    /** 构造"被动"行：淡紫标签 + 灰色描述 */
    public static Component passive(String text) {
        return Component.literal("被动 ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }
}
