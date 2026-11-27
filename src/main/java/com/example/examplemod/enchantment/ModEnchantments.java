package com.example.examplemod.enchantment;
import com.example.examplemod.item.weapons.FlashBladeItem;
import com.example.examplemod.item.weapons.MirrorSpearItem;
import com.example.examplemod.item.weapons.ShatteredBladeItem;
import com.example.examplemod.item.weapons.ShadowScytheItem;
import com.example.examplemod.ExampleMod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 【血战】附魔的本体 + 注册。
 *
 * 效果（具体逻辑在 BloodBattleEffect.java 里实现）：
 *   1 级：额外造成 20% 伤害，每次攻击自扣 1 滴血
 *   2 级：额外造成 50% 伤害，每次攻击自扣 2 滴血
 *   3 级：额外造成 100% 伤害，每次攻击自扣 3 滴血
 *
 * 关于"能和锋利一起出现"：
 * 原版里锋利/亡灵杀手/节肢杀手互相排斥，是因为它们都 extends DamageEnchantment，
 * 而 DamageEnchantment.canApply() 里写了"同类伤害附魔只能存在一个"的判断。
 * 我们这个类直接 extends Enchantment（基类），不带那个排斥判断，
 * 所以锋利不会排斥它、它也不会排斥锋利，两者可以同时附在同一把剑上。
 */
public class ModEnchantments {

