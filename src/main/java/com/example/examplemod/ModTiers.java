package com.example.examplemod;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.Tags;

public class ModTiers {
    public static final Tier SHADOW = new ForgeTier(
            3,                                // 挖掘等级
            1500,                             // 耐久度
            1.5F,                             // 挖掘速度
            5.0F,                             // 攻击力加成
            15,                               // 附魔能力
            Tags.Blocks.NEEDS_NETHERITE_TOOL, // 适用方块
            () -> Ingredient.of(ModItems.SHADOW_INGOT.get()) // 修复材料
    );

    /**
     * 【碧光】材料等级：给镜光长枪用。
     * 攻击力加成 5.0F = 下界合金(4.0F) + 1，正好比下界合金锭高 1 点（用户 2026-11-25 指定）。
     * 修复材料 = 碧光锭（长枪就是碧光锭锻造出来的，用同材料修合理）。
     */
    public static final Tier JADE = new ForgeTier(
            3,                                // 挖掘等级（和幽影同级）
            1500,                             // 耐久度
            1.5F,                             // 挖掘速度
            5.0F,                             // 攻击力加成（下界合金 +1）
            15,                               // 附魔能力
            Tags.Blocks.NEEDS_NETHERITE_TOOL, // 适用方块
            () -> Ingredient.of(ModItems.JADE_INGOT.get()) // 修复材料：碧光锭
    );

    /**
     * 【樱花】材料等级：给星光之手用（用户 2026-11-26 指定）。
     * 攻击力加成 5.0F（和幽影/碧光同级）；修复材料 = 樱花锭。
     */
    public static final Tier SAKURA = new ForgeTier(
            3,                                // 挖掘等级
            1500,                             // 耐久度
            1.5F,                             // 挖掘速度
            5.0F,                             // 攻击力加成（用户指定 5 点）
            15,                               // 附魔能力
            Tags.Blocks.NEEDS_NETHERITE_TOOL, // 适用方块
            () -> Ingredient.of(ModItems.SAKURA_INGOT.get()) // 修复材料：樱花锭
    );

    /**
     * 【血红】材料等级：给裂空刃用（用户 2026-11-26 指定：血红锭材料属性 5）。
     * 攻击力加成 5.0F（和幽影同级）；修复材料 = 血红锭。
     */
    public static final Tier BLOOD = new ForgeTier(
            3,                                // 挖掘等级
            1500,                             // 耐久度
            1.5F,                             // 挖掘速度
            5.0F,                             // 攻击力加成（用户指定 5 点）
            15,                               // 附魔能力
            Tags.Blocks.NEEDS_NETHERITE_TOOL, // 适用方块
            () -> Ingredient.of(ModItems.BLOOD_INGOT.get()) // 修复材料：血红锭
    );
}