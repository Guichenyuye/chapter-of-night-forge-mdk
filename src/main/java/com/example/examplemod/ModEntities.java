package com.example.examplemod;

import com.example.examplemod.entity.ThrownMirrorSpear;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 实体注册器。
 *
 * 新增一个"会飞的实体"（比如投掷出去的长枪）只需注册 EntityType：
 *   - 投射物类实体继承 AbstractArrow -> Projectile -> Entity，不是 LivingEntity，
 *     所以【不需要】注册实体属性（EntityAttributeCreationEvent 只管生物实体）；
 *   - 飞行轨迹、命中判定、插方块、捡回等行为由父类 AbstractArrow 提供。
 * 然后在 ExampleMod 构造函数里调用 ModEntities.register(modEventBus)。
 */
public class ModEntities {

    /** 实体注册器：ForgeRegistries.ENTITY_TYPES 是原版实体注册表 */
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ExampleMod.MODID);

    /**
     * 被投掷的镜光长枪。
     * sized(0.5, 0.5)  = 碰撞箱 0.5×0.5 格（和原版三叉戟一致）；
     * clientTrackingRange(64) = 最远 64 格内的玩家都能看到它；
     * updateInterval(20) = 每 20 tick 同步一次位置（投射物足够）。
     * MobCategory.MISC = 杂项（投射物、掉落物这类，不参与生物上限计算）。
     */
    public static final RegistryObject<EntityType<ThrownMirrorSpear>> THROWN_MIRROR_SPEAR =
            ENTITIES.register("thrown_mirror_spear",
                    () -> EntityType.Builder.<ThrownMirrorSpear>of(ThrownMirrorSpear::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(64)
                            .updateInterval(20)
                            .build("thrown_mirror_spear"));

    /** 在 ExampleMod 构造函数里调用，把注册器挂到 mod 事件总线 */
    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
