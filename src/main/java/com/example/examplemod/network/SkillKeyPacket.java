package com.example.examplemod.network;

import com.example.examplemod.item.accessories.DreamCapEffects;
import com.example.examplemod.item.weapons.ShatteredBladeEffects;
import com.example.examplemod.item.weapons.ShadowScytheItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 【F 键动作包】客户端 → 服务端："玩家按下了技能键"。
 *
 * 包体只有一个 int（动作编号），具体条件验证全部放在服务端做
 * （见各 handle 分支），客户端只负责"告诉服务端我按了键"。
 * 就算有人恶意发包，服务端条件不满足时什么都不会发生。
 */
public class SkillKeyPacket {

    /** 动作列表：顺序必须和客户端发送时一致 */
    public enum Action {
        /** 主手持幽影之镰：发射剑气 */
        SCYTHE_QI,
        /** 戴空梦帽 + 主手为空：瞬移到最近的落地长枪 */
        CAP_TELEPORT,
        /** 主手持裂空刃：空间移动（瞬移到准心位置；有空间切割则变为切割攻击） */
        BLADE_SPATIAL
    }

    private int actionOrdinal;

    public SkillKeyPacket(Action action) {
        this.actionOrdinal = action.ordinal();
    }

    /** 编码：把动作编号写进字节流 */
    public static void encode(SkillKeyPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.actionOrdinal);
    }

    /** 解码：从字节流读回动作编号；收到非法值直接当剑气之外处理为空 */
    public static SkillKeyPacket decode(FriendlyByteBuf buf) {
        int ordinal = buf.readVarInt();
        if (ordinal < 0 || ordinal >= Action.values().length) {
            ordinal = -1; // 非法编号，后面 handle 里会被忽略
        }
        SkillKeyPacket packet = new SkillKeyPacket(Action.SCYTHE_QI);
        packet.actionOrdinal = ordinal;
        return packet;
    }

    /**
     * 服务端处理：注意网络线程不能直接操作世界，必须 enqueueWork
     * 切到主线程再执行（原版 Forge 标准写法）。
     */
    public static void handle(SkillKeyPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return; // 只有玩家能发这个包
            }

            if (packet.actionOrdinal == Action.SCYTHE_QI.ordinal()) {
                // 剑气：服务端会重新验证"主手是不是幽影之镰 + 冷却"
                ShadowScytheItem.fireSwordQi(player);
            } else if (packet.actionOrdinal == Action.CAP_TELEPORT.ordinal()) {
                // 瞬移：服务端会重新验证"戴没戴空梦帽 + 主手是否为空"
                DreamCapEffects.tryTeleportToLandedSpear(player);
            } else if (packet.actionOrdinal == Action.BLADE_SPATIAL.ordinal()) {
                // 空间移动：服务端会重新验证"主手是不是裂空刃 + 冷却"
                ShatteredBladeEffects.spatialShift(player);
            }
            // 非法编号（-1）：什么都不做
        });
        ctx.get().setPacketHandled(true);
    }
}
