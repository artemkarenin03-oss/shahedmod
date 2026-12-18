package com.shahedmod.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.BiConsumer;

/** Меч с особым эффектом при ударе. */
public class PvpWeapon extends SwordItem {
    private final BiConsumer<LivingEntity, LivingEntity> onHit;

    public PvpWeapon(Tier tier, int damage, float speed, BiConsumer<LivingEntity, LivingEntity> onHit) {
        super(tier, new Item.Properties().attributes(SwordItem.createAttributes(tier, damage, speed)));
        this.onHit = onHit;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            onHit.accept(target, attacker);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Откидывает цель от атакующего. */
    public static void knock(LivingEntity target, LivingEntity attacker, double strength) {
        float rad = attacker.getYRot() * ((float) Math.PI / 180F);
        target.knockback(strength, Mth.sin(rad), -Mth.cos(rad));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
