package com.example.examplemod.item.weapons;

import com.example.examplemod.ModTiers;
import com.example.examplemod.item.SkillTooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 【裂空刃】—— 幽影锭 + 血红锭锻造的太刀（注册名 shattered_blade）。
 *
 * 数值（用户 2026-11-26 指定）：
 *   面板攻击 9 = 基础 1 + 修正 3 + 血红材料加成 5（ModTiers.BLOOD）；
 *   攻速 2.2 = 比原版剑(1.6)快 0.6（modifier -1.8）。
 *
 * 主动技能【空间移动】（技能键触发，见 SkillKeyPacket 分发）：
 *   瞬移到准心所指的位置（射线最远 30 格），冷却 5 秒。
 *   附【空间切割】后技能变形：对准心第一个实体造成距离等值伤害，
 *   直接击杀则刷新技能——完整逻辑在 ShatteredBladeEffects。
 *
 * 【为什么技能不在本类】技能逻辑统一放在 ShatteredBladeEffects
 * （与 SwiftFlashEffect / DreamCapEffects 同一套惯例：物品类保持干净）。
 */
public class ShatteredBladeItem extends SwordItem {

    /** 空间移动最大距离（格） */
    public static final double SPATIAL_RANGE = 30.0D;
    /** 空间移动冷却：100 tick = 5 秒 */
    public static final int SPATIAL_COOLDOWN_TICKS = 100;

    public ShatteredBladeItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开主动技能说明（按规则文档：不写数值、不写按键、不写附魔联动）。
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips,
                                net.minecraft.world.item.TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.active("空间移动：将玩家瞬移到准心指向的位置")
        );
    }
}
