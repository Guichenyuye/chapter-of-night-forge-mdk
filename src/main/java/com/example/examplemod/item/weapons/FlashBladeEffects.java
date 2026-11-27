package com.example.examplemod.item.weapons;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModItems;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 【星光之手】的两个附加机制（用户 2026-11-26 指定）：
 *
 *   1. 手持武器 → 速度 II：每 tick 检查主手，是星光之手就续 40 tick（2 秒）的
 *      速度 II 药水（amplifier 1 = 二级，+30% 移速）。松手 2 秒内自然消退。
 *
 *   2. 右键飞行 5 秒 / 冷却 2 分钟：
 *      - grantFlight() 在右键瞬间被 FlashBladeItem.use 调用：
 *        打开玩家的 mayfly（允许飞行）能力并同步给客户端；
 *      - FLIGHT 记录每个玩家剩余的飞行 tick 数，PlayerTick 里每 tick 减 1；
 *      - 倒计时归零时：如果玩家不是创造/旁观模式，关掉 mayfly 并把 flying
 *        也关掉（人从空中掉下来，和原版创造飞行被切的体感一致）。
 *      - 冷却本身交给原版物品冷却系统（ItemCooldowns），HUD 上有转圈动画。
 *
 *   退出游戏时清掉计时（否则重进后残留一条无效倒计时）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class FlashBladeEffects {

    /** 飞行时长：100 tick = 5 秒 */
    public static final int FLIGHT_DURATION_TICKS = 100;
    /** 技能冷却：1200 tick = 60 秒 × 2 = 2 分钟 */
    public static final int FLIGHT_COOLDOWN_TICKS = 1200;

    /** 玩家 UUID → 剩余飞行 tick 数 */
    private static final Map<UUID, Integer> FLIGHT = new HashMap<>();

    /** FlashBladeItem.use() 调用：开启创造式飞行 */
    public static void grantFlight(Player player) {
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
        FLIGHT.put(player.getUUID(), FLIGHT_DURATION_TICKS);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在服务端执行（能力/药水都是服务端权威）
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;

        // ===== 1. 手持星光之手 → 速度 II =====
        if (player.getMainHandItem().is(ModItems.FLASH_BLADE.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                    40, 1, true, false, true));
        }

        // ===== 2. 飞行倒计时 =====
        UUID id = player.getUUID();
        Integer ticks = FLIGHT.get(id);
        if (ticks == null) {
            return;
        }
        if (--ticks <= 0) {
            FLIGHT.remove(id);
            // 创造/旁观模式本来就允许飞行，不能替他们关掉
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        } else {
            FLIGHT.put(id, ticks);
        }
    }

    /** 下线清理：防止残留一条对不上的倒计时 */
    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        FLIGHT.remove(event.getEntity().getUUID());
    }
}
