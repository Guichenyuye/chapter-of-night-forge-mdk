package com.example.examplemod.item.weapons;
import com.example.examplemod.ModItems;
import com.example.examplemod.ExampleMod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class ShadowScytheEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在服务端执行
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;

        // 1. 检查主手是不是拿着幽影之镰
        if (player.getMainHandItem().is(ModItems.SHADOW_SCYTHE.get())) {

            // 2. 获取当前环境的光照等级（方块光照）
            int lightLevel = player.level().getMaxLocalRawBrightness(player.blockPosition());

            // 3. 根据光照等级赋予对应的抗性提升
            if (lightLevel <= 5) {
                // 极暗环境（0~5）：抗性提升 II（减伤 40%）
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 1, false, false, false));
            } else if (lightLevel <= 10) {
                // 中等黑暗（6~10）：抗性提升 I（减伤 20%）
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 0, false, false, false));
            }

            // 4. 手持镰刀，免疫失明和黑暗效果
            if (player.hasEffect(MobEffects.BLINDNESS)) {
                player.removeEffect(MobEffects.BLINDNESS);
            }
            if (player.hasEffect(MobEffects.DARKNESS)) {
                player.removeEffect(MobEffects.DARKNESS);
            }

            // 5. 【新增】手持镰刀，同样免疫凋零效果（Wither）
            //    和失明/黑暗一个道理：每 tick 检测到就立刻移除，表现上等于免疫。
            //    MobEffects.WITHER 就是凋零对应的效果类。
            if (player.hasEffect(MobEffects.WITHER)) {
                player.removeEffect(MobEffects.WITHER);
            }
        }
    }

    // 🔥 5. 监听到玩家的 Tick 事件，顺便遍历周围箭，给剑气加拖尾
    // 【2026-11-25 重做】旧版每 tick 只在箭当前位置撒 1 个粒子——剑气速度 3~9 格/tick，
    // 拉出来是"虚线"，飞越快越看不清。新版：
    //   1) 沿"上一 tick 位置 → 当前位置"的路径插值撒粒子（轨迹连续不断线）；
    //   2) 粒子数 = 距离 × 2，速度越快粒子越多（深渊侵蚀提速后轨迹更亮）。
    @SubscribeEvent
    public static void onPlayerTickTail(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;

        // 遍历玩家周围 64 格的箭，寻找咱们的剑气（按实体类型识别，附魔改伤害也不影响）
        player.level().getEntitiesOfClass(Arrow.class, player.getBoundingBox().inflate(64.0D)).forEach(arrow -> {
            if (arrow instanceof com.example.examplemod.entity.SwordQiArrow && arrow.isAlive()) {
                if (arrow.level() instanceof ServerLevel serverLevel) {
                    Vec3 motion = arrow.getDeltaMovement();
                    double speed = motion.length();
                    if (speed < 0.01D) {
                        return; // 卡在墙上不动了，不用撒轨迹粒子
                    }

                    // 粒子密度：每飞 1 格撒 2 个（速度 3 → 6 个/tick，速度 9 → 18 个/tick）
                    int count = (int) Math.ceil(speed * 2.0D);
                    // 上一 tick 的位置 = 当前位置 - 本 tick 位移
                    Vec3 prev = arrow.position().subtract(motion);

                    for (int i = 0; i < count; i++) {
                        double t = (i + 0.5) / count;               // 0~1 插值点
                        double px = prev.x + motion.x * t;
                        double py = prev.y + motion.y * t;
                        double pz = prev.z + motion.z * t;
                        // 黑墨粒子（主轨迹）
                        sendForceParticle(serverLevel, ParticleTypes.SQUID_INK, px, py, pz,
                                0.05D, 0.01D);
                        // 暗红岩浆粒子（每 2 个点提一次亮红色）
                        if (i % 2 == 0) {
                            sendForceParticle(serverLevel, ParticleTypes.LAVA, px, py, pz,
                                    0.02D, 0.0D);
                        }
                    }
                }
            }
        });
    }

    /**
     * 强制显示粒子：绕过原版"32 格外不发粒子"的上限。
     *
     * 【为什么要这个】ServerLevel.sendParticles 的普通通道带 overrideLimiter=false，
     * 只发给 32 格内的玩家——剑气能飞 100~300 格，飞出 32 格轨迹就直接消失，
     * 看起来像"射程没变远"（用户 2026-11-25 实测反馈，查原版源码确认）。
     * 用 force=true 的重载（等价 /particle force 命令），512 格内全部照发。
     */
    private static void sendForceParticle(ServerLevel level, ParticleOptions type,
                                          double x, double y, double z, double spread, double speed) {
        for (ServerPlayer viewer : level.players()) {
            level.sendParticles(viewer, type, true,
                    x, y, z, 1, spread, spread, spread, speed);
        }
    }
}