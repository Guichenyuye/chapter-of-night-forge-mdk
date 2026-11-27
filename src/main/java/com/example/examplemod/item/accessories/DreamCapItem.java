package com.example.examplemod.item.accessories;

import com.example.examplemod.item.SkillTooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.Nullable;

/**
 * 【空梦帽】头饰（注册名 dream_cap，2026-11-26 新增，同日从盔甲改为 Curios 头饰）。
 *
 * 【改动记录】原来是 ArmorItem（头盔槽），接入 Curios API 后改为普通
 * 头饰物品——装备进 Curios 的 head（头饰）栏，不再占用原版盔甲槽。
 * 2026-11-26 属性改版：护甲4/韧性3/击退抗性1.1 取消，改为佩戴攻击力
 * +20%（CuriosCompat 里实现）；与镜光长枪的连携机制（力量 II）已移除。
 *
 * 效果（DreamCapEffects 实现）：佩戴永久夜视；
 * 主动技能"镜中影"（主手为空瞬移到落地长枪，客户端 SkillKeyHandler 触发）。
 *
 * 头顶 3D 渲染由 DreamCapLayer 负责（检测头饰栏里的空梦帽）。
 */
public class DreamCapItem extends Item {

    public DreamCapItem(Properties properties) {
        super(properties);
    }

    /**
     * 物品悬浮提示：平时一行"按住 Alt 查看详细效果"，
     * 按住 Alt 展开主动/被动技能说明（2026-11-26 用户指定）。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltips, TooltipFlag flag) {
        SkillTooltip.appendSkillTooltip(tooltips,
                SkillTooltip.active("镜中影：主手为空时，瞬移到落地的镜光长枪旁"),
                SkillTooltip.passive("佩戴时获得夜视效果"),
                SkillTooltip.passive("佩戴时攻击力 +20%")
        );
    }
}
