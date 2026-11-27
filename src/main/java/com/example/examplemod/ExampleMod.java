package com.example.examplemod;
import com.example.examplemod.enchantment.ModEnchantments;
import com.example.examplemod.item.accessories.CuriosCompat;
import com.example.examplemod.network.ModNetwork;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(ExampleMod.MODID)
public class ExampleMod
{
    // 定义你的 MODID
    public static final String MODID = "chapter_of_night";
    // 日志记录器
    private static final Logger LOGGER = LogUtils.getLogger();

    // ==========================================================================
    // 【2026-11-23 已移除的记录】这里原本有两行 MDK 模板自带的空壳注册器：
    //   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    //   public static final DeferredRegister<Item>  ITEMS  = DeferredRegister.create(ForgeRegistries.ITEMS,  MODID);
    // 移除原因：从未往里登记过任何条目；物品实际全部走 ModItems.ITEMS，留着是冗余并埋着重名隐患。
    // 以后加物品 -> 继续往 ModItems.ITEMS 里 .register(...)（不用恢复这里）
    // 以后加方块 -> 新建 ModBlocks.java，在里面建一个 DeferredRegister<Block>（也只需一个，不用恢复这里）
    // 因这两行移除而失效的 import 也一并删掉了：Block / Blocks / Item / ForgeRegistries
    // ==========================================================================
    // 创造模式物品栏的注册器（这个是真在用的，保留）
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // 创建你的专属创造模式物品栏（夜之章）
    public static final RegistryObject<CreativeModeTab> CHAPTER_TAB = CREATIVE_MODE_TABS.register("chapter_tab", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ModItems.SHADOW_INGOT.get().getDefaultInstance()) // 用幽影锭当图标
            .displayItems((parameters, output) -> {
                output.accept(ModItems.SHADOW_INGOT.get());
                output.accept(ModItems.SAKURA_INGOT.get());
                output.accept(ModItems.JADE_INGOT.get());
                output.accept(ModItems.BLOOD_INGOT.get());

                output.accept(ModItems.SHADOW_SCYTHE.get());
                output.accept(ModItems.MIRROR_SPEAR.get());
                output.accept(ModItems.FLASH_BLADE.get());
                output.accept(ModItems.SHATTERED_BLADE.get());
                output.accept(ModItems.GREEN_DEMON_NECKLACE.get());
                output.accept(ModItems.DREAM_CAP.get());
                output.accept(ModItems.MIDNIGHT_MIRROR.get());
                output.accept(ModItems.WITH_NIGHT_BADGE.get());
            }).build());

    public ExampleMod(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();
        // 注册各类事件
        modEventBus.addListener(this::commonSetup);

        // 【2026-11-23 已移除的记录】这里曾经有：
        //   BLOCKS.register(modEventBus);
        //   ITEMS.register(modEventBus);
        // 随上面两个空壳注册器一并移除。物品注册统一走下方 ModItems.register(modEventBus)。
        CREATIVE_MODE_TABS.register(modEventBus);

        // 🔥 最重要的一行！调用 ModItems 里的注册方法，把 4 个锭注册进游戏
        ModItems.register(modEventBus);

        // 【新增】注册"血战"附魔，把它的注册器挂到事件总线
        ModEnchantments.register(modEventBus);

        // 【2026-11-25】注册投掷实体（被扔出去的镜光长枪）
        ModEntities.register(modEventBus);

        // 注册 Forge 事件
        MinecraftForge.EVENT_BUS.register(this);

        // 注册配置
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("HELLO FROM COMMON SETUP");

        // 【2026-11-26】注册网络通道（F 键技能系统：剑气/瞬移都在服务端执行）
        event.enqueueWork(ModNetwork::register);

        // 【2026-11-26】注册 Curios 饰品栏能力（绿魔项链→项链栏、空梦帽→头饰栏）
        event.enqueueWork(CuriosCompat::register);
    }

    // 服务器启动事件
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        LOGGER.info("HELLO from server starting");
    }

    // 客户端事件
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }

        /**
         * 【2026-11-25 已移除的诊断代码】这里曾经有一段 SCYTHE-PROBE：
         * 它在模型烘焙完成后把镰刀模型的面数和包围盒打进日志，用来定位
         * "模型在游戏里只剩一小块" 的问题。结论是 OBJ 里 54 个立方体全都叫
         * `o cube`，被 Forge 的加载器按名字去重后只剩 1 个（面数 6）。
         * 用 tools/fix_obj_names.py 改名成 cube_1..cube_54 后，面数变成 324，问题解决。
         * 探针已完成使命所以删除；以后需要复查模型可以用同样的思路临时加回来。
         */
    }
}
