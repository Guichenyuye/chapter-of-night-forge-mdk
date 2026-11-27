package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModEntities;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端实体渲染注册：把"投掷出去的镜光长枪"实体和渲染器绑在一起。
 * 不注册这一步的话实体照样存在（能命中、能捡回），但画面上看不见。
 * 注意 bus = Bus.MOD：渲染注册只走 mod 事件总线，且只在客户端执行。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_MIRROR_SPEAR.get(), MirrorSpearRenderer::new);
    }

    /**
     * 给玩家渲染器挂"空梦帽头顶渲染层"。
     * Layer 在生物渲染流程内部执行，坐标系正确（旧的 RenderLivingEvent.Post 方案
     * 因为 PoseStack 已弹回脚底原点，帽子画到了脚上）。
     */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<? extends Player, ? extends EntityModel<? extends Player>> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new DreamCapLayer<>(playerRenderer));
            }
        }
    }
}
