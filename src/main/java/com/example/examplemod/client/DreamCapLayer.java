package com.example.examplemod.client;

import com.example.examplemod.ModItems;
import com.example.examplemod.item.accessories.CuriosCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 【空梦帽 · 头顶 3D 渲染层】
 *
 * 为什么要用 Layer：之前用 RenderLivingEvent.Post 画，但 Post 触发时
 * 生物渲染的 PoseStack 已经弹回实体原点（脚底），头部骨骼偏移全部失效，
 * 帽子就画到了脚上。Layer 在生物渲染流程【内部】执行，此时坐标系
 * 已经是"模型空间"（原点在身体上方、带翻转），和原版 CustomHeadLayer
 * 一模一样，头部骨骼的 translateAndRotate 才能真正定位到头顶。
 *
 * 流程照抄原版 CustomHeadLayer.render：
 *   1. 婴儿生物缩放修正；
 *   2. 头部骨骼 translateAndRotate（跟随转头/抬头）；
 *   3. translateToHead 三步：上移 -0.25 → Y 轴转 180° → 缩放翻转 0.625；
 *   4. 用 HEAD 上下文渲染物品模型（自动应用 display.head 参数）。
 *
 * 原版 CustomHeadLayer 对盔甲类物品会跳过渲染，两者不冲突；
 * 盔甲层贴图是全透明的，原版盔甲层也画不出东西——头顶只有这一层帽模型。
 */
public class DreamCapLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel>
        extends RenderLayer<T, M> {

    public DreamCapLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        // 检测 Curios 头饰栏（2026-11-26 空梦帽从盔甲槽改到 Curios head 槽）
        if (!CuriosCompat.isWearing(entity, ModItems.DREAM_CAP.get())) {
            return;
        }
        ItemStack hat = new ItemStack(ModItems.DREAM_CAP.get());

        poseStack.pushPose();

        // 婴儿生物的缩放修正（照抄 CustomHeadLayer，村民有独立模型要排除）
        if (entity.isBaby() && !(entity instanceof Villager)) {
            poseStack.translate(0.0F, 0.03125F, 0.0F);
            poseStack.scale(0.7F, 0.7F, 0.7F);
            poseStack.translate(0.0F, 1.0F, 0.0F);
        }

        // 跟随头部骨骼（转头/抬头时帽子跟着动）
        this.getParentModel().getHead().translateAndRotate(poseStack);

        // 原版 CustomHeadLayer.translateToHead：移到头顶 + 翻转坐标系
        poseStack.translate(0.0F, -0.25F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.625F, -0.625F, -0.625F);

        Minecraft.getInstance().getItemRenderer().renderStatic(
                hat,
                ItemDisplayContext.HEAD,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                0
        );

        poseStack.popPose();
    }
}
