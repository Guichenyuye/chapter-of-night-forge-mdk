package com.example.examplemod.item.accessories;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModItems;
import com.example.examplemod.enchantment.ModEnchantments;
import com.example.examplemod.item.weapons.MirrorSpearItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 【子夜徽章】的效果（2026-11-26 用户指定）：
 *
 *   1. 攻击命中时：复制目标身上的正面效果给自己，
 *      每个效果只持续 5 秒（100 tick）；没有内置冷却，
 *      持续攻击可以一直刷新复制。
 *
 *   2. 攻击命中时：统计"身上护甲（4 件）+ 主手武器"上的
 *      负面附魔总数 N，追加 N × 手持武器攻击伤害 的额外伤害；
 *      N = 0 不触发；内置 1 秒（20 tick）冷却；
 *      主手是镜光长枪时追加伤害 ×1.5。
 *
 * 负面附魔判定：原版诅咒（isCurse()，如绑定诅咒/消失诅咒）
 * + 本模组的侵蚀诅咒（EROSION_CURSE，自定义附魔不会自动算 curse）。
 *
 * 实现方式：监听 LivingHurtEvent（造成实际伤害时触发，Forge 总线），
 * 直接把追加伤害加进 event.setAmount，随本次攻击一起结算。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class MidnightMirrorEffects {

    /** 复制来的正面效果持续时间：100 tick = 5 秒 */
    private static final int COPIED_EFFECT_TICKS = 100;

    /** 追加伤害冷却：20 tick = 1 秒 */
    private static final int CURSE_DAMAGE_COOLDOWN_TICKS = 20;

    /** 镜光长枪的追加伤害倍率 */
    private static final double SPEAR_BONUS_MULTIPLIER = 1.5D;

    /** 每个玩家的追加伤害冷却到点时间（游戏刻），按玩家 UUID 记 */
    private static final Map<UUID, Long> CURSE_DAMAGE_READY_AT = new HashMap<>();

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        // 只在服务端处理
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        // 攻击者必须是玩家（且是真的打中人的那次伤害结算）
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity target = event.getEntity();

        // 没戴子夜徽章（护符栏）直接不管
        if (!CuriosCompat.isWearing(player, ModItems.MIDNIGHT_MIRROR.get())) {
            return;
        }

        // 效果 1：复制目标身上的正面效果（持续 5 秒，无内置冷却）
        copyBeneficialEffects(player, target);

        // 效果 2：负面附魔追加伤害（1 秒冷却，没有负面附魔不触发）
        applyCurseBonusDamage(player, event);
    }

    /**
     * 复制目标身上的正面效果：效果种类、等级照抄，时长一律压成 5 秒。
     * isBeneficial() 是原版判定（负面/正面由效果定义决定）。
     */
    private static void copyBeneficialEffects(ServerPlayer player, LivingEntity target) {
        for (MobEffectInstance instance : target.getActiveEffects()) {
            if (!instance.getEffect().isBeneficial()) {
                continue;
            }
            // 新实例：同等级、时长固定 5 秒，可见性沿用原效果
            player.addEffect(new MobEffectInstance(instance.getEffect(),
                    COPIED_EFFECT_TICKS, instance.getAmplifier(),
                    instance.isAmbient(), instance.isVisible(), instance.showIcon()));
        }
    }

    /**
     * 负面附魔追加伤害：
     *   N = 护甲 4 件 + 主手武器上的负面附魔总数；
     *   N = 0 直接返回（不算冷却、不加伤害）；
     *   1 秒冷却内不触发；主手镜光长枪 ×1.5。
     */
    private static void applyCurseBonusDamage(ServerPlayer player, LivingHurtEvent event) {
        // 统计负面附魔总数
        int curseCount = countCurses(player.getItemBySlot(EquipmentSlot.HEAD))
                + countCurses(player.getItemBySlot(EquipmentSlot.CHEST))
                + countCurses(player.getItemBySlot(EquipmentSlot.LEGS))
                + countCurses(player.getItemBySlot(EquipmentSlot.FEET))
                + countCurses(player.getMainHandItem());

        // 没有负面附魔：不触发（也没冷却可说）
        if (curseCount <= 0) {
            return;
        }

        // 1 秒内置冷却
        long now = player.level().getGameTime();
        long readyAt = CURSE_DAMAGE_READY_AT.getOrDefault(player.getUUID(), 0L);
        if (now < readyAt) {
            return;
        }
        CURSE_DAMAGE_READY_AT.put(player.getUUID(), now + CURSE_DAMAGE_COOLDOWN_TICKS);

        // 追加伤害 = 负面附魔总数 × 手持武器攻击伤害（面板）
        double attackDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double bonus = curseCount * attackDamage;

        // 主手是镜光长枪：追加伤害 ×1.5
        if (player.getMainHandItem().getItem() instanceof MirrorSpearItem) {
            bonus *= SPEAR_BONUS_MULTIPLIER;
        }

        // 加进本次攻击的伤害里一起结算
        event.setAmount((float) (event.getAmount() + bonus));
    }

    /**
     * 数单个物品上的负面附魔个数：
     *   原版 isCurse()（绑定/消失诅咒等）或本模组的侵蚀诅咒都算；
     *   同一个附魔无论几级都只算 1 个。
     */
    private static int countCurses(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Enchantment enchantment : EnchantmentHelper.getEnchantments(stack).keySet()) {
            if (enchantment.isCurse() || enchantment == ModEnchantments.EROSION_CURSE.get()) {
                count++;
            }
        }
        return count;
    }
}
