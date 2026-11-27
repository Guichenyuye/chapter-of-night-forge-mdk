package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【精准】附魔的效果实现（弓专用）。
 *
 * 效果：带精准的弓射出的箭，有 40% 概率触发"额外伤害"，按等级固定：
 *       1 级 +2 点，2 级 +4 点，3 级 +6 点（加在箭原本造成的伤害上）。
 *
 * 【为什么用"加固定值"而不是"乘倍率"】
 * 之前是 1级×1.0 / 2级×1.5 / 3级×2.0 的倍率，但 1 级乘 1.0 等于没加成（白附魔）。
 * 改成固定额外伤害后，每一级都有正收益，且 3 级 +6 和旧的 ×2.0 效果相当，
 * 不破坏已有的数值平衡。
 *
 * 【实现的关键难点】
 * 箭射出去以后是一个独立实体，命中时触发的 LivingDamageEvent 里只拿得到"箭"，
 * 拿不到"当初射它的那把弓"，也就无法直接知道弓上有没有精准。
 * 解决办法分两步：
 *   1. 箭刚生成、加入世界的那一刻（EntityJoinLevelEvent），检查射手主手是不是
 *      带精准的弓，是的话把附魔等级写进这支箭自己的 NBT（相当于给箭盖个章）。
 *   2. 箭命中、造成伤害时（LivingDamageEvent），读出这个章，有就按概率和倍率结算。
 *
 * 这样做还有个附带好处：自动扳机附魔射出的箭也是走 addFreshEntity 加入世界的，
 * 同样会被盖章，所以"精准 + 自动扳机"可以同时生效（两者不互斥）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class PrecisionEffect {

    // 写在箭 NBT 里的键名，记录这支箭来自几级的精准附魔（0 或没写 = 没有精准）
    private static final String NBT_KEY = "chapter_of_night.precision_level";

    // 触发概率：40%
    private static final float TRIGGER_CHANCE = 0.4F;

    /**
     * 第一步：箭加入世界时盖章。
     * EntityJoinLevelEvent 在箭被 addFreshEntity 时触发，也在从存档读回时触发——
     * 后者要跳过（loadedFromDisk），否则读档时会拿玩家当前手里的弓误判。
     */
    @SubscribeEvent
    public static void onArrowSpawn(EntityJoinLevelEvent event) {
        // 只要服务端；且不是从磁盘读回的箭
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) {
            return;
        }

        Entity entity = event.getEntity();
        if (!(entity instanceof AbstractArrow arrow)) {
            return; // 只处理箭类
        }

        // 找射手：箭的 Owner 是射它的玩家
        Entity owner = arrow.getOwner();
        if (!(owner instanceof Player player)) {
            return;
        }

        // 射手主手拿的是不是带精准的弓
        ItemStack mainHand = player.getMainHandItem();
        int level = mainHand.getEnchantmentLevel(ModEnchantments.PRECISION.get());
        if (level <= 0) {
            return;
        }

        // 盖戳：把精准等级写进这支箭的 NBT，命中时读取
        arrow.getPersistentData().putInt(NBT_KEY, level);
    }

    /**
     * 第二步：箭命中生物、造成伤害时结算。
     * LivingDamageEvent 在任何生物受伤时触发，这里只关心"伤害来源是带戳的箭"。
     */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        // 伤害的直接来源必须是箭（箭本身），排除近战、爆炸等其他来源
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }

        // 读这支箭身上的精准戳；没有（等级 0）就不处理
        int level = arrow.getPersistentData().getInt(NBT_KEY);
        if (level <= 0) {
            return;
        }

        // 40% 概率触发
        if (arrow.level().getRandom().nextFloat() >= TRIGGER_CHANCE) {
            return;
        }

        // 额外伤害按附魔等级固定：1 级 +2，2 级 +4，3 级 +6。
        // 等级不会是 0（上面已过滤），也最多 3 级（附魔定义里 getMaxLevel=3）。
        int bonusDamage = switch (level) {
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 6;
            default -> 0; // 兜底，正常走不到
        };

        // 把最终伤害改成 原伤害 + 额外伤害（不再是乘倍率）
        event.setAmount(event.getAmount() + bonusDamage);
    }
}
