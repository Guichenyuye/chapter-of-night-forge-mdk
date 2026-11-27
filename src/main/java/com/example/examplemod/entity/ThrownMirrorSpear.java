package com.example.examplemod.entity;

import com.example.examplemod.enchantment.ModEnchantments;
import com.example.examplemod.ModEntities;
import com.example.examplemod.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import javax.annotation.Nullable;

/**
 * 【被投掷出去的镜光长枪】实体（类似原版三叉戟 ThrownTrident）。
 *
 * 机制说明：
 *   - 玩家长按右键松手后，手里这把长枪被"扔出去"变成这个实体；
 *     实体带着长枪的完整 ItemStack（附魔、耐久都在），飞出去打人。
 *   - 命中敌人：造成箭矢伤害（≈ 武器伤害 ×2 = 18），
 *     再额外造成 目标最大生命值 10% 的真实伤害（用 magic 伤害源，无视护甲）。
 *   - 落地/插在方块上后：玩家走过去碰到它就能捡回来（拿到手的还是原来那把，
 *     附魔耐久都不丢）；背包满则留在地上。
 *   - 创造模式投掷不消耗物品，实体回收时不返还（和原版三叉戟一致）。
 *
 * 基类 AbstractArrow 已经帮我们处理了：飞行轨迹、命中判定、插进方块、
 * 落地后的 pickup 拾取逻辑、离玩家太远的自动消失等，这里只需要填差异点。
 */
public class ThrownMirrorSpear extends AbstractArrow implements IEntityAdditionalSpawnData {

    /** 实体"身上"带着的那把长枪（含附魔/耐久），捡回时原样返还 */
    private ItemStack spearStack = new ItemStack(ModItems.MIRROR_SPEAR.get());

    /**
     * 是否已经命中过敌人（照抄原版三叉戟 ThrownTrident.dealtDamage）。
     * true 之后的下坠阶段不再参与命中判定，也不会再触发"命中自毁"。
     */
    private boolean dealtDamage;

    // ===== 【巨大化】附魔参数 =====
    /** 下标 = 附魔等级：投掷伤害倍率 1级+30% / 2级+60% / 3级+100% */
    public static final float[] COLOSSAL_DAMAGE_MULTIPLIER = {1.0F, 1.3F, 1.6F, 2.0F};
    /** 下标 = 附魔等级：投掷长枪实体大小 1级1.3 / 2级1.6 / 3级2.0（用户 2026-11-25 指定） */
    public static final float[] COLOSSAL_SIZE = {1.0F, 1.3F, 1.6F, 2.0F};

    /**
     * 读取身上长枪的【巨大化】附魔等级（0 = 没附）。
     * 客户端渲染器也用这个方法决定把枪画多大。
     */
    public int getColossalLevel() {
        return this.spearStack.getEnchantmentLevel(ModEnchantments.COLOSSAL.get());
    }

    /** 实体被注册/从存档读出来时走的构造函数（用户没用这个，但必须有） */
    public ThrownMirrorSpear(EntityType<? extends ThrownMirrorSpear> type, Level level) {
        super(type, level);
    }

    /**
     * 真正的投掷入口：MirrorSpearItem.releaseUsing 里调用。
     *
     * @param level   所在世界
     * @param shooter 谁扔的
     * @param stack   手里那把长枪（会拷贝一份带在实体身上）
     */
    public ThrownMirrorSpear(Level level, LivingEntity shooter, ItemStack stack) {
        super(ModEntities.THROWN_MIRROR_SPEAR.get(), shooter, level);
        this.spearStack = stack.copy();

        // 投掷伤害 = 武器伤害 9 × 2 = 18（用户 2026-11-25 指定）。
        // 注意：原版箭矢实体的命中伤害公式是"命中时弹速 × baseDamage"，
        // 出手弹速 2.5 → baseDamage 设 18 / 2.5 = 7.2，近距离命中约等于 18；
        // 飞得越远弹速衰减越多，伤害也会略低于 18（和原版三叉戟同理）。
        // 【巨大化】附魔：1级 +30% / 2级 +60% / 3级 +100%，等比放大 baseDamage。
        this.setBaseDamage(7.2D * COLOSSAL_DAMAGE_MULTIPLIER[getColossalLevel()]);
        // pickup 不用手动设：父类构造函数里 setOwner(shooter) 时，
        // 原版会自动按"创造=CREATIVE_ONLY / 生存=ALLOWED"设置好。
    }

    /** 被玩家捡起时返还的物品：就是扔出去的那把（附魔/耐久都保留） */
    @Override
    protected ItemStack getPickupItem() {
        return this.spearStack.copy();
    }

    /** 给客户端渲染器用：读取实体身上带的那把长枪（渲染真 3D 模型需要它的 NBT） */
    public ItemStack getSpearStack() {
        return this.spearStack;
    }

