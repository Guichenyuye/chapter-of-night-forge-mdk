package com.example.examplemod.enchantment;

import com.example.examplemod.ExampleMod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【空间切割 · 古城宝箱注入】（用户 2026-11-26 指定获取途径）。
 *
 * 空间切割不允许附魔台、不允许图书管理员交易（见 SpatialCuttingEnchantment），
 * 唯一来源 = 古城（Ancient City）宝箱概率获得。
 *
 * 实现：监听 Forge 总线的 LootTableLoadEvent（战利品表加载完成时），
 * 给原版 minecraft:chests/ancient_city 战利品表【追加】一个独立奖池——
 * 不动原版任何池子，只是多加一个：
 *   奖池 roll = 二项分布(1, 15%) → 每个古城宝箱 15% 概率多出
 *   一本"空间切割 I"附魔书；85% 概率什么都不出。
 *
 * 概率想调：改 binomial(1, 0.15F) 的第二个参数（0~1）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class SpatialCuttingLoot {

    /** 每个古城宝箱开出"空间切割 I"附魔书的概率 */
    private static final float ANCIENT_CITY_CHANCE = 0.15F;

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!BuiltInLootTables.ANCIENT_CITY.equals(name)) {
            return; // 只管古城的宝箱表
        }

        LootPool pool = LootPool.lootPool()
                // 二项分布(试验1次，成功率15%)：每次开箱独立判定
                .setRolls(BinomialDistributionGenerator.binomial(1, ANCIENT_CITY_CHANCE))
                .add(LootItem.lootTableItem(Items.ENCHANTED_BOOK)
                        .setWeight(1)
                        .apply(new SetEnchantmentsFunction.Builder()
                                .withEnchantment(ModEnchantments.SPATIAL_CUTTING.get(),
                                        ConstantValue.exactly(1.0F))))
                .name("chapter_of_night_spatial_cutting")
                .build();

        event.getTable().addPool(pool);
    }
}
