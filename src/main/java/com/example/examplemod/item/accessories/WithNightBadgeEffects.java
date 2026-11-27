package com.example.examplemod.item.accessories;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 【与夜徽章】的效果（2026-11-26 用户指定）：
 *
 *   1. 弹射物伤害 +50%：佩戴者打出去的任何弹射物（Projectiles——
 *      箭、弩箭、三叉戟、镜光长枪投掷等）造成的伤害 ×1.5。
 *      监听 LivingHurtEvent 乘算——这一步之后还会正常吃护甲减免，
 *      和属性加成的结算位置一致。
 *
 *   2. 箭矢吸血：射出的箭（AbstractArrow，含镜光长枪）对目标造成伤害后，
 *      按最终伤害量的 20% 恢复佩戴者血量；内置 3 秒（60 tick）冷却。
 *      监听 LivingDamageEvent——拿的是护甲减免后的最终伤害。
 *
 * 佩戴检测统一走 CuriosCompat.isWearing（护符栏）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class WithNightBadgeEffects {

    /** 弹射物伤害倍率：+50% = ×1.5 */
    private static final double PROJECTILE_MULTIPLIER = 1.5D;

    /** 箭矢吸血比例：最终伤害的 20% */
    private static final double LIFESTEAL_RATIO = 0.2D;

    /** 吸血内置冷却：60 tick = 3 秒 */
    private static final int LIFESTEAL_COOLDOWN_TICKS = 60;

    /** 每个玩家的吸血冷却到点时间（游戏刻），按玩家 UUID 记 */
    private static final Map<UUID, Long> LIFESTEAL_READY_AT = new HashMap<>();

    /**
     * 效果 1：弹射物伤害 ×1.5（LivingHurtEvent，乘算后仍走护甲减免）。
     */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!CuriosCompat.isWearing(player, ModItems.WITH_NIGHT_BADGE.get())) {
            return;
        }

        // 伤害来源的直接实体是弹射物才算（箭/三叉戟/雪球/鸡蛋/镜光长枪……）
        if (event.getSource().getDirectEntity() instanceof Projectile) {
            event.setAmount((float) (event.getAmount() * PROJECTILE_MULTIPLIER));
        }
    }

    /**
     * 效果 2：箭矢吸血（LivingDamageEvent，拿最终结算伤害的 20%）。
     * 只认 AbstractArrow（弓/弩射出的箭、镜光长枪投掷），
     * 三叉戟是 Trident 不是 AbstractArrow 子类，不吸血。
     */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!CuriosCompat.isWearing(player, ModItems.WITH_NIGHT_BADGE.get())) {
            return;
        }
        // 必须是"箭"造成的伤害（弹射物加成那条不吸血）
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow)) {
            return;
        }

        // 3 秒内置冷却
        long now = player.level().getGameTime();
        long readyAt = LIFESTEAL_READY_AT.getOrDefault(player.getUUID(), 0L);
        if (now < readyAt) {
            return;
        }
        LIFESTEAL_READY_AT.put(player.getUUID(), now + LIFESTEAL_COOLDOWN_TICKS);

        // 按（护甲减免后的）最终伤害恢复 20%，上限不超最大血量
        float heal = (float) (event.getAmount() * LIFESTEAL_RATIO);
        player.heal(heal);
    }
}
