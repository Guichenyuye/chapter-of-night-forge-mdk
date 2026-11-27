package com.example.examplemod.item.weapons;
import com.example.examplemod.ModItems;
import com.example.examplemod.enchantment.ModEnchantments;

import com.example.examplemod.item.SkillTooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import com.example.examplemod.entity.SwordQiArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 【幽影之镰】——黑锭锻造的大剑（注册名 shadow_scythe）。
 *
 * 主动技能【剑气】（2026-11-26 从右键改到 F 键，与"护甲通用技能 F 键"统一）：
 *   按 F 发射隐形剑气（沿视线直线飞、2 秒冷却）。
 *   伤害 = 武器面板攻击伤害 ÷ 2（含锋利加成），
 *   【深渊侵蚀】附魔在这个基础上再算额外加成 + 提升飞行速度。
 *
 * 被动技能（ShadowScytheEffects）：手持时处于黑暗环境获得抗性提升，
 *   免疫失明/黑暗效果；剑气粒子拖尾见 ShadowScytheEvents。
 *
 * 【为什么是 static fireSwordQi】F 键按下是客户端检测的，实际效果必须
 * 在服务端执行：客户端发 SkillKeyPacket → 服务端调用本方法。
 * 方法内部自带条件验证（主手必须是镰刀 + 不在冷却），恶意发包也无效。
 */
public class ShadowScytheItem extends SwordItem {

    // ===== 剑气基础参数（无附魔时的值）=====
    /** 剑气基础出手速度（2026-11-25 从 2.0 提到 3.0 = 原 2.0 的 1.5 倍） */
    public static final float SWORD_QI_SPEED = 3.0F;
    /** 剑气冷却：40 tick = 2 秒（2026-11-25 用户指定，原 1 秒） */
    public static final int SWORD_QI_COOLDOWN_TICKS = 40;
    /** 剑气伤害 = 武器面板攻击伤害 ÷ 2（2026-11-26 用户指定，含锋利等附魔加成） */
    public static final float SWORD_QI_DAMAGE_RATIO = 0.5F;
    /** 【深渊侵蚀】伤害倍率表，下标=附魔等级：1级+20% / 2级+50% / 3级+90% */
    public static final float[] ABYSSAL_DAMAGE_MULTIPLIER = {1.0F, 1.2F, 1.5F, 1.9F};
    /** 【深渊侵蚀】速度倍率表，下标=附魔等级：1级×1.5 / 2级×2.2 / 3级×3.0 */
    public static final float[] ABYSSAL_SPEED_MULTIPLIER = {1.0F, 1.5F, 2.2F, 3.0F};

    public ShadowScytheItem(Tier pTier, int pAttackDamageModifier, float pAttackSpeedModifier, Properties pProperties) {
        super(pTier, pAttackDamageModifier, pAttackSpeedModifier, pProperties);
    }

    /**
     * 【剑气】服务端入口（F 键触发）。
     *
     * 条件验证：主手必须是幽影之镰，且不在冷却中。
     * 流程：扣耐久 → 生成隐形剑气实体 → 粒子 + 音效 → 上冷却。
     */
    public static void fireSwordQi(Player player) {
        ItemStack stack = player.getMainHandItem();

        // 服务端条件验证：主手必须是幽影之镰
        if (!(stack.getItem() instanceof ShadowScytheItem)) {
            return;
        }
        // 冷却检查（右键时代由原版 use() 入口隐式检查，F 键要自己查）
        if (player.getCooldowns().isOnCooldown(ModItems.SHADOW_SCYTHE.get())) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return; // 只在服务端跑
        }

        // 【深渊侵蚀】附魔等级（0 = 没附）：决定这发剑气的额外加成和速度
        int abyssLevel = stack.getEnchantmentLevel(ModEnchantments.ABYSSAL_EROSION.get());

