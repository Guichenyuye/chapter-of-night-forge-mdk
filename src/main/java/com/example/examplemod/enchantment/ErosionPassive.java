package com.example.examplemod.enchantment;
import com.example.examplemod.ModItems;
import com.example.examplemod.ExampleMod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * 【侵蚀】被动
 * 效果：手持幽影之镰击杀生物时，永久 +0.01 攻击力，无上限（杀得越多越强）。
 *
 * 设计要点：
 * 1. 层数存在玩家 NBT 的 PlayerPersisted 子标签里，退出重进、死亡重生都不会丢。
 * 2. 攻击力加成用一个固定 UUID 的 AttributeModifier 表示；每次层数变化
 *    先移除旧的、再加新的，保证同时只有一个"侵蚀"加成在生效。
 * 3. 原版不会自动恢复我们自定义的 modifier，所以登录/重生/换维度时
 *    要读回层数重新挂一次，否则重进游戏加成会消失。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class ErosionPassive {

    // 固定 UUID：作为"侵蚀"加成的唯一身份证。
    // 必须是固定值（不能每次随机），这样移除旧加成时才能准确找到它。
    private static final UUID EROSION_UUID = UUID.fromString("6f2a9c14-3b7d-4e8f-9a21-5c0d7e8f1a2b");

    // 存层数的 NBT 键名（前缀 modid 防止和其他 mod 撞名）
    private static final String NBT_KEY = "chapter_of_night.erosion_stacks";

    // 每层增加的攻击力（题目要求 0.01）；无上限，层数乘以这个值即可
    private static final double BONUS_PER_STACK = 0.01D;

    /**
     * 击杀生物时触发。
     * LivingDeathEvent 在任意生物死亡时触发，这里只关心"是不是玩家手持镰刀杀的"。
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        // 只在服务端处理（属性、存档都是服务端的事，客户端不做）
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        // 拿到造成致命一击的实体：getEntity() 是伤害来源的"主人"。
        // 近战是玩家本人；用剑气（箭）击杀时，这里会返回射箭的玩家，正好都覆盖。
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }

        // 必须主手拿着幽影之镰才算（和镰刀其他被动的判定条件一致）
        if (!player.getMainHandItem().is(ModItems.SHADOW_SCYTHE.get())) {
            return;
        }

        // 层数 +1，写回玩家的 NBT（跟随存档保存，且死亡重生也不丢，见下方 getStacks/setStacks）
        int stacks = getStacks(player) + 1;   // 无上限，一直累加
        setStacks(player, stacks);

        // 按新层数刷新攻击力加成
        applyErosion(player);
    }

    // ==========================================================================
    // 【层数怎么存：为什么不能直接写在 PersistentData 根上】
    // Forge 的玩家数据（getPersistentData）确实会随存档保存，但"死亡重生"时不会整份复制。
    // 我核过 Forge 1.20.1 的 ServerPlayer.restoreFrom()：它只复制 PersistentData 里
    // 名为 "PlayerPersisted" 的子标签（常量 Player.PERSISTED_NBT_TAG），其余一概丢弃。
    // 所以层数如果直接写在根上，玩家一死就会归零——"永久叠加"就成了笑话。
    // 正确做法：层数存进 PlayerPersisted 这个子标签里，它会被原版原样复制到新玩家身上。
    //
    // 读取 getCompound(...) 拿到的是标签本身（不是副本），所以 putInt 能真正写回去。
    // ==========================================================================

    /** 读取当前侵蚀层数（从会被重生复制的 PlayerPersisted 子标签里取） */
    private static int getStacks(Player player) {
        return player.getPersistentData()
                .getCompound(Player.PERSISTED_NBT_TAG)  // 原版重生时会自动复制的子标签
                .getInt(NBT_KEY);
    }

    /** 写入侵蚀层数 */
    private static void setStacks(Player player, int stacks) {
        player.getPersistentData()
                .getCompound(Player.PERSISTED_NBT_TAG)
                .putInt(NBT_KEY, stacks);
    }

    /**
     * 把当前层数换算成攻击力加成，挂到玩家身上。
     * 做法：先按固定 UUID 移除旧加成，再重新加一个新的（数值 = 层数 × 0.01）。
     * 这样无论杀多少只，身上永远只有一条"侵蚀"加成，数值是累加后的结果。
     */
    private static void applyErosion(Player player) {
        // 攻击力属性实例（ATTACK_DAMAGE 就是原版的攻击伤害属性）
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) {
            return;
        }

        // 先移除旧的侵蚀加成（按 UUID 找，找不到也不报错）
        attack.removeModifier(EROSION_UUID);

        int stacks = getStacks(player);
        if (stacks <= 0) {
            return; // 0 层就不用加
        }

        // 构造新加成：名字"侵蚀"，数值 = 层数 × 每层加成，ADDITION=直接相加
        AttributeModifier modifier = new AttributeModifier(
                EROSION_UUID,                       // 固定 UUID
                "侵蚀",                              // 加成名字
                stacks * BONUS_PER_STACK,           // 累加数值，无上限
                AttributeModifier.Operation.ADDITION // 加法叠加到攻击力
        );
        attack.addPermanentModifier(modifier);
    }

    // ===== 下面三个事件：登录 / 重生 / 换维度后，重新把加成挂回去 =====
    // 原因：这些情况下玩家的 AttributeMap 会重建，自定义 modifier 不会自动恢复。
    // 从 NBT 读回层数再 applyErosion 一次，侵蚀加成才能"永久"生效。

    /** 玩家登录（进世界）时恢复加成 */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        applyErosion(event.getEntity());
    }

    /** 玩家死亡重生后恢复加成 */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        applyErosion(event.getEntity());
    }

    /** 玩家切换维度（如进出下界/末地）后恢复加成 */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        applyErosion(event.getEntity());
    }
}
