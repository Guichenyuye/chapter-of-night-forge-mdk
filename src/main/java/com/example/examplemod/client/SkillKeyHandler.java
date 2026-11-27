package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModItems;
import com.example.examplemod.item.accessories.CuriosCompat;
import com.example.examplemod.item.weapons.ShatteredBladeItem;
import com.example.examplemod.item.weapons.ShadowScytheItem;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SkillKeyPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 【技能键按下检测】（仅客户端）。
 *
 * 每个客户端 tick 消费一次按键点击事件（consumeClick 能把积压的点击
 * 全部消化掉，即使在菜单里按了也会在回到游戏后触发）。
 *
 * 分发逻辑（客户端只做"该发哪种包"的判断，最终验证在服务端）：
 *   1. 主手持幽影之镰        → 发 SCYTHE_QI（剑气）；
 *   2. 戴空梦帽 + 主手为空    → 发 CAP_TELEPORT（瞬移）。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class SkillKeyHandler {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();

        // 先把这一帧攒下的按键点击全部消费掉（就算没进游戏/开着界面也要清，
        // 否则按键会在关闭界面后"补发"出来）
        boolean pressed = false;
        while (ModKeyBindings.SKILL_KEY.consumeClick()) {
            pressed = true;
        }

        // 没进游戏 / 正开着任何界面（背包、设置等）/ 这帧没按 → 不触发
        if (minecraft.player == null || minecraft.screen != null || !pressed) {
            return;
        }

        ItemStack mainHand = minecraft.player.getMainHandItem();

        if (mainHand.getItem() instanceof ShadowScytheItem) {
            // 情况 1：主手是幽影之镰 → 剑气
            ModNetwork.CHANNEL.sendToServer(new SkillKeyPacket(SkillKeyPacket.Action.SCYTHE_QI));
        } else if (mainHand.getItem() instanceof ShatteredBladeItem) {
            // 情况 2：主手是裂空刃 → 空间移动（有空间切割附魔时服务端自动切换为切割）
            ModNetwork.CHANNEL.sendToServer(new SkillKeyPacket(SkillKeyPacket.Action.BLADE_SPATIAL));
        } else if (mainHand.isEmpty()
                && CuriosCompat.isWearing(minecraft.player, ModItems.DREAM_CAP.get())) {
            // 情况 3：主手为空 + 头饰栏（Curios）戴着空梦帽 → 瞬移到落地长枪
            ModNetwork.CHANNEL.sendToServer(new SkillKeyPacket(SkillKeyPacket.Action.CAP_TELEPORT));
        }
    }
}
