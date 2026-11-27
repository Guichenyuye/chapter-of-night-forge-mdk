package com.example.examplemod.item.accessories;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModItems;
import com.example.examplemod.entity.ThrownMirrorSpear;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【空梦帽】的效果（2026-11-26 用户指定）：
 *
 *   1. 佩戴（Curios 头饰栏）→ 永久夜视；
 *      （原"戴帽+持镜光长枪→力量 II"连携已移除，攻击力加成改由
 *       CuriosCompat 的属性实现：佩戴攻击力 +20%）
 *   2. 【主动技能】主手为空时，瞬移到 10 格内最近"落在地上"的镜光长枪。
 *
 * 实现方式：每 tick 续 220 tick（11 秒）的药水，
 * 夜视药水在剩余时间 <10 秒时画面会闪烁，所以续期时长用 11 秒避免闪烁；
 * 摘下帽子 11 秒内效果自然消退。
 *
 * 瞬移技能走网络包（客户端检测 → SkillKeyPacket → 服务端调
 * tryTeleportToLandedSpear），所有条件在服务端二次验证。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class DreamCapEffects {

    /** 夜视续期时长：220 tick = 11 秒（>10 秒防画面闪烁） */
    private static final int NIGHT_VISION_TICKS = 220;
    /** 瞬移技能的搜索半径（格）：用户 2026-11-26 指定 10 格 */
    private static final double TELEPORT_RANGE = 10.0D;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在服务端执行
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;

        // Curios 头饰栏里是不是空梦帽（2026-11-26 从盔甲槽改为 Curios head 槽）
        boolean wearingCap = CuriosCompat.isWearing(player, ModItems.DREAM_CAP.get());
        if (!wearingCap) {
            return;
        }

        // 夜视（amplifier 0 = 一级，防 100% 黑暗）
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,
                NIGHT_VISION_TICKS, 0, true, false, true));
    }

    /**
     * 【空梦帽主动技能】瞬移到最近的落地长枪（服务端入口，F 键触发）。
     *
     * 条件验证（全部服务端二次确认，防恶意发包）：
     *   - 头盔槽必须戴着空梦帽；
     *   - 主手必须没有任何东西；
     *   - 10 格内必须有"已经插在方块上"的镜光长枪实体。
     *
     * 找到后直接把玩家传送到长枪位置（保留原朝向），两端播末影人瞬移音效。
     */
    public static void tryTeleportToLandedSpear(ServerPlayer player) {
        // 条件 1：头饰栏（Curios）里必须戴着空梦帽
        if (!CuriosCompat.isWearing(player, ModItems.DREAM_CAP.get())) {
            return;
        }
        // 条件 2：主手必须为空
        if (!player.getMainHandItem().isEmpty()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // 条件 3：10 格内找最近"落在地上"的长枪实体
        ThrownMirrorSpear nearest = null;
        double bestDistSqr = TELEPORT_RANGE * TELEPORT_RANGE;
        for (ThrownMirrorSpear spear : serverLevel.getEntitiesOfClass(
                ThrownMirrorSpear.class, player.getBoundingBox().inflate(TELEPORT_RANGE))) {
            // 只认"已经插在方块上"的（飞行中的不算，isLanded 由长枪实体提供）
            if (!spear.isLanded()) {
                continue;
            }
            double distSqr = player.distanceToSqr(spear);
            if (distSqr < bestDistSqr) {
                bestDistSqr = distSqr;
                nearest = spear;
            }
        }

        // 没找到：动作栏提示玩家（不弹聊天栏）
        if (nearest == null) {
            player.displayClientMessage(
                    Component.literal("§7附近 10 格内没有落地的镜光长枪"), true);
            return;
        }

        // 播瞬移音效：出发点
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);

        // 瞬移到长枪位置（长枪插在地上，玩家站在同位置不会被方块卡住）
        player.teleportTo(serverLevel, nearest.getX(), nearest.getY(), nearest.getZ(),
                player.getYRot(), player.getXRot());

        // 播瞬移音效：落点 + 动作栏提示
        serverLevel.playSound(null, nearest.getX(), nearest.getY(), nearest.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(
                Component.literal("§5镜中影 §7→ 镜光长枪"), true);
    }
}
