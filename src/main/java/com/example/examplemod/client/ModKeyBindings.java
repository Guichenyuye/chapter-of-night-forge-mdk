package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * 【夜之章技能键】（2026-11-26 新增，默认鼠标侧键4）。
 *
 * 夜之章所有"护甲通用技能"统一走这一个键：
 *   - 主手持幽影之镰按下 → 发射剑气；
 *   - 戴空梦帽且主手为空按下 → 瞬移到最近的落地长枪。
 *
 * 【默认键位】鼠标侧键 4（GLFW_MOUSE_BUTTON_4 = 第 4 个鼠标按键，
 *   通常是滚轮下方"后退"那个侧键；若没反应可在"选项 → 控件"里
 *   找到"夜之章"分类重新绑定）。
 *
 * 本类只负责把按键注册进游戏（MOD 总线，仅客户端）；
 * 按键的按下检测在 SkillKeyHandler 里做。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModKeyBindings {

    /** 技能键：默认鼠标侧键4。第一参数是设置界面的显示文本 key */
    public static final KeyMapping SKILL_KEY = new KeyMapping(
            "key.chapter_of_night.skill",
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_4,
            "key.categories.chapter_of_night"
    );

    /** 把按键注册进"控件"设置界面（客户端启动时调用一次） */
    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SKILL_KEY);
    }
}
