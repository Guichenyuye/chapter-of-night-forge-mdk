package com.example.examplemod.network;

import com.example.examplemod.ExampleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 【夜之章的网络通道】（2026-11-26 新增，F 键技能系统用）。
 *
 * 【为什么需要网络包】按键检测只能发生在客户端（键盘是客户端的东西），
 * 但技能的实际效果（射剑气、瞬移）必须在服务端执行才是权威的——
 * 否则外面的人一改客户端代码就能随便瞬移/无限剑气。
 *
 * 流程：客户端检测到 F 键 → 发 SkillKeyPacket → 服务端收包后
 * 在服务端重新验证条件（手里有没有镰刀/戴没戴帽子）再执行效果。
 *
 * 注册时机：ExampleMod.commonSetup 里调用 ModNetwork.register()。
 */
public class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ExampleMod.MODID, "skill"),
            () -> PROTOCOL_VERSION,                       // 客户端版本
            PROTOCOL_VERSION::equals,                     // 服务端接受的版本
            PROTOCOL_VERSION::equals                      // 客户端接受的版本
    );

    public static void register() {
        // 消息 id 0：F 键动作包。参数：id、包类、编码、解码、处理
        CHANNEL.registerMessage(0, SkillKeyPacket.class,
                SkillKeyPacket::encode,
                SkillKeyPacket::decode,
                SkillKeyPacket::handle);
    }
}
