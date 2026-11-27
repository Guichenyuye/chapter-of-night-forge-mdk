package com.example.examplemod.item.weapons;

import com.example.examplemod.enchantment.ModEnchantments;
import com.example.examplemod.ModItems;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 【裂空刃 · 空间移动技能】（2026-11-26 新增）。
 *
 * 单独拆一个类的原因：与 SwiftFlashEffect / DreamCapEffects 同一套惯例——
 * 物品类保持干净，技能逻辑独立成 Effects 类（SkillKeyPacket 只调 Effects）。
 *
 * 两种模式（是否附有【空间切割】决定）：
 *   1. 基础【空间移动】：瞬移到准心所指位置（射线最远 30 格），CD 5 秒；
 *   2. 【空间切割】：不再传送，改为对 30 格内准心指向的第一个实体造成
 *      "双方相隔距离"等值的伤害；若直接杀死目标 → 技能刷新（不进冷却）。
 */
public class ShatteredBladeEffects {

    /** 切割结果：没目标 / 命中（进冷却）/ 击杀（刷新，不进冷却） */
    private enum StrikeResult { NO_TARGET, HIT, KILLED }

    /**
     * 【空间移动】服务端入口（技能键触发，见 SkillKeyPacket 分发）。
     * 返回 true = 技能成功执行（调用方决定是否上冷却）。
     */
    public static boolean spatialShift(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();

        // 服务端条件验证：主手必须是裂空刃
        if (!(stack.getItem() instanceof ShatteredBladeItem)) {
            return false;
        }
        // 冷却检查
        if (player.getCooldowns().isOnCooldown(ModItems.SHATTERED_BLADE.get())) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return false; // 只在服务端跑
        }

        // 【空间切割】>0 时技能变形：从"传送"改为"切割"
        int cutting = stack.getEnchantmentLevel(ModEnchantments.SPATIAL_CUTTING.get());

        if (cutting > 0) {
            StrikeResult result = spatialStrike(player, serverLevel);
            if (result == StrikeResult.NO_TARGET) {
                return false; // 没目标：不进冷却
            }
            // 扣 1 耐久
            stack.hurtAndBreak(1, player, (p) -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            if (result == StrikeResult.KILLED) {
                // 击杀刷新：跳过 addCooldown（之前先 remove 再 add 的顺序 bug 已修）
            } else {
                player.getCooldowns().addCooldown(ModItems.SHATTERED_BLADE.get(),
                        ShatteredBladeItem.SPATIAL_COOLDOWN_TICKS);
            }
            return true;
        }

        if (!spatialTeleport(player, serverLevel)) {
            return false;
        }
        stack.hurtAndBreak(1, player, (p) -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        player.getCooldowns().addCooldown(ModItems.SHATTERED_BLADE.get(),
                ShatteredBladeItem.SPATIAL_COOLDOWN_TICKS);
        return true;
    }

    /**
     * 基础模式【空间移动】：瞬移到准心所指的位置。
     * 射线 30 格：撞到方块 → 传到命中点往回缩 0.5 格的表面位置（防卡进方块里）；
     * 没撞到任何方块（望向天空）→ 传到 30 格外的空中端点。
     */
    private static boolean spatialTeleport(ServerPlayer player, ServerLevel serverLevel) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(ShatteredBladeItem.SPATIAL_RANGE));

        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        Vec3 target = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().subtract(look.normalize().scale(0.5D))
                : end;

        Vec3 from = player.position();

        // 出发点 + 落点：末影人传送音效 + 传送门粒子
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.teleportTo(serverLevel, target.x, target.y, target.z,
                player.getYRot(), player.getXRot());
        serverLevel.playSound(null, target.x, target.y, target.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);

        serverLevel.sendParticles(ParticleTypes.PORTAL,
                from.x, from.y + 1.0D, from.z, 20, 0.3D, 0.5D, 0.3D, 0.3D);
        serverLevel.sendParticles(ParticleTypes.PORTAL,
                target.x, target.y + 1.0D, target.z, 20, 0.3D, 0.5D, 0.3D, 0.3D);

        player.displayClientMessage(Component.literal(
                "§5空间移动 §7→ §8" + (int) Math.round(from.distanceTo(target)) + " 格"), true);
        return true;
    }

    /**
     * 【空间切割】形态：不再传送，改为对 30 格内准心指向的第一个实体
     * 造成"双方相隔距离"等值的伤害；若直接杀死目标 → 技能刷新（不进冷却）。
     */
    private static StrikeResult spatialStrike(ServerPlayer player, ServerLevel serverLevel) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(ShatteredBladeItem.SPATIAL_RANGE));

        // 方块遮挡：射线最远打到方块命中处，不允许隔墙切割
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().distanceTo(eye)
                : ShatteredBladeItem.SPATIAL_RANGE;

        // 沿准心射线找第一个实体（宽 1 格的搜索盒兜底）
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                serverLevel, player, eye, eye.add(look.scale(maxDist)),
                player.getBoundingBox().expandTowards(look.scale(ShatteredBladeItem.SPATIAL_RANGE)).inflate(1.0D),
                e -> e instanceof LivingEntity living && living.isAlive()
                        && e != player && !e.isSpectator() && e.canBeHitByProjectile());

        if (entityHit == null) {
            // 没目标：不进冷却，动作栏提示（不算失败，但没效果）
            player.displayClientMessage(Component.literal("§8空间切割：准心范围内没有目标"), true);
            return StrikeResult.NO_TARGET;
        }

        Entity target = entityHit.getEntity();
        // 伤害 = 双方相隔的距离（1 格 = 1 点伤害）
        double distance = player.position().distanceTo(target.position());
        target.hurt(player.damageSources().playerAttack(player), (float) distance);

        // 命中反馈：斩击音效 + 挥砍粒子打在目标身上
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.8F);
        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.6F);

        // 【击杀刷新】这一击直接杀死目标 → 外层不再加冷却（= 技能刷新）
        if (target instanceof LivingEntity living && living.isDeadOrDying()) {
            player.displayClientMessage(Component.literal("§5空间切割 §7→ §6目标被切割，技能已刷新"), true);
            return StrikeResult.KILLED;
        }
        return StrikeResult.HIT;
    }
}