    // 附魔注册器：ForgeRegistries.ENCHANTMENTS 是原版的附魔注册表
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, ExampleMod.MODID);

    // 注册"血战"，注册名 blood_battle（对应语言文件里的 key）
    public static final RegistryObject<Enchantment> BLOOD_BATTLE =
            ENCHANTMENTS.register("blood_battle", BloodBattleEnchantment::new);

    // 注册"自动扳机"，注册名 auto_trigger（弓专用，效果在 AutoTriggerEffect.java）
    public static final RegistryObject<Enchantment> AUTO_TRIGGER =
            ENCHANTMENTS.register("auto_trigger", AutoTriggerEnchantment::new);

    // 注册"迅捷打击"，注册名 swift_strike（剑通用，效果在 SwiftStrikeEffect.java）
    public static final RegistryObject<Enchantment> SWIFT_STRIKE =
            ENCHANTMENTS.register("swift_strike", SwiftStrikeEnchantment::new);

    // 注册"精准"，注册名 precision（弓专用，效果在 PrecisionEffect.java）
    public static final RegistryObject<Enchantment> PRECISION =
            ENCHANTMENTS.register("precision", PrecisionEnchantment::new);

    // 注册"侵蚀诅咒"，注册名 erosion_curse（通用诅咒，效果在 ErosionCurseEffect.java）
    public static final RegistryObject<Enchantment> EROSION_CURSE =
            ENCHANTMENTS.register("erosion_curse", ErosionCurseEnchantment::new);

    // 注册"破风"，注册名 wind_breaker（弓通用，效果在 WindBreakerEffect.java）
    public static final RegistryObject<Enchantment> WIND_BREAKER =
            ENCHANTMENTS.register("wind_breaker", WindBreakerEnchantment::new);

    // 注册"踏风"，注册名 wind_tread（靴子通用，效果在 WindTreadEffect.java）
    public static final RegistryObject<Enchantment> WIND_TREAD =
            ENCHANTMENTS.register("wind_tread", WindTreadEnchantment::new);

    // 注册"巨大化"，注册名 colossal（镜光长枪专属，效果在 ThrownMirrorSpear/MirrorSpearRenderer 里读等级）
    public static final RegistryObject<Enchantment> COLOSSAL =
            ENCHANTMENTS.register("colossal", ColossalEnchantment::new);

    // 注册"深渊侵蚀"，注册名 abyssal_erosion（幽影之镰专属，效果直接在 ShadowScytheItem 里读等级）
    public static final RegistryObject<Enchantment> ABYSSAL_EROSION =
            ENCHANTMENTS.register("abyssal_erosion", AbyssalErosionEnchantment::new);

    // 注册"瞬光"，注册名 swift_flash（星光之手专属，攻速加成在 SwiftFlashEffect.java）
    public static final RegistryObject<Enchantment> SWIFT_FLASH =
            ENCHANTMENTS.register("swift_flash", SwiftFlashEnchantment::new);

    // 注册"空间切割"，注册名 spatial_cutting（裂空刃专属，效果在 ShatteredBladeItem.spatialShift 里读等级）
    public static final RegistryObject<Enchantment> SPATIAL_CUTTING =
            ENCHANTMENTS.register("spatial_cutting", SpatialCuttingEnchantment::new);

    /**
     * 【星光之手专属】附魔类别：只有 FlashBladeItem 能附。
     * 星光之手本体也是 SwordItem 子类，所以剑的通用附魔（锋利/血战等）都能附它。
     */
    public static final EnchantmentCategory FLASH_BLADE_CATEGORY =
            EnchantmentCategory.create("flash_blade", item -> item instanceof FlashBladeItem);

    /**
     * 【瞬光】附魔本体（星光之手专属，1~5 级）
     *
     * 效果（逻辑在 SwiftFlashEffect 里）：攻速每级 +0.3/0.4/0.5/0.6/0.7。
     */
    public static class SwiftFlashEnchantment extends Enchantment {

        public SwiftFlashEnchantment() {
            super(Rarity.UNCOMMON, FLASH_BLADE_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        @Override
        public int getMaxLevel() {
            return 5;
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        /** 附魔台消耗曲线：1 级 10~15 … 5 级 30~45 */
        @Override
        public int getMinCost(int level) {
            return 5 + level * 5;
        }

        @Override
        public int getMaxCost(int level) {
            return 10 + level * 5;
        }

        @Override
        public boolean isDiscoverable() {
            return true;
        }
    }

    /** 在 ExampleMod 构造函数里调用，把注册器挂到事件总线 */
    public static void register(IEventBus eventBus) {
        ENCHANTMENTS.register(eventBus);
    }

    /**
     * 血战附魔的具体定义类。
     * 这里只定义"它能干什么、最多几级、能附在什么上"，
     * 真正的伤害加成和扣血逻辑在 BloodBattleEffect 里用事件实现。
     */
    public static class BloodBattleEnchantment extends Enchantment {

        public BloodBattleEnchantment() {
            // Rarity.RARE = 稀有（附魔书权重较低，比较珍贵）
            // EnchantmentCategory.WEAPON = 能附在"武器"类物品上（剑就属于这一类）
            // EquipmentSlot.MAINHAND = 生效槽位是主手
            super(Rarity.RARE, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        /** 最高 3 级（题目要求一共三级） */
        @Override
        public int getMaxLevel() {
            return 3;
        }

        /** 最低 1 级 */
        @Override
        public int getMinLevel() {
            return 1;
        }

        /**
         * 是否允许通过附魔台直接刷出来：返回 true 表示可以。
         * 如果你想让它只能靠附魔书获得，可以改成 false。
         */
        @Override
        public boolean isDiscoverable() {
            return true;
        }

        /**
         * 是否允许和别的附魔共存。
         * 基类默认就是"和谁都能共存"（不排斥），我们保持默认即可，
         * 所以这里不重写 canApply —— 这样它天然能和锋利一起出现。
         */
    }

    /**
     * 【自动扳机】附魔本体（弓专用）
     *
     * 效果（在 AutoTriggerEffect.java 实现）：拉弓时自动把箭射出去，
     * 按住不放会持续连射，且射速逐渐加快。
     * 射速按等级划分：1 级 = 原有速度（最快 200%），
     * 2 级 = 1 级的两倍，3 级 = 1 级的三倍（任意时刻都成倍）。
     *
     * 共 1~3 级。
     */
    public static class AutoTriggerEnchantment extends Enchantment {

        public AutoTriggerEnchantment() {
            // Rarity.RARE = 稀有；EnchantmentCategory.BOW = 只能附在弓上；
            // 生效槽位 MAINHAND = 主手（弓通常拿在主手）
            super(Rarity.RARE, EnchantmentCategory.BOW, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        /** 最高 3 级（2026-11-25 从 1 级扩到 1~3 级） */
        @Override
        public int getMaxLevel() {
            return 3;
        }

        /**
         * 【关键点】和"无限"附魔互斥。
         * 原版判断两个附魔能否共存走的是 isCompatibleWith()，它内部会双向调用
         * checkCompatibility()（这个方法 final 的 isCompatibleWith 会替我们调用）。
         * 我们重写它：如果对方是"无限"(INFINITY_ARROWS)，就返回 false 表示不兼容，
         * 这样自动扳机就没法和无限附在同一把弓上（铁砧合并时会被拒绝）。
         */
        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (other == Enchantments.INFINITY_ARROWS) {
                return false; // 不和无限共存
            }
            return super.checkCompatibility(other);
        }
    }

    /**
     * 【迅捷打击】附魔本体（剑通用）
     *
     * 效果（在 SwiftStrikeEffect.java 实现）：每级 +0.1 攻击速度，
     * 1~4 级分别加 0.1 / 0.2 / 0.3 / 0.4 攻速。
     *
     * 和血战同理：直接继承基类 Enchantment，不带伤害附魔的互斥判断，
     * 所以能和锋利、血战等附魔同时出现在同一把剑上。
     */
    public static class SwiftStrikeEnchantment extends Enchantment {

        public SwiftStrikeEnchantment() {
            // Rarity.UNCOMMON = 普通（攻速是常规增益，权重比稀有的血战高一些）
            // EnchantmentCategory.WEAPON = 武器类（剑）
            // EquipmentSlot.MAINHAND = 主手生效
            super(Rarity.UNCOMMON, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        /** 最高 4 级 */
        @Override
        public int getMaxLevel() {
            return 4;
        }

        /** 最低 1 级 */
        @Override
        public int getMinLevel() {
            return 1;
        }

        @Override
        public boolean isDiscoverable() {
            return true; // 允许附魔台刷出
        }
    }

    /**
     * 【精准】附魔本体（弓专用）
     *
     * 效果（在 PrecisionEffect.java 实现）：射出的箭有 40% 概率触发额外伤害，
     * 按等级固定：1 级 +2 点，2 级 +4 点，3 级 +6 点。
     * （用固定额外值而非倍率，避免 1 级 ×1.0 变成毫无收益的白附魔。）
     *
     * 【和力量冲突】重写 checkCompatibility，遇到"力量"(POWER_ARROWS) 返回 false，
     * 这样精准和力量无法附在同一把弓上（铁砧合并会被拒绝）。
     */
    public static class PrecisionEnchantment extends Enchantment {

        public PrecisionEnchantment() {
            // Rarity.RARE = 稀有；category=BOW 只能附在弓上；slot=MAINHAND 主手生效
            super(Rarity.RARE, EnchantmentCategory.BOW, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        @Override
        public int getMaxLevel() {
            return 3;
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        @Override
        public boolean isDiscoverable() {
            return true;
        }

        /** 和"力量"互斥（机制和自动扳机挡无限一样） */
        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (other == Enchantments.POWER_ARROWS) {
                return false;
            }
            return super.checkCompatibility(other);
        }
    }

    /**
     * 【侵蚀诅咒】附魔本体（通用诅咒）
     *
     * 效果（在 ErosionCurseEffect.java 实现）：只要带此诅咒的物品处于
     * 穿戴状态或拿在主手/副手，每秒损失 5 点耐久。
     *
     * 【为什么是"诅咒"】重写 isCurse() 返回 true。诅咒附魔的特点是：
     *   - 可以和普通附魔共存，不占用正常附魔的互斥名额；
     *   - 一旦附上就很难去掉：砂轮的处理逻辑叫 removeNonCurses()，
     *     它会移除所有"非诅咒"附魔，却把诅咒保留下来——所以砂轮卸不掉诅咒。
     * 【为什么类别是 BREAKABLE】它能附在"所有可损耗耐久的物品"上——
     *   剑、工具、弓、盔甲等都能附，正好符合"穿戴或在手上就掉耐久"的需求。
     */
    public static class ErosionCurseEnchantment extends Enchantment {

        public ErosionCurseEnchantment() {
            // Rarity.RARE = 稀有；BREAKABLE = 所有可损耗耐久的物品；
            // slots 传全部 6 个槽位，保证头盔到副手任何位置都能触发效果
            super(Rarity.RARE, EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
        }

        @Override
        public int getMaxLevel() {
            return 1; // 诅咒只需 1 级
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        /** 标记为诅咒：不占用普通附魔名额，且砂轮移除不掉（砂轮只清非诅咒附魔） */
        @Override
        public boolean isCurse() {
            return true;
        }

        /**
         * 诅咒类附魔不应该出现在附魔台随机结果里（原版的诅咒也是这样），
         * 一般靠附魔书获得。返回 false。
         */
        @Override
        public boolean isDiscoverable() {
            return false;
        }
    }

    /**
     * 【破风】附魔本体（弓专用，只有 1 级）
     *
     * 效果（在 WindBreakerEffect.java 实现）：带此附魔的弓射出的箭
     * 不受重力影响（不再下坠，箭沿直线飞），但箭的伤害只有原本的 80%。
     *
     * 【没有排斥】不重写 checkCompatibility——基类默认"和谁都能共存"，
     * 所以它可以和力量/精准/自动扳机/无限等任何附魔同时出现在一把弓上。
     * 代价（-20% 伤害）已经写在效果里，不需要再用互斥来平衡。
     */
    public static class WindBreakerEnchantment extends Enchantment {

        public WindBreakerEnchantment() {
            // Rarity.VERY_RARE = 非常稀有（直线弹道是很强的收益，权重压低）；
            // category=BOW 只能附在弓上；slot=MAINHAND 主手生效
            super(Rarity.VERY_RARE, EnchantmentCategory.BOW, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        @Override
        public int getMaxLevel() {
            return 1;
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        @Override
        public boolean isDiscoverable() {
            return true;
        }
    }

    /**
     * 【踏风】附魔本体（靴子通用）
     *
     * 效果（在 WindTreadEffect.java 实现）：穿戴带此附魔的靴子时增加移动速度，
     * 1~5 级分别 +20% / +40% / +60% / +80% / +100% 移速。
     */
    public static class WindTreadEnchantment extends Enchantment {

        public WindTreadEnchantment() {
            // Rarity.COMMON = 常见（移速是常规增益，权重高）；
            // EnchantmentCategory.ARMOR_FEET = 只能附在靴子上；slot=FEET 脚部槽位生效
            super(Rarity.COMMON, EnchantmentCategory.ARMOR_FEET, new EquipmentSlot[]{EquipmentSlot.FEET});
        }

        /** 最高 5 级 */
        @Override
        public int getMaxLevel() {
            return 5;
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        @Override
        public boolean isDiscoverable() {
            return true;
        }
    }

    /**
     * 【镜光长枪专属】附魔类别。
     * 原版 EnchantmentCategory 是个枚举（SWORD/BOW/ARMOR_FEET...），没有"我们的枪"这一项；
     * Forge 给枚举打了补丁（IExtensibleEnum），提供 EnchantmentCategory.create() 在运行时
     * 动态添加一个新类别。判断条件写成"只有 MirrorSpearItem 才能附"——
     * 这样巨大化附魔只能出现在镜光长枪上，连幽影之镰都不行。
     *
     * 注意：长枪本体规划在"剑"类下（extends SwordItem），所以剑的通用附魔
     * （锋利/血战/迅捷打击等 WEAPON/SWORD 类别）都能附长枪；而原版三叉戟专属附魔
     * （激流/忠诚/引雷）的类别是 TRIDENT，只认 TridentItem，附不到长枪上——
     * 正符合"只能附剑的附魔，不能附三叉戟的附魔"的要求。
     */
    public static final EnchantmentCategory MIRROR_SPEAR_CATEGORY =
            EnchantmentCategory.create("mirror_spear", item -> item instanceof MirrorSpearItem);

    /**
     * 【幽影之镰专属】附魔类别（同 MIRROR_SPEAR_CATEGORY 的思路）：
     * 只有 ShadowScytheItem 能附——连镜光长枪都不行。
     */
    public static final EnchantmentCategory SHADOW_SCYTHE_CATEGORY =
            EnchantmentCategory.create("shadow_scythe", item -> item instanceof ShadowScytheItem);

    /**
     * 【裂空刃专属】附魔类别：只有 ShatteredBladeItem 能附。
     * 裂空刃本体也是 SwordItem 子类，剑的通用附魔（锋利/血战等）都能附它。
     */
    public static final EnchantmentCategory SHATTERED_BLADE_CATEGORY =
            EnchantmentCategory.create("shattered_blade", item -> item instanceof ShatteredBladeItem);

    /**
     * 【空间切割】附魔本体（裂空刃专属，只有 1 级）
     *
     * 效果（逻辑在 ShatteredBladeItem.spatialShift 里读等级）：
     * 主动技能"空间移动"变形——不再传送，改为对 30 格内准心指向的第一个实体
     * 造成"双方相隔距离"等值的伤害；若直接杀死目标则刷新技能。
     *
     * 【获取途径限制】（用户 2026-11-26 指定）：
     *   - isTreasureOnly()  = true  → 附魔台刷不出来；
     *   - isTradeable()     = false → 图书管理员不卖这本书；
     *   - isDiscoverable()  = false → 不参与原版通用战利品随机附魔；
     *   - 唯一来源：古城宝箱概率注入（见 SpatialCuttingLoot，15% 概率）。
     */
    public static class SpatialCuttingEnchantment extends Enchantment {

        public SpatialCuttingEnchantment() {
            // Rarity.VERY_RARE = 非常稀有（古城限定，稀有度拉满）；
            // SHATTERED_BLADE_CATEGORY = 只有裂空刃能附；主手生效
            super(Rarity.VERY_RARE, SHATTERED_BLADE_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        @Override
        public int getMaxLevel() {
            return 1;
        }

        @Override
        public int getMinLevel() {
            return 1;
        }

        /** 宝藏类附魔：附魔台不会出现 */
        @Override
        public boolean isTreasureOnly() {
            return true;
        }

        /** 图书管理员的交易库存里不会出现这本书 */
        @Override
        public boolean isTradeable() {
            return false;
        }

        /** 不参与原版通用战利品/钓鱼/附魔书随机生成（古城注入走独立通道，不受此影响） */
        @Override
        public boolean isDiscoverable() {
            return false;
        }
    }

    /**
     * 【深渊侵蚀】附魔本体（幽影之镰专属，1~3 级）
     *
     * 效果（逻辑直接写在 ShadowScytheItem.use 里读等级）：
     * 增强"右键射出的剑气"：
     *   伤害：1 级 +20% / 2 级 +50% / 3 级 +90%（基数 8）；
     *   速度：1 级 ×1.5 / 2 级 ×2.2 / 3 级 ×3.0（基数 3.0）。
     */
    public static class AbyssalErosionEnchantment extends Enchantment {

        public AbyssalErosionEnchantment() {
            // Rarity.RARE = 稀有；SHADOW_SCYTHE_CATEGORY = 只有幽影之镰能附；主手生效
            super(Rarity.RARE, SHADOW_SCYTHE_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        /** 最高 3 级 */
        @Override
        public int getMaxLevel() {
            return 3;
        }

        /** 最低 1 级 */
        @Override
        public int getMinLevel() {
            return 1;
        }

        /** 附魔台消耗曲线（同巨大化）：1 级 18~26、2 级 26~34、3 级 34~42 */
        @Override
        public int getMinCost(int level) {
            return 10 + level * 8;
        }

        @Override
        public int getMaxCost(int level) {
            return 18 + level * 8;
        }

        @Override
        public boolean isDiscoverable() {
            return true; // 附魔台可以刷出（也能做附魔书）
        }
    }

    /**
     * 【巨大化】附魔本体（镜光长枪专属，1~3 级）
     *
     * 效果（逻辑在 ThrownMirrorSpear 里读等级）：
     * 影响的是"投掷出去的长枪实体"：
     *   大小：1 级 ×1.1 / 2 级 ×1.3 / 3 级 ×1.5（渲染时按等级缩放）；
     *   投掷伤害：1 级 +30% / 2 级 +60% / 3 级 +100%（baseDamage 等比放大）。
     */
    public static class ColossalEnchantment extends Enchantment {

        public ColossalEnchantment() {
            // Rarity.RARE = 稀有；MIRROR_SPEAR_CATEGORY = 只有镜光长枪能附；主手生效
            super(Rarity.RARE, MIRROR_SPEAR_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }

        /** 最高 3 级 */
        @Override
        public int getMaxLevel() {
            return 3;
        }

        /** 最低 1 级 */
        @Override
        public int getMinLevel() {
            return 1;
        }

        /**
         * 附魔台消耗曲线：等级越高要的等级数越高。
         * 1 级 18~26、2 级 26~34、3 级 34~42（接近原版稀有附魔的曲线）。
         */
        @Override
        public int getMinCost(int level) {
            return 10 + level * 8;
        }

        @Override
        public int getMaxCost(int level) {
            return 18 + level * 8;
        }

        @Override
        public boolean isDiscoverable() {
            return true; // 附魔台可以刷出（也能做附魔书）
        }
    }
}
