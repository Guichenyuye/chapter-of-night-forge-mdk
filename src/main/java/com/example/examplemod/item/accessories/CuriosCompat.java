package com.example.examplemod.item.accessories;

import com.example.examplemod.ModItems;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.UUID;

/**
 * 【Curios 饰品栏适配】（2026-11-26 接入 Curios API 5.14.1）。
 *
 * 职责两件事：
 *   1. register()：在 commonSetup 阶段（enqueueWork）给绿魔项链注册"项链"槽
 *      能力、给空梦帽注册"头饰"槽能力。物品能不能放进某个槽由
 *      data/curios/tags/items/{necklace,head}.json 物品标签决定；
 *      玩家身上的头饰槽由 data/chapter_of_night/curios/entities/player.json 提供。
 *   2. isWearing()：统一的"饰品栏里有没有这件物品"检测——原来空梦帽检测
 *      盔甲头盔槽（EquipmentSlot.HEAD）、项链检测快捷栏，改用 Curios 后
 *      全部收敛到这里，替代盔甲槽检测。
 *
 * 【空梦帽属性】2026-11-26 用户指定：佩戴攻击力 +20%
 * （MULTIPLY_TOTAL，写在 ICurioItem.getAttributeModifiers 里，
 * Curios 对槽位物品自动应用属性）。连携机制（戴帽+长枪→力量 II）
 * 已随属性改版一并移除。Curios 传入的 uuid 是每个槽位固定的，直接复用。
 */
public final class CuriosCompat {

    private CuriosCompat() {
    }

    /** commonSetup 里 enqueueWork 调用：注册两件饰品的 Curios 能力 */
    public static void register() {
        // 绿魔项链：项链栏
        CuriosApi.registerCurio(ModItems.GREEN_DEMON_NECKLACE.get(), new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) {
                // 右键直接戴进项链栏
                return true;
            }
        });

        // 空梦帽：头饰栏
        CuriosApi.registerCurio(ModItems.DREAM_CAP.get(), new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) {
                // 右键直接戴进头饰栏
                return true;
            }

            @Override
            public ICurio.SoundInfo getEquipSound(SlotContext ctx, ItemStack stack) {
                // 保持原来的下界合金装备音效
                return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_NETHERITE, 1.0F, 1.0F);
            }

            @Override
            public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
                    SlotContext ctx, UUID uuid, ItemStack stack) {
                // 2026-11-26 用户指定：护甲/韧性/击退抗性取消，改为攻击力 +20%
                // （MULTIPLY_TOTAL = 面板攻击力整体 ×1.2，和力量药水同一种乘算方式）
                Multimap<Attribute, AttributeModifier> map = ArrayListMultimap.create();
                map.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                        uuid, "Dream cap attack boost", 0.2D, AttributeModifier.Operation.MULTIPLY_TOTAL));
                return map;
            }
        });

        // 子夜徽章：护符栏（charm）
        CuriosApi.registerCurio(ModItems.MIDNIGHT_MIRROR.get(), new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) {
                // 右键直接装进护符栏
                return true;
            }
        });

        // 与夜徽章：护符栏（charm）
        CuriosApi.registerCurio(ModItems.WITH_NIGHT_BADGE.get(), new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) {
                // 右键直接装进护符栏
                return true;
            }
        });
    }

    /**
     * 饰品栏里是否佩戴着某件物品（双端通用：Curios capability 在客户端也有，
     * SkillKeyHandler 客户端预检和 DreamCapLayer 渲染都靠它）。
     */
    public static boolean isWearing(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity)
                .resolve()
                .map(handler -> handler.findFirstCurio(item).isPresent())
                .orElse(false);
    }
}
