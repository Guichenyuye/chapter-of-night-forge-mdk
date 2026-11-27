package com.example.examplemod.item.accessories;
import com.example.examplemod.ModItems;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【绿魔项链】饰品效果（用户 2026-11-25 指定，暂定版）。
 *
 * 生效位置规则："放在物品栏（不在背包里面，可以放在副手）"——
 *   - 物品栏 = 快捷栏（屏幕下方那 9 格，含当前手持格）✅ 生效；
 *   - 副手（左手槽）✅ 生效；
 *   - 主背包（背包界面上面那 3×9 = 27 格）❌ 不生效。
 *
 * 效果：速度 I（+15% 移速）+ 急迫 I（+20% 挖掘/攻击速度）。
 *
 * 实现方式：每 tick 扫一遍快捷栏 + 副手，找到项链就挂药水效果。
 * 药水用 40 tick（2 秒）时长 + 每 tick 续期 → 摘下项链 2 秒内效果自然消退，
 * 表现上等于"戴着就有效果"。ambient=true + visible=false：玩家身边没有
 * 药水粒子圈，但 HUD 右上角还显示图标（让玩家知道效果在生效）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class GreenDemonNecklaceEffect {

    /** 效果时长（tick）：比 1 tick 长一些，断续续期不会闪断 */
    private static final int EFFECT_DURATION_TICKS = 40;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在服务端执行（药水效果是服务端权威，会自动同步给客户端显示）
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;
        if (!hasNecklaceInValidSlot(player)) {
            return;
        }

        // 速度 I：amplifier 0 = 1 级（+15% 移速）
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,
                EFFECT_DURATION_TICKS, 0, true, false, true));
        // 急迫 I：amplifier 0 = 1 级（挖掘/攻击速度 +20%）
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED,
                EFFECT_DURATION_TICKS, 0, true, false, true));
    }

    /**
     * 检查项链是否放在"生效位置"：
     *   - 快捷栏 9 格（Inventory.items 下标 0~8）或副手槽；
     *   - Curios 项链栏佩戴（2026-11-26 接入 Curios 后新增）。
     * 主背包是 items 下标 9~35，直接不扫 → 放背包里没效果。
     */
    private static boolean hasNecklaceInValidSlot(Player player) {
        Inventory inv = player.getInventory();

        // 快捷栏：items 列表下标 0~8 就是屏幕下方那 9 格
        for (int i = 0; i < 9; i++) {
            if (isNecklace(inv.items.get(i))) {
                return true;
            }
        }

        // 副手槽（左手）
        for (ItemStack offhand : inv.offhand) {
            if (isNecklace(offhand)) {
                return true;
            }
        }

        // Curios 项链栏
        if (CuriosCompat.isWearing(player, ModItems.GREEN_DEMON_NECKLACE.get())) {
            return true;
        }

        return false;
    }

    private static boolean isNecklace(ItemStack stack) {
        return stack.is(ModItems.GREEN_DEMON_NECKLACE.get());
    }
}
