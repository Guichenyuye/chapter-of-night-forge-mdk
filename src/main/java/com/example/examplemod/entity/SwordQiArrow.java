package com.example.examplemod.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

/**
 * 【幽影之镰·剑气】专用箭实体（ShadowScytheItem.use 里生成）。
 *
 * 与普通箭的区别（用户 2026-11-25 指定）：
 *   - 无重力直线飞行（生成时调用 setNoGravity(true)，AbstractArrow.tick 里
 *     只有 isNoGravity()==false 才加下落速度，所以设了就是纯直线）；
 *   - 出手速度 3.0（原剑气 2.0 的 1.5 倍，速度在 ShadowScytheItem 里设置）；
 *   - 飞行最多 3 秒（60 tick）：无论有没有打中，时间一到直接消失。
 *
 * 隐形 / 伤害 8 / 不可拾取 这些属性仍由 ShadowScytheItem.use 设置。
 * 拖尾粒子识别（ShadowScytheEvents）按"伤害 8 + 隐形"判断，
 * 本类是 Arrow 的子类，getEntitiesOfClass(Arrow.class) 照样能遍历到它。
 */
public class SwordQiArrow extends Arrow {

    /** 最长飞行时间：60 tick = 3 秒 */
    public static final int MAX_FLIGHT_TICKS = 60;

    public SwordQiArrow(Level level, LivingEntity shooter) {
        super(level, shooter);
    }

    @Override
    public void tick() {
        super.tick();
        // 服务器端计时：存活超过 3 秒（含插在墙上卡住的情况）直接消失。
        // tickCount 是 Entity 的公开字段 = 这个实体已经存活了多少 tick。
        if (!this.level().isClientSide && this.tickCount >= MAX_FLIGHT_TICKS) {
            this.discard();
        }
    }
}
