package com.example.examplemod.item.accessories;

import com.example.examplemod.item.SkillTooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.Nullable;

/**
 * 【与夜徽章】护符饰品（注册名 with_night_badge，2026-11-26 新增）。
 *
 * 装备进 Curios 的 charm（护符）栏（与子夜徽章同栏，可二选一佩戴）；
 * 物品入槽标签在 data/curios/tags/items/charm.json；
 * 能力注册在 CuriosCompat.register()。
 *
 * 效果（WithNightBadgeEffects 实现）：
 *   1. 弹射物伤害 +50%（任意弹射物：弓箭/弩箭/镜光长枪投掷等都算）；
 *   2. 射出的箭矢按造成的伤害恢复自己 20% 血量，内置 3 秒冷却。
 *
 * 合成配方：瞬间伤害箭/血红锭/瞬间伤害箭 + 血红锭/瞬间治疗2药水/血红锭
 * + 血红锭/瞬间治疗箭/血红锭。
 */
public class WithNightBadgeItem extends Item {

    public WithNightBadgeItem(Properties properties) {
        super(properties);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开被动说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.passive("弹射物伤害 +50%"),
                SkillTooltip.passive("箭矢命中时：恢复伤害量 20% 的血量（每 3 秒一次）")
        );
    }
}