    /**
     * 命中判定前的过滤：已经命中过一次（dealtDamage）就不再找新的目标，
     * 这样命中敌人弹开后的下坠阶段不会半路"再戳中"同一个或路过的人。
     * （照抄原版三叉戟 findHitEntity）
     */
    @Override
    @Nullable
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return this.dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    /**
     * 命中生物：整体重写（照抄原版三叉戟 ThrownTrident.onHitEntity）。
     *
     * 【为什么要重写】原版箭矢 AbstractArrow.onHitEntity 结算完伤害后会
     * 直接 discard() 把自己销毁（箭射中怪就没了）；三叉戟不走这套，
     * 而是自己算伤害、把 dealtDamage 置 true，然后以 (-0.01,-0.1,-0.01)
     * 的微小速度"弹开"——之后靠重力自然下坠，插到方块上变成可拾取状态，
     * 玩家走过去就能把枪捡回来。
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        // 伤害公式与原箭矢一致：命中瞬间弹速 × baseDamage（出手约 18 点，巨大化已含在 baseDamage 里）
        float speed = (float) this.getDeltaMovement().length();
        int damage = Mth.ceil(Mth.clamp((double) speed * this.getBaseDamage(), 0.0D, (double) Integer.MAX_VALUE));
        Entity owner = this.getOwner();
        // 用三叉戟专属伤害源（带有 thrown 标记，附魔触发判定也更标准）
        DamageSource damageSource = this.damageSources().trident(this, owner == null ? this : owner);
        this.dealtDamage = true;

        if (target.hurt(damageSource, damage)) {
            if (target instanceof LivingEntity livingTarget) {
                Entity ownerEntity = this.getOwner();
                if (ownerEntity instanceof LivingEntity livingOwner) {
                    // 触发两边的附魔效果（荆棘/掠夺等标准附魔钩子）
                    EnchantmentHelper.doPostHurtEffects(livingTarget, livingOwner);
                    EnchantmentHelper.doPostDamageEffects(livingOwner, livingTarget);
                }
                // 原有追加效果：目标最大生命值 10% 的真实伤害
                this.doPostHurtEffects(livingTarget);
            }
        }

        // 三叉戟式弹开：不清空实体，让枪自然下坠 → 落地插住 → 等玩家来捡
        this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    /**
     * 命中生物后的追加效果：额外造成 目标最大生命值 10% 的伤害。
     * 用 magic（魔法）伤害源——原版魔法伤害不经过护甲减伤，满足"无视护甲"。
     */
    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        if (!this.level().isClientSide && target.isAlive()) {
            float trueDamage = target.getMaxHealth() * 0.10F;
            target.hurt(this.damageSources().magic(), trueDamage);
        }
    }

    // ===== 命中后的快速落地（2026-11-26 用户反馈：命中敌人后落地太慢）=====

    /**
     * 每帧逻辑：命中过目标（dealtDamage）且还没插进方块时，额外施加下坠
     * 加速度并收掉水平速度——否则基类给箭矢的空气阻力(0.99/帧)太温柔，
     * 枪会飘在半空好几秒才落地。0.3/帧的额外重力让它约半秒内就能扎进地面。
     */
    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.dealtDamage && !this.inGround && !this.isNoPhysics()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.8D, motion.y - 0.3D, motion.z * 0.8D);
        }
    }

    /** 是否已经插在方块上（给空梦帽的 F 键瞬移技能判断"落在地上的长枪"用） */
    public boolean isLanded() {
        return this.inGround;
    }

    // ===== 存档持久化：不存的话存档重载后实体会"退化"成一把全新的长枪 =====

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("SpearItem", this.spearStack.save(new CompoundTag()));
        tag.putBoolean("DealtDamage", this.dealtDamage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SpearItem")) {
            ItemStack saved = ItemStack.of(tag.getCompound("SpearItem"));
            if (!saved.isEmpty()) {
                this.spearStack = saved;
            }
        }
        this.dealtDamage = tag.getBoolean("DealtDamage");
    }

    // ===== 出生数据同步（IEntityAdditionalSpawnData）=====
    //
    // 【为什么要这个】实体生成时服务器只发一个"出生包"给客户端，包里只有
    // 实体类型/位置/朝向，没有我们的 spearStack——客户端那边的长枪是
    // 两参构造函数里新建的"空白枪"（没附魔），导致客户端渲染时读
    // 巨大化等级永远是 0，扔出去的枪不放大。
    //
    // 【Forge 1.19.3+ 的坑】实现 IEntityAdditionalSpawnData 还不够——原版
    // ClientboundAddEntityPacket 根本不读这个接口，必须再重写 getAddEntityPacket()
    // 让出生包走 Forge 自己的 PlayMessages.SpawnEntity 通道（它会带上
    // writeSpawnData 写的数据，客户端在 readSpawnData 里还原），
    // 否则数据永远发不出去。
    // （只影响客户端显示；服务器端的伤害判定一直用的是真实那把枪，没问题。）

    /** 出生包走 Forge 通道：这样才能把长枪 ItemStack（含巨大化附魔）同步给客户端 */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeItem(this.spearStack);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        ItemStack synced = buffer.readItem();
        if (!synced.isEmpty()) {
            this.spearStack = synced;
        }
    }
}
