package com.example.examplemod.item.weapons;

import com.example.examplemod.item.SkillTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 【星光之手】——樱花锭锻造的武器（注册名 flash_blade）。
 *
 * 数值（用户 2026-11-26 指定）：
 *   - 攻速和斧子一样：-3.0F 修正 → 4.0 - 3.0 = 1.0 次/秒（同钻石/下界合金斧）；
 *   - 面板总伤害 5 = 1(玩家基础) + (-1)(修正) + 5(樱花锭材料加成)；
 *   - 获取：锻造台（尖塔锻造模板 + 下界合金剑 + 樱花锭）。
 *
 * 特性：
 *   1. 手持时获得速度 II（FlashBladeEffects 里每 tick 挂药水）；
 *   2. 右键 = 创造模式飞行 5 秒，冷却 2 分钟（FlashBladeEffects 管计时到期收权）；
 *   3. 专属附魔「瞬光」1~5 级：攻速 +0.3/0.4/0.5/0.6/0.7（SwiftFlashEffect 实现）。
 */
public class FlashBladeItem extends SwordItem {

    public FlashBladeItem(Tier pTier, int pAttackDamageModifier, float pAttackSpeedModifier, Properties pProperties) {
        super(pTier, pAttackDamageModifier, pAttackSpeedModifier, pProperties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pHand) {
        ItemStack itemstack = pPlayer.getItemInHand(pHand);

        if (pLevel.isClientSide) {
            return InteractionResultHolder.success(itemstack);
        }

        // 给 5 秒创造飞行（到期由 FlashBladeEffects 的 tick 计时收回权限）
        FlashBladeEffects.grantFlight(pPlayer);

        // 冷却 2 分钟（1200 tick）。原版在 ItemStack.use 入口就会检查冷却，
        // 冷却中的右键根本到不了这里，所以不用自己 if 判断。
        pPlayer.getCooldowns().addCooldown(this, FlashBladeEffects.FLIGHT_COOLDOWN_TICKS);

        // 音效反馈
        pLevel.playSound(null, pPlayer.getX(), pPlayer.getY(), pPlayer.getZ(),
                SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);

        return InteractionResultHolder.success(itemstack);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开主动/被动技能说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.active("破空：获得短时间的创造式飞行"),
                SkillTooltip.passive("手持时获得速度效果")
        );
    }
}
