package com.example.examplemod;
import com.example.examplemod.item.accessories.DreamCapItem;
import com.example.examplemod.item.accessories.GreenDemonNecklaceItem;
import com.example.examplemod.item.accessories.MidnightMirrorItem;
import com.example.examplemod.item.accessories.WithNightBadgeItem;
import com.example.examplemod.item.weapons.FlashBladeItem;
import com.example.examplemod.item.weapons.MirrorSpearItem;
import com.example.examplemod.item.weapons.ShatteredBladeItem;
import com.example.examplemod.item.weapons.ShadowScytheItem;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "chapter_of_night");

    // 4个锭
    public static final RegistryObject<Item> SHADOW_INGOT = ITEMS.register("shadow_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SAKURA_INGOT = ITEMS.register("sakura_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> JADE_INGOT = ITEMS.register("jade_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_INGOT = ITEMS.register("blood_ingot",
            () -> new Item(new Item.Properties()));

    // 🔥 这里就是你要的幽影之镰（材料使用咱们刚才写好的 SHADOW）
    public static final RegistryObject<Item> SHADOW_SCYTHE = ITEMS.register("shadow_scythe",
            () -> new ShadowScytheItem(ModTiers.SHADOW, 6, -2.6F,
                    new Item.Properties()
                            .rarity(Rarity.EPIC)       // 史诗品质（紫色名字）
                            .fireResistant()           // 不怕岩浆
            ));

    /**
     * 【镜光长枪】碧光锭锻造的武器（下界合金剑 + 荒野锻造模板 + 碧光锭 → 锻台升级）。
     * 数值（用户 2026-11-25 指定）：
     *   - 材料 tier = ModTiers.JADE，攻击力加成 5.0（比下界合金锭高 1），基础伤害 3
     *     → 面板总伤害 = 1(玩家基础) + 3 + 5 = 9（比下界合金剑的 8 高 1 点）；
     *   - 攻速 -2.2F：比剑(-2.4F → 1.6)快 0.2，即 1.8 次攻击/秒；
     *   - 耐久 1500（来自 JADE tier），修复材料碧光锭。
     */
    public static final RegistryObject<Item> MIRROR_SPEAR = ITEMS.register("mirror_spear",
            // 物品类 = MirrorSpearItem（SwordItem 子类）：剑的通用附魔都能附，
            // 三叉戟专属附魔附不了；自带蓄力冲锋（长按右键）和投掷（松开右键）机制。
            () -> new MirrorSpearItem(ModTiers.JADE, 3, -2.2F,
                    new Item.Properties()
                            .rarity(Rarity.EPIC)       // 史诗品质（紫色名字）
                            .fireResistant()           // 不怕岩浆
            ));

    /**
     * 【绿魔项链】饰品（2026-11-25 新增）。
     * 效果（GreenDemonNecklaceEffect 里实现）：放在快捷栏（物品栏 9 格）
     * 或副手时生效——速度 I + 急迫 I；放主背包 27 格里没效果。
     */
    public static final RegistryObject<Item> GREEN_DEMON_NECKLACE = ITEMS.register("green_demon_necklace",
            () -> new GreenDemonNecklaceItem(new Item.Properties()
                    .rarity(Rarity.EPIC)   // 史诗品质
                    .stacksTo(1)           // 饰品不可堆叠
            ));

    /**
     * 【星光之手】樱花锭锻造的武器（2026-11-26 新增）。
     * 锻台配方：尖塔锻造模板 + 下界合金剑 + 樱花锭。
     * 数值：面板 5 伤 = 1(基础) + (-1)(修正) + 5(樱花材料加成)；
     *       攻速 -3.0F → 1.0 次/秒（和斧子一样）。
     * 手持速度 II；右键创造飞行 5 秒 / CD 2 分钟（FlashBladeEffects）；
     * 专属附魔「瞬光」1~5 级攻速 +0.3~0.7。
     */
    public static final RegistryObject<Item> FLASH_BLADE = ITEMS.register("flash_blade",
            () -> new FlashBladeItem(ModTiers.SAKURA, 4, -3.0F,
                    new Item.Properties()
                            .rarity(Rarity.EPIC)
                            .fireResistant()
            ));

    /**
     * 【裂空刃】幽影锭 + 血红锭合成的太刀（2026-11-26 新增）。
     * 合成配方（3x3，见 data/chapter_of_night/recipes/shattered_blade.json）：
     *   空/幽影锭/空 + 空/血红锭/空 + 空/木棍/空。
     * 数值（用户 2026-11-26 指定）：
     *   - 面板 9 = 1(基础) + 3(修正) + 5(血红材料加成 BLOOD tier)；
     *   - 攻速 -1.8F → 2.2 次/秒（比剑的 1.6 快 0.6）；
     *   - 耐久 1500（BLOOD tier），修复材料血红锭。
     * 主动技能【空间移动】（技能键）：瞬移到准心所指位置（30 格），CD 5 秒；
     * 专属附魔【空间切割】（古城宝箱获取）使技能变为对准心实体造成距离等值伤害。
     */
    public static final RegistryObject<Item> SHATTERED_BLADE = ITEMS.register("shattered_blade",
            () -> new ShatteredBladeItem(ModTiers.BLOOD, 3, -1.8F,
                    new Item.Properties()
                            .rarity(Rarity.EPIC)
                            .fireResistant()
            ));

    /**
     * 【空梦帽】头盔（2026-11-26 新增）。
     * 护甲 4（下界合金头盔 3 + 1）、击退抗性 1.1（0.1 + 1）、韧性 3、耐久 407。
     * 佩戴永久夜视；手持镜光长枪时力量 II（DreamCapEffects）。
     * 头顶 3D 模型渲染见 client/DreamCapHeadRenderer。
     */
    public static final RegistryObject<Item> DREAM_CAP = ITEMS.register("dream_cap",
            () -> new DreamCapItem(new Item.Properties()
                    .rarity(Rarity.EPIC)
                    .fireResistant()
            ));

    /**
     * 【子夜徽章】护符饰品（2026-11-26 新增，Curios charm 护符栏）。
     * 效果见 MidnightMirrorEffects：攻击复制目标正面效果（5 秒）、
     * 负面附魔数 × 武器伤害追加伤害（1 秒 CD，长枪 ×1.5）。
     */
    public static final RegistryObject<Item> MIDNIGHT_MIRROR = ITEMS.register("midnight_mirror",
            () -> new MidnightMirrorItem(new Item.Properties()
                    .rarity(Rarity.EPIC)
                    .stacksTo(1)
            ));

    /**
     * 【与夜徽章】护符饰品（2026-11-26 新增，Curios charm 护符栏）。
     * 效果见 WithNightBadgeEffects：弹射物伤害 +50%、
     * 箭矢伤害回血 20%（3 秒 CD）。显示名"与夜徽章"。
     */
    public static final RegistryObject<Item> WITH_NIGHT_BADGE = ITEMS.register("with_night_badge",
            () -> new WithNightBadgeItem(new Item.Properties()
                    .rarity(Rarity.EPIC)
                    .stacksTo(1)
            ));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}