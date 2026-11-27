package com.example.examplemod.item.weapons;

import com.example.examplemod.entity.ThrownMirrorSpear;
import com.example.examplemod.item.SkillTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 【镜光长枪】——碧光锭锻造的投掷武器（机制参照原版三叉戟 TridentItem）。
 *
 * 攻击方式：
 *   1. 左键：普通近战挥砍（面板 9 伤害 / 1.8 攻速，继承 SwordItem）。
 *   2. 长按右键后松手（>=10 tick）：【投掷】——把长枪扔出去（类似三叉戟），
 *      投掷伤害 ≈ 武器伤害 ×2，命中再附加 目标最大生命值 10% 的无视护甲伤害。
 *      长枪实体落地后可以走过去捡回来（附魔耐久都保留）。
 *      【巨大化】附魔：投掷出的长枪实体变大（1级1.1 / 2级1.3 / 3级1.5 倍），
 *      投掷伤害 +30% / +60% / +100%（等级越高枪越大越疼）。
 *
 * 长按右键只是"蓄力投掷"姿势（和原版三叉戟一样），松手 = 投出。
 */
public class MirrorSpearItem extends SwordItem {

    /** 面板总伤害：1(玩家基础) + 3(传给父类的加成) + 5(JADE 材料加成) = 9，投掷公式里用这个数 */
    public static final float ATTACK_DAMAGE = 9.0F;

    // ===== 投掷参数（可直接改这几个数字调手感）=====
    /** 投掷需要的最短蓄力：10 tick（和原版三叉戟一致） */
    private static final int MIN_THROW_TICKS = 10;
    /** 投掷出手弹速（原版三叉戟满蓄力就是 2.5） */
    private static final float THROW_SPEED = 2.5F;

    public MirrorSpearItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties props) {
        super(tier, attackDamageModifier, attackSpeedModifier, props);
    }

    // =====================================================================
    // 右键长按的框架：原版把"按住右键"叫 using（使用）。
    //   use()          = 按下右键那一刻（决定要不要进入 using 状态）
    //   getUseDuration = 最多能按多久（72000 = 基本无限）
    //   releaseUsing   = 松开右键那一刻（投掷在这里做）
    // =====================================================================

    /** 按住右键时播放的姿势：SPEAR = 原版三叉戟蓄力姿势（手往后抬） */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    /** 右键最长能按多少 tick（原版三叉戟就是 72000） */
    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    /** 按下右键那一刻：进入"蓄力"状态（不松手就一直算 using） */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /**
     * 松开右键：投掷长枪（长按 >= 10 tick 才有效，防误触）。
     * 完全参照原版三叉戟流程：
     *   扣耐久 → 生成长枪实体（带手上那把的完整副本）→ 播放投掷音效 →
     *   生存模式把物品从背包移除（扔出去的那把实体落地后可以捡回来）；
     *   创造模式不移除（实体回收时也不会返还）。
     */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player)) {
            return;
        }
        int heldTicks = getUseDuration(stack) - timeLeft;
        if (heldTicks < MIN_THROW_TICKS) {
            return; // 按得太短，不算投掷
        }

        if (!level.isClientSide) {
            // 先扣耐久（实体拿走的是扣完后的副本）
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));

            ThrownMirrorSpear spear = new ThrownMirrorSpear(level, player, stack);
            // 按玩家视线方向出手：xRot/yRot 是俯仰/偏航，2.5 是出手速度，1.0 是散布
            spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, THROW_SPEED, 1.0F);
            level.addFreshEntity(spear);
            level.playSound(null, spear, SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 1.0F);

            if (!player.getAbilities().instabuild) {
                player.getInventory().removeItem(stack); // 长枪离手，捡回来再返还
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开主动/被动技能说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.active("长按右键蓄力后松开：投掷长枪，命中附带无视护甲的额外伤害，落地后可捡回"),
                SkillTooltip.passive("戴空梦帽时手持本武器获得力量效果")
        );
    }
}
