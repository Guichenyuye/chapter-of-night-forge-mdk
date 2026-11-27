package com.example.examplemod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.BakedModelWrapper;

/**
 * 【只改"物品栏里的样子"的模型包装器】（通用版，所有武器共用）
 *
 * 背景：
 *   武器的物品模型是 3D 的 OBJ 模型（手持、展示框、掉落物都用它）。
 *   但 3D 模型塞进 16x16 的格子会显得又小又怪，所以物品栏（GUI 视角）我们想显示
 *   一张平面的斜视图图标（textures/item/weapons/<武器名>.png）。
 *
 *   原版一个物品只能有一个模型，没法"GUI 用平面、手持用 3D"。
 *   但 Forge 的 ItemRenderer 在画每一帧之前会调用
 *       model.applyTransform(视角, poseStack, 是否左手)
 *   并且**用它的返回值**去取要画的面（quads）。所以我们只要重写这个方法：
 *       - 视角是 GUI（物品栏 / 箱子格 / 工作台格）→ 返回平面模型
 *       - 其他视角（第一/第三人称、掉落物、展示框）→ 原样交给 3D 模型
 *   就能做到"一个物品两副面孔"，不需要自定义渲染器。
 *
 * 这个类只做委托，不碰几何数据：面、材质、粒子图标全部沿用传入的 3D 模型。
 * （原 ShadowScytheGuiModel，2026-11-25 资源分类整改时改为通用类。）
 */
public class WeaponGuiModel extends BakedModelWrapper<BakedModel>
{
    /** 专门用来在 GUI 里显示的平面模型（item/generated 那种平面图）。 */
    private final BakedModel guiModel;

    public WeaponGuiModel(BakedModel original, BakedModel guiModel)
    {
        super(original);
        this.guiModel = guiModel;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext transformType, PoseStack poseStack, boolean applyLeftHandTransform)
    {
        if (transformType == ItemDisplayContext.GUI)
        {
            // 注意：这里不能先给 3D 模型应用变换再换模型，否则两个模型的
            // display 变换会叠加（图标会跑飞）。直接把视角交给平面模型，让它
            // 用自己的 display.gui（继承自 item/generated）来摆正。
            return guiModel.applyTransform(transformType, poseStack, applyLeftHandTransform);
        }
        return super.applyTransform(transformType, poseStack, applyLeftHandTransform);
    }
}
