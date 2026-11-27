package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.mojang.logging.LogUtils;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 【武器模型的烘焙接管】（通用版，一把武器一行配置即可）
 *
 * 每把"3D 模型 + 平面图标"的武器都要做两件事：
 *
 *   1. registerAdditional：
 *      平面图标模型（models/item/weapons/<名>_gui.json）没有任何物品直接引用，
 *      不主动注册就不会被游戏烘焙，所以这里挨个注册。
 *
 *   2. modifyBakingResult：
 *      把武器的物品模型替换成 WeaponGuiModel 包装器——GUI 视角显示平面图标，
 *      其余视角（手持/展示框/掉落）用 3D OBJ 模型。
 *
 * 【路径规则】注册 inventory 变体模型时，path 不能带 "item/" 前缀——
 * 原版 ModelBakery.loadModel 会自动 withPrefix("item/")，写两遍就变成
 * models/item/item/... 导致 FileNotFoundException（紫黑方块的根源）。
 * 子文件夹（weapons/）可以带，最终加载 models/item/weapons/xxx_gui.json。
 *
 * 事件都在 MOD 总线、只在客户端触发（Dist.CLIENT），服务端不会碰这些类。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponModelEvents
{
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * 需要接管 GUI 图标的武器清单。
     * itemPath = 物品注册名；flatPath = 平面图标模型路径（不带 item/ 前缀）。
     * 新增武器时在这里加一行，再补一个 <名>_gui.json 模型即可。
     */
    private static final List<String[]> WEAPONS = List.of(
            new String[]{"shadow_scythe", "weapons/shadow_scythe_gui"},
            new String[]{"mirror_spear", "weapons/mirror_spear_gui"},
            new String[]{"flash_blade", "weapons/flash_blade_gui"},
            new String[]{"shattered_blade", "weapons/shattered_blade_gui"},
            new String[]{"dream_cap", "accessories/dream_cap_gui"}
    );

    private WeaponModelEvents()
    {
    }

    @SubscribeEvent
    public static void registerAdditional(ModelEvent.RegisterAdditional event)
    {
        for (String[] weapon : WEAPONS)
        {
            event.register(flatInventory(weapon[1]));
        }
    }

    @SubscribeEvent
    public static void modifyBakingResult(ModelEvent.ModifyBakingResult event)
    {
        Map<ResourceLocation, BakedModel> models = event.getModels();

        for (String[] weapon : WEAPONS)
        {
            String itemId = weapon[0];
            String flatPath = weapon[1];

            ModelResourceLocation inventoryKey = new ModelResourceLocation(
                    Objects.requireNonNull(ResourceLocation.tryBuild(ExampleMod.MODID, itemId)), "inventory");
            BakedModel threeDModel = models.get(inventoryKey);
            if (threeDModel == null)
            {
                LOGGER.warn("[夜之章] 找不到 {} 的 3D 模型 {}，GUI 平面图标不会生效", itemId, inventoryKey);
                continue;
            }

            BakedModel flatModel = findFlatModel(models, flatPath);
            if (flatModel == null)
            {
                LOGGER.warn("[夜之章] 找不到 {} 的平面图标模型，物品栏会继续显示 3D 模型", flatPath);
                continue;
            }

            models.put(inventoryKey, new WeaponGuiModel(threeDModel, flatModel));
            LOGGER.info("[夜之章] {} 模型已接管：GUI 显示平面图标，其余视角显示 3D 模型", itemId);
        }
    }

    /** 平面模型的注册键：(<namespace>:<flatPath>, "inventory") */
    private static ModelResourceLocation flatInventory(String flatPath)
    {
        return new ModelResourceLocation(
                Objects.requireNonNull(ResourceLocation.tryBuild(ExampleMod.MODID, flatPath)), "inventory");
    }

    /**
     * 取平面模型。正常情况下键就是 ("...:<flatPath>", "inventory")，
     * 但为了不被不同 Forge 版本对 additional model 的变体命名差异坑到，
     * 取不到时再按"命名空间 + 路径"兜底扫一遍（不管变体叫什么）。
     */
    private static BakedModel findFlatModel(Map<ResourceLocation, BakedModel> models, String flatPath)
    {
        BakedModel direct = models.get(flatInventory(flatPath));
        if (direct != null)
        {
            return direct;
        }
        for (Map.Entry<ResourceLocation, BakedModel> entry : models.entrySet())
        {
            ResourceLocation key = entry.getKey();
            if (ExampleMod.MODID.equals(key.getNamespace()) && flatPath.equals(key.getPath()))
            {
                return entry.getValue();
            }
        }
        return null;
    }
}
