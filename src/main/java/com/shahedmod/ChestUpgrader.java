package com.shahedmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Апгрейдер в любом сундуке/бочке.
 * Shift + ПКМ по сундуку с предметом в руке: 1 предмет уходит в апгрейдер,
 * а результат (один предмет или сразу несколько) падает в сундук.
 */
public class ChestUpgrader {

    /** Уровни предметов: от мусора до редкостей. */
    private static final List<List<Item>> TIERS = List.of(
            List.of(Items.DIRT, Items.COBBLESTONE, Items.GRAVEL, Items.ROTTEN_FLESH, Items.STICK, Items.WHEAT_SEEDS),
            List.of(Items.COAL, Items.COPPER_INGOT, Items.LEATHER, Items.STRING, Items.BONE, Items.FLINT),
            List.of(Items.IRON_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.GOLD_NUGGET, Items.GUNPOWDER),
            List.of(Items.GOLD_INGOT, Items.QUARTZ, Items.AMETHYST_SHARD, Items.SLIME_BALL, Items.GLOWSTONE_DUST),
            List.of(Items.DIAMOND, Items.EMERALD, Items.ENDER_PEARL, Items.BLAZE_ROD),
            List.of(Items.NETHERITE_SCRAP, Items.GOLDEN_APPLE, Items.ECHO_SHARD)
    );

    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public static int tierOf(Item item) {
        for (int i = 0; i < TIERS.size(); i++) {
            if (TIERS.get(i).contains(item)) return i;
        }
        return -1;
    }

    public static boolean accepts(ItemStack stack) {
        return tierOf(stack.getItem()) >= 0;
    }

    private static Item pick(int tier, RandomSource r) {
        List<Item> l = TIERS.get(Mth.clamp(tier, 0, TIERS.size() - 1));
        return l.get(r.nextInt(l.size()));
    }

    private static Container containerAt(ServerLevel level, BlockPos pos, BlockState st) {
        if (st.getBlock() instanceof ChestBlock cb) {
            return ChestBlock.getContainer(cb, st, level, pos, true);
        }
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Container c ? c : null;
    }

    public static void use(ServerLevel level, Player player, BlockPos pos, BlockState st, ItemStack held) {
        long now = level.getGameTime();
        Long last = COOLDOWN.get(player.getUUID());
        if (last != null && now - last < 10) return;
        COOLDOWN.put(player.getUUID(), now);

        Container box = containerAt(level, pos, st);
        if (box == null) return;

        Item item = held.getItem();
        int tier = tierOf(item);
        Component inName = held.getHoverName();
        if (!player.getAbilities().instabuild) held.shrink(1);

        RandomSource r = level.random;
        List<ItemStack> out = new ArrayList<>();
        String key;
        Object[] args;
        boolean good = true;

        int roll = r.nextInt(100);
        if (roll < 15) {
            // 15%: буксует, предмет возвращается
            out.add(new ItemStack(item));
            key = "message.shahedmod.upg_stall";
            args = new Object[]{inName};
            good = false;
        } else if (roll < 45) {
            // 30%: апгрейд 1 -> 1 на уровень выше
            ItemStack res = new ItemStack(pick(tier + 1, r));
            out.add(res);
            key = "message.shahedmod.upg_up";
            args = new Object[]{inName, res.getHoverName()};
        } else if (roll < 70) {
            // 25%: оптом, 1 -> несколько разных предметов уровнем ниже
            int kinds = 2 + r.nextInt(3);
            for (int i = 0; i < kinds; i++) {
                out.add(new ItemStack(pick(tier - 1, r), 1 + r.nextInt(3)));
            }
            key = "message.shahedmod.upg_bulk";
            args = new Object[]{inName, kinds};
        } else if (roll < 80) {
            // 10%: джекпот, сразу через уровень
            ItemStack res = new ItemStack(pick(tier + 2, r));
            out.add(res);
            key = "message.shahedmod.upg_jackpot";
            args = new Object[]{inName, res.getHoverName()};
        } else {
            // 20%: брак
            ItemStack res = new ItemStack(r.nextBoolean() ? Items.DIRT : Items.ROTTEN_FLESH);
            out.add(res);
            key = "message.shahedmod.upg_junk";
            args = new Object[]{inName, res.getHoverName()};
            good = false;
        }

        for (ItemStack s : out) {
            ItemStack rest = HopperBlockEntity.addItem(null, box, s, null);
            if (!rest.isEmpty()) {
                Block.popResource(level, pos.above(), rest);
            }
        }

        level.sendParticles(good ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE,
                pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
        level.playSound(null, pos, good ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO,
                SoundSource.BLOCKS, 0.7F, 1.0F);
        player.displayClientMessage(Component.translatable(key, args), true);
    }
}
