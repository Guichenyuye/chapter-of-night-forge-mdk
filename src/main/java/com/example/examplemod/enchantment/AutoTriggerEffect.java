package com.example.examplemod.enchantment;
import com.example.examplemod.ExampleMod;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 【自动扳机】附魔的效果实现（弓专用）。
 *
 * 原版弓的机制是"按住右键蓄力 → 松手射一发"。自动扳机要反过来做：
 *   - 按住右键拉弓期间，由本类在 tick 里"主动连射"，不用松手就一直射；
 *   - 射速按"逐发加速表"变化（2026-11-25 用户指定的数值，含义 = 在满弓基准速度上的增量）：
 *       基准：第 1 箭 = 满弓拉满的速度（100%），按下右键立即射出；
 *       1 级增量：16% → 32% → 48% → 64% → 80%（第 6 箭达到 100%+80% = 180%，之后恒定）
 *       2 级增量：27% → 54% → 71% → 98% → 135%（第 6 箭达到 235%，之后恒定）
 *       3 级增量：40% → 80% → 120% → 160% → 200%（第 6 箭达到 300%，之后恒定）
 *     第 1 箭射出后到第 2 箭之间用"基准+第 1 档增量"的射速，依次类推，超出表长停在最后一档。
 *   - 用 ArrowLooseEvent 拦掉原版"松手那一发"，避免松手时多射一发。
 *
 * 因为禁止和"无限"共存（见 ModEnchantments），所以每射一发都会正常消耗一支箭。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class AutoTriggerEffect {

    // ===== 射速参数（可直接改这几个数字调整手感）=====
    // 每级的逐发"增量表"（单位：%），以"满弓拉满的射速 = 100%"为基准，不是从零开始！
    // 行 = 等级（下标 0 是 1 级），列 = 加速档位。
    // 第 1 箭 = 基准 100%（按下立即射出，无增量）；
    // 第 2 箭的间隔 = 基准 + 第 1 档增量，第 3 箭 = 基准 + 第 2 档……
    // 第 6 箭吃满最后一档（= 射满速度），之后一直保持。
    private static final int[][] SPEED_BONUS_PCT = {
            {16, 32, 48, 64, 80},     // 1 级：第 6 箭达到 180%
            {27, 54, 71, 98, 135},    // 2 级：第 6 箭达到 235%
            {40, 80, 120, 160, 200}   // 3 级：第 6 箭达到 300%
    };
    // 每发箭的固定力度（1.0=满蓄力）。射出的箭按满蓄力的力度/伤害计算，
    // 但不加暴击标记——只吃满蓄力的伤害，不触发暴击。
    private static final float ARROW_FORCE = 1.0F;

    /** 记录每个玩家"本次按住"的连射状态 */
    private static class FireState {
        int shotsFired = 0; // 本次按住已经射了几发
        // 从 0 开始计时：第 1 箭要等 intervalFor 返回的"满弓时间 20 tick"才射出。
        // 这样点射和长按的第一箭成本一样（都要拉满 1 秒），点射不再有 instant 优势。
        // 【教训】之前设成 Integer.MAX_VALUE，tick 里 ++ 溢出变负数，导致一箭不射。
        int ticksSinceLast = 0;
    }

    // 玩家 UUID -> 连射状态（只在服务端用到，单机足够）
    private static final Map<UUID, FireState> STATES = new HashMap<>();

    /**
     * 当前射速间隔（tick）。
     * 换算公式：间隔 = round(2000 / 射速百分比)，因为 20 tick = 100%，2000/100 = 20。
     * 射速百分比 = 100%（满弓基准）+ 增量表当前档，第 6 箭起用最后一档封顶。
     * 各级实际间隔：
     *   1 级：第1箭立即 → 116%→17、132%→15、148%→14、164%→12、180%→11（封顶 11 tick/发）
     *   2 级：127%→16、154%→13、171%→12、198%→10、235%→9（封顶 9 tick/发）
     *   3 级：140%→14、180%→11、220%→9、260%→8、300%→7（封顶 7 tick/发）
     *
     * @param level      自动扳机等级（1~3）
     * @param shotsFired 本次按住已射出的箭数（0 = 下一箭是第 1 箭，按基准 100%）
     */
    private static int intervalFor(int level, int shotsFired) {
        // 防越界：等级夹在 1~表行数之间
        int row = Math.min(Math.max(level, 1), SPEED_BONUS_PCT.length) - 1;
        int[] table = SPEED_BONUS_PCT[row];

        // 第 1 箭无增量（基准 100%）；第 k 箭（k>=2）= 基准 + 第 (k-2) 档增量，
        // 超出表长停在最后一档
        int speedPct = 100;
        if (shotsFired > 0) {
            int idx = Math.min(shotsFired - 1, table.length - 1);
            speedPct += table[idx];
        }
        return Math.max(1, (int) Math.round(2000.0 / speedPct));
    }

    /**
     * 每 tick 检查：玩家是不是正拿着"自动扳机"的弓在拉弓。
     * 是的话按当前射速主动发射；松手/换物品就清除状态（下次拉弓从基准速度重新开始）。
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在 END 阶段、服务端处理
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;
        UUID uuid = player.getUUID();

        // 判断"正在拉弓"：isUsingItem 且使用中的物品是弓，且带自动扳机附魔
        if (!player.isUsingItem()) {
            STATES.remove(uuid);
            return;
        }
        ItemStack using = player.getUseItem();
        if (!(using.getItem() instanceof BowItem)) {
            STATES.remove(uuid);
            return;
        }
        if (using.getEnchantmentLevel(ModEnchantments.AUTO_TRIGGER.get()) <= 0) {
            STATES.remove(uuid);
            return;
        }

        // 取出或新建该玩家的连射状态
        FireState state = STATES.computeIfAbsent(uuid, k -> new FireState());

        // 读出自动扳机等级（1~3），射速曲线按等级整除
        int level = using.getEnchantmentLevel(ModEnchantments.AUTO_TRIGGER.get());
        if (level <= 0) {
            STATES.remove(uuid);
            return;
        }

        // 计时：到点了就射一发
        state.ticksSinceLast++;
        if (state.ticksSinceLast >= intervalFor(level, state.shotsFired)) {
            boolean fired = fireArrow(player, using);
            state.ticksSinceLast = 0;
            if (fired) {
                state.shotsFired++; // 只有真的射出去了才算一发（没箭时不加速）
            }
        }
    }

    /**
     * 主动发射一支箭（复制自原版 BowItem.releaseUsing 的核心流程）。
     * 返回 true 表示成功射出，false 表示没箭可射。
     */
    private static boolean fireArrow(Player player, ItemStack bow) {
        Level level = player.level();

        // 找玩家背包里的箭；创造模式没有箭也能射
        ItemStack ammo = player.getProjectile(bow);
        boolean creative = player.getAbilities().instabuild;
        if (ammo.isEmpty() && !creative) {
            return false; // 没箭，射不了
        }

        // 生成箭实体：用箭本身的类型（普通箭/光灵箭/药箭），没有就用普通箭
        ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem ? (ArrowItem) ammo.getItem() : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = arrowItem.createArrow(level, ammo, player);

        // 沿玩家视线方向射出，力度固定为满蓄力（速度、伤害都按满蓄力算）
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, ARROW_FORCE * 3.0F, 1.0F);

        // 不调用 setCritArrow(true)：箭是满蓄力的伤害，但不暴击、没有暴击粒子。
        // （箭默认就不是暴击箭，所以这里不做任何处理即可。）

        // 把弓上的其他附魔加成也带上（力量 / 冲击 / 火焰），保持"通用附魔"该有的效果
        int power = bow.getEnchantmentLevel(Enchantments.POWER_ARROWS);
        if (power > 0) {
            arrow.setBaseDamage(arrow.getBaseDamage() + power * 0.5D + 0.5D);
        }
        int punch = bow.getEnchantmentLevel(Enchantments.PUNCH_ARROWS);
        if (punch > 0) {
            arrow.setKnockback(punch);
        }
        if (bow.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0) {
            arrow.setSecondsOnFire(100);
        }

        // 扣 1 点弓的耐久；创造模式/无限箭时把箭设为不可拾取
        bow.hurtAndBreak(1, player, (stack) -> stack.broadcastBreakEvent(player.getUsedItemHand()));
        if (creative) {
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        }

        level.addFreshEntity(arrow);

        // 射箭音效
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + ARROW_FORCE * 0.5F);

        // 生存模式消耗一支箭（因为不能附无限，所以正常都要扣箭）
        if (!creative) {
            ammo.shrink(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        return true;
    }

    /**
     * 拦住原版"松手射一发"。
     * 如果本次按住期间 tick 已经替玩家射过了，就取消原版这一发，避免多射；
     * 如果一次都没射过（比如极快点一下右键，tick 还没跑到），就放行原版那一发，
     * 保证"点一下至少射一发"。
     */
    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (event.getBow().getEnchantmentLevel(ModEnchantments.AUTO_TRIGGER.get()) <= 0) {
            return; // 不是自动扳机弓，不管
        }
        FireState state = STATES.get(event.getEntity().getUUID());
        if (state != null && state.shotsFired > 0) {
            event.setCanceled(true); // tick 已经射过了，取消原版那发
        }
        // 松手即结束本次连射，清除状态（下次拉弓重新从基准速度开始）
        STATES.remove(event.getEntity().getUUID());
    }
}
