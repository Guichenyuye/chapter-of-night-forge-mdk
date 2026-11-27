package com.example.examplemod.client;

import com.example.examplemod.entity.ThrownMirrorSpear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * 【被投掷的镜光长枪】的客户端渲染器。
 *
 * 2026-11-25 重写：之前继承 ArrowRenderer（原版箭矢渲染器）画的是
 * "箭形平面贴图"，它按原版箭的 UV 坐标去采样贴图，采到的区域基本是
 * 透明像素 → 实体在飞、能打人，但画面上完全看不见。
 *
 * 现在改成参照原版三叉戟 ThrownTridentRenderer 的思路：
 * 用物品渲染器直接画长枪的完整 3D 模型（就是手里拿的那个 OBJ 模型），
 * 对齐实体的飞行朝向（包括俯仰角），飞行中就是一支真长枪在飞。
 *
 * 渲染流程（每一帧）：
 *   1. 绕 Y 轴转"水平朝向"、绕 Z 轴转"俯仰角"——把坐标系对齐飞行方向
 *      （这两步和原版三叉戟一模一样）；
 *   2. 再绕 Y 轴转 -90°：长枪 OBJ 的长轴是 Z 方向（尖端 +Z），把它转到飞行方向上；
 *   3. 缩放 0.3：模型长 4.36 格，缩到约 1.3 格（接近原版三叉戟的飞行尺寸）；
 *   4. 用 ItemDisplayContext.NONE 渲染：不套用模型 JSON 里的 display 变换
 *      （如果用 GROUND 会吃到 ground 的 0.15 缩放，把枪变得只有指甲盖大）。
 */
public class MirrorSpearRenderer extends EntityRenderer<ThrownMirrorSpear> {

    /** 原版 ItemRenderer：负责把物品的烘焙模型画出来 */
    private final ItemRenderer itemRenderer;

    public MirrorSpearRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ThrownMirrorSpear entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        // 1) 对齐飞行方向（与原版三叉戟 ThrownTridentRenderer 相同的两段旋转）
        //    水平朝向：yRot 插值（yRotO = 上一帧的值，插值让飞行更平滑）
        poseStack.mulPose(Axis.YP.rotationDegrees(
                Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
        //    俯仰角：往上扔时枪头上仰，往下扔时下俯
        poseStack.mulPose(Axis.ZP.rotationDegrees(
                Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));

        // 2) 模型自身对齐：OBJ 长轴沿 +Z，当前坐标系里"飞行方向 = -X"，
        //    绕 Y 转 -90° 把 +Z 转到 -X（如果进游戏发现枪尖朝后，把这行改成 +90）
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));

        // 3) 缩放：1.0 = 等比例原尺寸（模型长 4.36 格）。
        //    【巨大化】附魔按等级放大：1级 ×1.1 / 2级 ×1.3 / 3级 ×1.5
        float size = ThrownMirrorSpear.COLOSSAL_SIZE[
                Math.min(entity.getColossalLevel(), ThrownMirrorSpear.COLOSSAL_SIZE.length - 1)];
        poseStack.scale(size, size, size);

        // 4) 画物品模型。NONE = 不套用 display 变换，位置朝向全由上面的旋转控制
        this.itemRenderer.renderStatic(entity.getSpearStack(), ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /**
     * 物品模型走的是方块/物品图集（Atlas），这个方法在物品渲染路径下不会被
     * 直接用到，但抽象方法必须实现——返回图集位置即可。
     */
    @Override
    public ResourceLocation getTextureLocation(ThrownMirrorSpear entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
