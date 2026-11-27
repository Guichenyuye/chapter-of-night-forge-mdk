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
 * 【子夜徽章】护符饰品（注册名 midnight_mirror，2026-11-26 新增）。
 *
 * 装备进 Curios 的 charm（护符）栏，物品入槽标签在
 * data/curios/tags/items/charm.json；能力注册在 CuriosCompat.register()。
 *
 * 效果（MidnightMirrorEffects 实现）：
 *   1. 攻击命中时复制目标身上的正面效果给自己（只持续 5 秒，
 *      持续攻击可以一直复制）；
 *   2. 攻击命中时按"护甲 + 武器上的负面附魔总数"追加伤害
 *      （总数 × 手持武器攻击伤害），内置 1 秒冷却；
 *      没有负面附魔则不触发。手持镜光长枪时追加伤害 ×1.5。
 */
public class MidnightMirrorItem extends Item {

    public MidnightMirrorItem(Properties properties) {
        super(properties);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开被动说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.passive("攻击命中时：复制目标身上的正面效果（持续 5 秒）"),
                SkillTooltip.passive("攻击命中时：按身上的负面附魔数量追加伤害（每秒一次）"),
                SkillTooltip.passive("手持镜光长枪时：追加伤害 ×1.5")
        );
    }
}
