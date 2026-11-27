package com.example.examplemod.item.weapons;

import com.example.examplemod.ExampleMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * 【镜光长枪 · 附魔守门员】（2026-11-26 用户指定：不许给长枪附三叉戟的附魔）。
 *
 * 【为什么需要这个】正常途径其实附不上：
 *   - 附魔台 / /enchant 命令：走 EnchantmentCategory 校验，
 *     忠诚/穿刺/引雷/激流的类别是 TRIDENT，只认原版 TridentItem，长枪被拒；
 *   - 生存模式铁砧+附魔书：同样走 canEnchant 校验，无效附魔会被跳过。
 * 【唯一的洞】创造模式的铁砧——原版 AnvilMenu 里写着
 *   "玩家是创造模式 → 跳过类别校验"（instabuild 直接 flag=true），
 *   所以创造模式拿忠诚附魔书就能硬合到长枪上。
 *
 * 解法：监听 AnvilUpdateEvent，左边是镜光长枪 + 右边是附魔书时，
 * 自己计算合成结果——把书里"正常途径附不到长枪上的"附魔（canEnchant
 * 不通过且不是诅咒）剔除掉，剩下的照常合上去（含升级规则：
 * 同附魔同级 = 等级+1，不同级 = 取更高），并自定 XP 消耗。
 * 这样创造/生存模式行为一致，也符合"有效附魔正常附"的原版直觉。
 *
 * 【细节】一本书上同时有锋利 III + 忠诚 I → 锋利 III 照常附上，忠诚被剔除；
 * 一本全是无效附魔的书 → 结果格为空，不给合。
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class MirrorSpearEnchantGuard {

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        // 只管"长枪 + 附魔书"这种组合
        if (!(left.getItem() instanceof MirrorSpearItem)) {
            return;
        }
        if (!right.is(Items.ENCHANTED_BOOK)) {
            return;
        }

        Map<Enchantment, Integer> bookEnchants =
                EnchantmentHelper.getEnchantments(right);
        Map<Enchantment, Integer> existing =
                EnchantmentHelper.getEnchantments(left);

        Map<Enchantment, Integer> compatible = new HashMap<>();
        for (Map.Entry<Enchantment, Integer> entry : bookEnchants.entrySet()) {
            Enchantment enchantment = entry.getKey();
            if (enchantment == null) {
                continue;
            }
            // canEnchant 不通过 = 正常途径附不上的（如三叉戟专属四件套）→ 剔除
            // isCurse 放行：侵蚀诅咒类别本来就是 BREAKABLE（全物品可附），这里是双保险
            if (!enchantment.canEnchant(left) && !enchantment.isCurse()) {
                continue;
            }

            int bookLevel = Math.min(entry.getValue(), enchantment.getMaxLevel());
            int merged;
            if (existing.containsKey(enchantment)) {
                int current = existing.get(enchantment);
                // 同级 → 升一级（封顶最大等级）；不同级 → 取更高
                merged = (current == bookLevel)
                        ? Math.min(current + 1, enchantment.getMaxLevel())
                        : Math.max(current, bookLevel);
            } else {
                merged = bookLevel;
            }
            compatible.put(enchantment, merged);
        }

        // 书上没有任何"能合法附到长枪上"的附魔 → 整次合成取消
        if (compatible.isEmpty()) {
            event.setCanceled(true);
            return;
        }

        ItemStack result = left.copy();
        EnchantmentHelper.setEnchantments(compatible, result);

        // 保留改名（如果玩家在铁砧里顺手改了名）
        if (event.getName() != null && !event.getName().isEmpty()) {
            result.setHoverName(Component.literal(event.getName()));
        }

        // XP 消耗：1 基础 + 每级 1（近似原版）
        int cost = 1;
        for (Integer level : compatible.values()) {
            cost += level;
        }

        event.setOutput(result);
        event.setCost(cost);
    }
}
