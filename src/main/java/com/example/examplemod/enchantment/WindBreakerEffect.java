package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【破风】附魔的效果实现（弓专用，1 级）。
 *
 * 效果：带破风的弓射出的箭——
 *   1. 不受重力影响（箭沿直线飞，不再下坠，可以精准打远处的目标）；
 *   2. 伤害只有原本的 80%（强收益的代价）。
 *
 * 【为什么在 EntityJoinLevelEvent 里直接改，而不是像精准那样先盖章再结算】
 * 精准要"命中那一刻"才知道加多少伤害，所以必须把等级存进箭的 NBT 带过去；
 * 而破风的两个效果都是在"箭刚生成"时一次性生效的：
 *   - setNoGravity(true)：无重力是箭实体自身的标志位，设一次就跟着箭走；
 *   - 伤害 ×0.8：直接改箭的 baseDamage，之后命中就按这个值结算。
 * 所以在箭加入世界的那一刻改完就完事了，不需要携带任何数据。
 *
 * 附带好处：自动扳机射出的箭也走 addFreshEntity 加入世界，
 * 同样会触发本事件——所以"破风 + 自动扳机"一起附时，连射的箭也全是直线弹道。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class WindBreakerEffect {

    // 伤害保留比例：破风箭只造成原本 80% 的伤害
    private static final double DAMAGE_FACTOR = 0.8D;

    /**
     * 箭加入世界时施加效果。
     * 注意 loadedFromDisk 判断：从存档读回的箭也会触发本事件，
     * 但那支箭的效果在它当初射出去时已经生效过了，再改一次会把伤害重复打 8 折。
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

        // 射手主手拿的是不是带破风的弓；不是就直接放过这支箭
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getEnchantmentLevel(ModEnchantments.WIND_BREAKER.get()) <= 0) {
            return;
        }

        // 效果 1：取消重力 —— 箭沿直线飞，不再下坠
        arrow.setNoGravity(true);

        // 效果 2：伤害打 8 折（在箭的基准伤害上乘 0.8，
        // 此时力量附魔的加成已经算进 baseDamage 里了，所以是"最终伤害的 80%"）
        arrow.setBaseDamage(arrow.getBaseDamage() * DAMAGE_FACTOR);
    }
}
