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
 * 【踏风】附魔的效果实现（靴子通用）。
 *
 * 效果：穿戴带此附魔的靴子时增加移动速度，
 *       1 级 +20%，2 级 +40%，3 级 +60%，4 级 +80%，5 级 +100%（翻倍）。
 *
 * 【为什么用 ItemAttributeModifierEvent】和迅捷打击（攻速）同一个思路：
 * 移速是"物品提供的属性"，Forge 在计算某个装备提供哪些属性修饰时触发本事件。
 * 好处：
 *   1. 穿上自动加、脱下自动移除，不用自己管同步；
 *   2. 物品提示（tooltip）里能正确显示移速变化；
 *   3. 加成跟着物品走，不需要存档/重生那套恢复逻辑。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class WindTreadEffect {

    // 固定 UUID：这条移速加成的唯一身份证。
    // 必须"装备/卸下"时用同一个 UUID（Forge 靠它配对增删），所以写死不能随机。
    private static final UUID WIND_TREAD_UUID =
            UUID.fromString("7c3a92e1-58bd-4f06-a4d2-1b9e6c85f3a7");

    // 每级增加的移速比例（1~5 级 = +20%~+100%）
    private static final double BONUS_PER_LEVEL = 0.2D;

    /**
     * 当 Forge 计算某个物品的属性修饰时触发（装备/卸下/渲染提示都会调）。
     */
    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        // 只在"脚部"槽位生效——和附魔定义里的 EquipmentSlot.FEET 保持一致。
        // 事件对每个槽位都会触发，靴子不在脚上（比如拿在手里）时不生效。
        if (event.getSlotType() != EquipmentSlot.FEET) {
            return;
        }

        ItemStack stack = event.getItemStack();

        // 读这双靴子上"踏风"的等级；没有这附魔（等级 0）就不加任何东西
        int level = stack.getEnchantmentLevel(ModEnchantments.WIND_TREAD.get());
        if (level <= 0) {
            return;
        }

        // 构造移速加成：
        //   - 数值 = 等级 × 0.2（1 级 0.2 … 5 级 1.0）
        //   - Operation.MULTIPLY_TOTAL = 按"移动速度总量"乘算，
        //     即 0.2 = +20%、1.0 = 翻倍。乘算而不是加法，才能表达"百分比移速"。
        AttributeModifier modifier = new AttributeModifier(
                WIND_TREAD_UUID,
                "踏风",
                level * BONUS_PER_LEVEL,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );

        // 挂到"移动速度"属性上。装/卸的同步由 Forge 的这个事件机制自动处理。
        event.addModifier(Attributes.MOVEMENT_SPEED, modifier);
    }
}
