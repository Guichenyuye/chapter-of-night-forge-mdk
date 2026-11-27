package com.example.examplemod.item.accessories;

import com.example.examplemod.item.SkillTooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.Nullable;

/**
 * 【绿魔项链】饰品（注册名 green_demon_necklace）。
 *
 * 效果（GreenDemonNecklaceEffect 实现）：放在快捷栏（物品栏 9 格）、
 * 副手，或佩戴在 Curios 项链栏时生效——速度 I + 急迫 I；放主背包 27 格里没效果。
 *
 * 2026-11-26 从原版 Item 换成专属类，为的是挂"Alt 查看详细"tooltip；
 * 同日接入 Curios API（项链栏），能力注册在 CuriosCompat.register()。
 */
public class GreenDemonNecklaceItem extends Item {

    public GreenDemonNecklaceItem(Properties properties) {
        super(properties);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开被动说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.passive("放在快捷栏、副手或项链栏时：获得速度与急迫效果"),
                SkillTooltip.passive("放在主背包里没有效果")
        );
    }
}