        // 剑气伤害 = 武器"显示出来的"攻击伤害 ÷ 2（2026-11-26 用户指定）：
        //   - 面板攻击属性（基础 1 + 武器加成 + 力量药水等）；
        //   - 再加上锋利这类伤害附魔的通用加成（用 MobType.UNDEFINED 取非亡灵基准，
        //     出手时没有目标，亡灵的额外加成留到命中环节由原版结算）；
        //   - 深渊侵蚀是在"含锋利"的基础上再计算的额外加成。
        float displayedDamage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                + net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(stack, net.minecraft.world.entity.MobType.UNDEFINED);
        float damage = displayedDamage * SWORD_QI_DAMAGE_RATIO * ABYSSAL_DAMAGE_MULTIPLIER[abyssLevel];
        float speed = SWORD_QI_SPEED * ABYSSAL_SPEED_MULTIPLIER[abyssLevel];

        Vec3 look = player.getLookAngle();

        // 剑气专属实体：无重力直线飞 + 3 秒后自动消失（见 SwordQiArrow 注释）
        SwordQiArrow swordSlash = new SwordQiArrow(player.level(), player);

        // 核心：让实体隐形！
        swordSlash.setInvisible(true);
        // 去掉重力：箭不再下坠，沿视线直线飞出
        swordSlash.setNoGravity(true);

        // 设置生成位置
        swordSlash.setPos(player.getX() + look.x, player.getEyeY() + look.y - 0.2, player.getZ() + look.z);

        // 设置飞行速度：基础 3.0 × 深渊侵蚀倍率
        swordSlash.shoot(look.x, look.y, look.z, speed, 0.0F);

        // 设置伤害：原版箭矢命中公式 = ceil(弹速 × baseDamage)，
        // 所以 baseDamage 必须设成"期望伤害 ÷ 弹速"，乘回去才等于期望值。
        // （之前直接塞期望伤害，导致实际打出的 = 速度×伤害：无附魔 3×4=12、3级 9×7.6≈68）
        swordSlash.setBaseDamage(damage / speed);

        // 设置为不可拾取
        swordSlash.pickup = AbstractArrow.Pickup.DISALLOWED;

        serverLevel.addFreshEntity(swordSlash);

        // 粒子效果：红黑色的侵蚀粒子——
        // 1) 起手爆发：沿飞行方向铺一条短轨迹（速度越快铺得越长、粒子越多），
        //    让玩家看清"剑气从这里射出去"；
        // 2) 飞行拖尾在 ShadowScytheEvents.onPlayerTickTail 里按速度加密。
        int burstCount = 30 + (int) (speed * 6);      // 基础30：速度3→48发，速度9→84发
        double trailLength = 2.0D + speed;            // 铺开的长度：速度3→5格，速度9→11格
        double sx = swordSlash.getX();
        double sy = swordSlash.getY();
        double sz = swordSlash.getZ();
        for (int i = 0; i < burstCount; i++) {
            double t = (double) i / burstCount;       // 0~1：从出手点沿视线方向铺
            double px = sx + look.x * trailLength * t;
            double py = sy + look.y * trailLength * t;
            double pz = sz + look.z * trailLength * t;
            // 黑墨粒子（主轨迹）
            serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                    px, py, pz, 1, 0.08D, 0.08D, 0.08D, 0.02D);
            // 暗红岩浆粒子（每 3 发点缀一次，亮红色提存在感）
            if (i % 3 == 0) {
                serverLevel.sendParticles(ParticleTypes.LAVA,
                        px, py, pz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }

        // 播放音效
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);

        // 扣除耐久（剑气永远从主手触发，手型固定写 MAIN_HAND，
        // 避免玩家没在"使用物品"状态时 getUsedItemHand() 返回 null 的隐患）
        stack.hurtAndBreak(1, player, (p) -> {
            p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND);
        });

        // 冷却：2 秒（40 tick，2026-11-25 用户指定）
        player.getCooldowns().addCooldown(ModItems.SHADOW_SCYTHE.get(), SWORD_QI_COOLDOWN_TICKS);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开主动/被动技能说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips, net.minecraft.world.item.TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.active("挥出剑气：沿视线飞出斩击敌人，伤害随武器攻击力与附魔提升"),
                SkillTooltip.passive("手持时处于黑暗环境获得抗性提升，免疫失明与黑暗")
        );
    }
}
