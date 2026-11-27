package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【侵蚀诅咒】的效果实现（通用诅咒）。
 *
 * 效果：只要带此诅咒的物品处于"穿戴"或"拿在主手/副手"的状态，
 *       每秒损失 5 点耐久。
 *
 * 实现思路：
 *   - 用 PlayerTickEvent，每 tick 都会触发，但我们只在"每 20 tick"（1 秒）那一帧做事；
 *   - 遍历玩家全部 6 个装备槽（主手、副手、头、胸、腿、脚）；
 *   - 哪个槽里的物品带侵蚀诅咒，就用 hurtAndBreak 扣 5 点耐久；
 *   - hurtAndBreak 是原版标准方法：扣够了会自动损坏（消失）并播放破裂效果，
 *     我们不用自己判断耐久归零。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class ErosionCurseEffect {

    // 每隔多少 tick 扣一次耐久：20 tick = 1 秒（原版 20 tick = 1 秒）
    private static final int INTERVAL_TICKS = 20;

    // 每秒扣的耐久点数（题目要求 5 点）
    private static final int DURABILITY_LOSS = 5;

    /**
     * 玩家每 tick 触发一次。
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在 END 阶段处理，避免和 START 阶段重复执行（一个 tick 会触发两次这个事件）
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Player player = event.player;
        // 只在服务端执行（耐久、物品变化都是服务端的事）
        if (player.level().isClientSide()) {
            return;
        }

        // 每 20 tick 才扣一次。用玩家的 tick 计数取模，天然错开不同玩家。
        if (player.tickCount % INTERVAL_TICKS != 0) {
            return;
        }

        // 遍历全部 6 个装备槽：主手、副手、头、胸、腿、脚
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);

            // 空物品、或者不带诅咒的物品，跳过
            if (stack.isEmpty()
                    || stack.getEnchantmentLevel(ModEnchantments.EROSION_CURSE.get()) <= 0) {
                continue;
            }

            // 扣 5 点耐久。hurtAndBreak 会在耐久耗尽时自动处理物品损坏。
            stack.hurtAndBreak(DURABILITY_LOSS, player,
                    (p) -> p.broadcastBreakEvent(slot));
        }
    }
}
