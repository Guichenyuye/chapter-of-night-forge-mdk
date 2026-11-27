package com.example.examplemod.item.weapons;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 【镜光长枪】的两个被动（手持时生效）：
 *
 *   1. 反伤：手持长枪受到伤害后，把最终伤害的 80% 反弹给攻击者。
 *      用 magic（魔法）伤害源结算——不经过护甲，且直接实体为空，
 *      所以"反伤打回来的伤害"不会再触发对方长枪的反伤/偷buff（防止无限反弹循环）。
 *
 *   2. 夺取增益：手持长枪攻击命中敌人后，偷走敌人身上的所有正面 buff
 *      （增益效果转移到自己身上，敌人身上的被移除）。
 *      只认"直接实体是玩家本人"的攻击（普通近战、冲锋攻击都算）；
 *      投掷出去的长枪命中（直接实体是长枪实体）不算。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class MirrorSpearEffects {

    /** 反伤比例：80%（用户 2026-11-25 指定） */
    private static final float REFLECT_RATE = 0.8F;

    /** 判断玩家主手是不是镜光长枪（两个被动共用的前提条件） */
    private static boolean holdingMirrorSpear(Player player) {
        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
        return main.getItem() instanceof MirrorSpearItem;
    }

    /**
     * 被动 1：反伤。
     * LivingDamageEvent 在护甲/药水等减伤结算完之后触发，
     * event.getAmount() 就是"玩家实际受到的最终伤害"，反 80% 给攻击者。
     */
    @SubscribeEvent
    public static void onReflectDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Player player)) {
            return;
        }
        if (!holdingMirrorSpear(player) || event.getAmount() <= 0) {
            return;
        }

        DamageSource source = event.getSource();
        // getDirectEntity() = 造成伤害的"直接来源"（近战就是攻击者本人）
        if (source.getDirectEntity() instanceof LivingEntity attacker && attacker != player) {
            // magic 伤害源：无视护甲；且没有"直接实体"，不会触发对方长枪的反伤（防死循环）
            attacker.hurt(attacker.damageSources().magic(), event.getAmount() * REFLECT_RATE);
        }
    }

    /**
     * 被动 2：攻击命中后偷走目标的所有正面 buff。
     */
    @SubscribeEvent
    public static void onStealBuffs(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0) {
            return;
        }
        // 只认"玩家本人直接打出来"的伤害（近战/冲锋攻击都满足）
        if (!(event.getSource().getDirectEntity() instanceof Player player)) {
            return;
        }
        if (player == target || !holdingMirrorSpear(player)) {
            return;
        }

        // 先拷贝再遍历，避免边遍历边 remove 修改集合报错
        List<MobEffectInstance> effects = List.copyOf(target.getActiveEffects());
        boolean stole = false;
        for (MobEffectInstance instance : effects) {
            // MobEffectCategory.BENEFICIAL = 正面增益（负面的 POISON/HARMFUL 不偷）
            if (instance.getEffect().getCategory() == MobEffectCategory.BENEFICIAL) {
                // MobEffectInstance 拷贝构造：保留效果种类/等级/剩余时长
                player.addEffect(new MobEffectInstance(instance));
                target.removeEffect(instance.getEffect());
                stole = true;
            }
        }
        if (stole) {
            // 打中一次偷全部正面 buff，扣 1 点耐久作为代价（和冲锋攻击同款消耗）
            player.getItemInHand(InteractionHand.MAIN_HAND)
                    .hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }
}
