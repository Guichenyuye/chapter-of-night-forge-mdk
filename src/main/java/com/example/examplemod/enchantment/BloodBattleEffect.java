package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【血战】附魔的效果实现。
 *
 * 用 LivingDamageEvent（生物受到伤害时触发）来做两件事：
 *   1. 按附魔等级放大这次攻击造成的伤害（20% / 50% / 100%）
 *   2. 让攻击的玩家自己扣血（1 / 2 / 3 滴，1 滴 = 0.5 颗心 = 1 点血量）
 *
 * 为什么用这个事件：它在"伤害数值已经算完、还没扣到目标身上"的那一刻触发，
 * 既能改伤害（setAmount），又能拿到攻击来源（getSource），正合适。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class BloodBattleEffect {

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        // 只在服务端处理（扣血、改伤害都是服务端的事，客户端不做）
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        // 拿到造成伤害的"直接实体"。近战攻击时它就是玩家本人；
        // 如果是箭、剑气这类投射物，则是箭本身 —— 那就跳过（血战只管近战挥剑）。
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        if (!(direct instanceof Player player)) {
            return;
        }

        // 拿玩家主手武器，读取上面的"血战"等级
        ItemStack weapon = player.getMainHandItem();
        int level = weapon.getEnchantmentLevel(ModEnchantments.BLOOD_BATTLE.get());
        if (level <= 0) {
            return; // 武器上没有血战，不管
        }

        // === 1. 按等级放大伤害 ===
        // 1级 ×1.2（多20%）、2级 ×1.5（多50%）、3级 ×2.0（多100%）
        float damageMultiplier = switch (level) {
            case 1 -> 1.2F;
            case 2 -> 1.5F;
            case 3 -> 2.0F;
            default -> 1.0F;
        };
        event.setAmount(event.getAmount() * damageMultiplier);

        // === 2. 攻击者自己扣血 ===
        // 1级扣1点、2级扣2点、3级扣3点（1点 = 半颗心）
        float selfDamage = switch (level) {
            case 1 -> 1.0F;
            case 2 -> 2.0F;
            case 3 -> 3.0F;
            default -> 0.0F;
        };
        if (selfDamage > 0) {
            // 用 magic 类型的伤害源扣自己：它无视护甲，保证每次都扣满固定值。
            // 注意：hurt() 会触发一次新的 LivingDamageEvent，但那时 direct 不是玩家
            // （magic 来源没有攻击实体），会在上面的 instanceof 判断处被挡掉，
            // 所以不会造成自己扣血又触发血战的死循环。
            player.hurt(player.damageSources().magic(), selfDamage);
        }
    }
}
