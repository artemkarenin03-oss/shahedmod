package com.shahedmod.items;

import com.shahedmod.ShahedEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Пульт «Мопед»: запускает шахед в ближайшего другого игрока (PvP). */
public class LauncherItem extends Item {

    public LauncherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) {
            return InteractionResultHolder.pass(stack);
        }

        Player victim = null;
        double best = 128.0 * 128.0;
        for (ServerPlayer p : sl.players()) {
            if (p == player || p.isSpectator() || p.isCreative()) continue;
            double d = p.distanceToSqr(player);
            if (d < best) {
                best = d;
                victim = p;
            }
        }

        if (victim == null) {
            player.displayClientMessage(Component.translatable("message.shahedmod.no_targets"), true);
            return InteractionResultHolder.fail(stack);
        }

        ShahedEntity.spawn(sl, player.blockPosition(), 2, 3, victim, player.getUUID());
        victim.displayClientMessage(Component.translatable("message.shahedmod.launched", player.getDisplayName()), true);
        sl.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 0.7F);

        player.getCooldowns().addCooldown(this, 400); // 20 секунд
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
