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
 * 【瞬光】附魔的效果实现（星光之手专属）。
 *
 * 效果（用户 2026-11-26 指定）：每级攻速加成
 *   1 级 +0.3 / 2 级 +0.4 / 3 级 +0.5 / 4 级 +0.6 / 5 级 +0.7。
 *
 * 实现方式与迅捷打击（SwiftStrikeEffect）相同：监听 Forge 的
 * ItemAttributeModifierEvent，在计算"这个物品提供哪些属性修饰"时
 * 把攻速加成插进去——装备时自动生效、卸下时自动移除，tooltip 也能正确显示。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class SwiftFlashEffect {

    /** 这条攻速加成的固定"身份证"（装/卸必须同 UUID，Forge 靠它配对） */
    private static final UUID SWIFT_FLASH_UUID =
            UUID.fromString("c7f21a48-53b9-4e22-a6d4-1b0e9f5c8d72");

    /** 下标 = 附魔等级：1~5 级的攻速加成 */
    private static final double[] BONUS_PER_LEVEL = {0.0D, 0.3D, 0.4D, 0.5D, 0.6D, 0.7D};

    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        // 只在主手生效
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }

        ItemStack stack = event.getItemStack();
        int level = stack.getEnchantmentLevel(ModEnchantments.SWIFT_FLASH.get());
        if (level <= 0) {
            return;
        }

        event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(
                SWIFT_FLASH_UUID,
                "瞬光",
                BONUS_PER_LEVEL[level],
                AttributeModifier.Operation.ADDITION
        ));
    }
}
