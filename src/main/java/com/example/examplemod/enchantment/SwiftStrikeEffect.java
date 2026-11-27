package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * 【迅捷打击】附魔的效果实现（剑通用）。
 *
 * 效果：带此附魔的剑，每级 +0.1 攻击速度
 *       1 级 +0.1，2 级 +0.2，3 级 +0.3，4 级 +0.4。
 *
 * 【为什么用 ItemAttributeModifierEvent，而不是像侵蚀那样挂到玩家身上】
 * 攻速是"物品的属性"——原版剑天生带 -2.4 攻速（把基础 4.0 拉到 1.6）。
 * Forge 提供了专门的事件，在计算"某个物品提供哪些属性修饰"时让我们插手。
 * 用它的好处：
 *   1. 装备时自动加上、卸下时自动移除，完全不用我们自己管（Forge 保证两端一致）；
 *   2. 客户端看物品提示（tooltip）时也会触发，所以属性提示里能正确显示攻速变化；
 *   3. 不需要存档/登录/重生那套恢复逻辑——因为加成是跟着物品走的，不是跟着玩家。
 * 这就比"每 tick 检测手持 + 动态改玩家属性"干净得多。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class SwiftStrikeEffect {

    // 固定 UUID：作为这条攻速加成的唯一身份证。
    // Forge 要求同一个 modifier 在"装备"和"卸下"时用同一个 UUID，否则会算错，
    // 所以必须是写死的常量，不能每次 new 一个随机值。
    private static final UUID SWIFT_STRIKE_UUID =
            UUID.fromString("b4e91f7c-2a58-4d63-9f17-8c0d3a6b2e45");

    // 每级增加的攻速（题目要求 1~4 级 = 0.1~0.4）
    private static final double BONUS_PER_LEVEL = 0.1D;

    /**
     * 当 Forge 计算某个物品的属性修饰时触发（装备/卸下/渲染提示都会调）。
     */
    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        // 只在主手槽位生效——和附魔定义里的 EquipmentSlot.MAINHAND 保持一致。
        // 事件对每个槽位（主手/副手/头/胸…）都会触发，剑拿副手时这里要跳过。
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }

        ItemStack stack = event.getItemStack();

        // 读这把剑上"迅捷打击"的等级；没有这附魔（等级 0）就不加任何东西。
        int level = stack.getEnchantmentLevel(ModEnchantments.SWIFT_STRIKE.get());
        if (level <= 0) {
            return;
        }

        // 构造攻速加成：
        //   - 固定 UUID
        //   - 名字"迅捷打击"（便于在属性提示里识别）
        //   - 数值 = 等级 × 0.1（1 级 0.1 … 4 级 0.4）
        //   - Operation.ADDITION = 在原版剑的攻速基础上直接相加
        //     原版剑攻速约 1.6，加完变成 1.7 / 1.8 / 1.9 / 2.0
        AttributeModifier modifier = new AttributeModifier(
                SWIFT_STRIKE_UUID,
                "迅捷打击",
                level * BONUS_PER_LEVEL,
                AttributeModifier.Operation.ADDITION
        );

        // 挂到"攻击速度"属性上。装/卸的同步由 Forge 的这个事件机制自动处理。
        event.addModifier(Attributes.ATTACK_SPEED, modifier);
    }
}
