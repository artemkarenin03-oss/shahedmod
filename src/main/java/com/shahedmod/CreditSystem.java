package com.shahedmod;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Кредиты: /credit take <сумма>, /credit pay, /credit status.
 * Валюта: изумруды. Вернуть надо в 1.5 раза больше за 1 игровые сутки (20 минут).
 * Не вернул, значит приезжают спортики.
 */
public class CreditSystem {

    public static final int DUE_TICKS = 24000;
    private static final int WAVE_INTERVAL = 1200; // раз в минуту

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("credit")
                .then(Commands.literal("take")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 32))
                                .executes(ctx -> take(ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("pay")
                        .executes(ctx -> pay(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource().getPlayerOrException()))));
    }

    private static int take(ServerPlayer p, int amount) {
        MinecraftServer server = p.getServer();
        Credits c = Credits.get(server);
        if (c.at(p.getUUID()) != null) {
            p.sendSystemMessage(Component.translatable("credit.already"));
            return 0;
        }
        int debt = (int) Math.ceil(amount * 1.5);
        Credits.Debt d = new Credits.Debt();
        d.amount = debt;
        d.due = server.overworld().getGameTime() + DUE_TICKS;
        c.put(p.getUUID(), d);

        ItemStack st = new ItemStack(Items.EMERALD, amount);
        if (!p.getInventory().add(st)) {
            p.drop(st, false);
        }
        p.sendSystemMessage(Component.translatable("credit.taken", amount, debt, DUE_TICKS / 1200));
        return Command.SINGLE_SUCCESS;
    }

    private static int pay(ServerPlayer p) {
        Credits c = Credits.get(p.getServer());
        Credits.Debt d = c.at(p.getUUID());
        if (d == null) {
            p.sendSystemMessage(Component.translatable("credit.none"));
            return 0;
        }
        int pay = Math.min(countEmeralds(p), d.amount);
        if (pay <= 0) {
            p.sendSystemMessage(Component.translatable("credit.no_emeralds"));
            return 0;
        }
        removeEmeralds(p, pay);
        d.amount -= pay;
        if (d.amount <= 0) {
            c.remove(p.getUUID());
            p.sendSystemMessage(Component.translatable("credit.paid_off"));
        } else {
            c.setDirty();
            p.sendSystemMessage(Component.translatable("credit.paid_part", pay, d.amount));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int status(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        Credits.Debt d = Credits.get(server).at(p.getUUID());
        if (d == null) {
            p.sendSystemMessage(Component.translatable("credit.none"));
            return Command.SINGLE_SUCCESS;
        }
        long left = d.due - server.overworld().getGameTime();
        if (left > 0) {
            p.sendSystemMessage(Component.translatable("credit.status_ok", d.amount, left / 1200 + 1));
        } else {
            p.sendSystemMessage(Component.translatable("credit.status_overdue", d.amount));
        }
        return Command.SINGLE_SUCCESS;
    }

    // ---------- Предметы ----------

    private static int countEmeralds(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(Items.EMERALD)) n += st.getCount();
        }
        return n;
    }

    private static void removeEmeralds(ServerPlayer p, int amount) {
        for (int i = 0; i < p.getInventory().getContainerSize() && amount > 0; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(Items.EMERALD)) {
                int take = Math.min(amount, st.getCount());
                st.shrink(take);
                amount -= take;
            }
        }
    }

    /**
     * Спортик ударил должника: забирает до 4 изумрудов в счёт долга.
     * Если изумрудов нет, изымает 1 случайный предмет. Возвращает отобранное.
     */
    public static List<ItemStack> collectFrom(ServerPlayer p) {
        List<ItemStack> loot = new ArrayList<>();
        Credits c = Credits.get(p.getServer());
        Credits.Debt d = c.at(p.getUUID());
        if (d == null) return loot;

        int take = Math.min(4, Math.min(countEmeralds(p), d.amount));
        if (take > 0) {
            removeEmeralds(p, take);
            loot.add(new ItemStack(Items.EMERALD, take));
            d.amount -= take;
        } else {
            int start = p.getRandom().nextInt(36);
            for (int k = 0; k < 36; k++) {
                int slot = (start + k) % 36;
                ItemStack st = p.getInventory().getItem(slot);
                if (!st.isEmpty()) {
                    loot.add(st.split(1));
                    d.amount = Math.max(0, d.amount - 1);
                    break;
                }
            }
        }

        if (d.amount <= 0) {
            c.remove(p.getUUID());
            p.sendSystemMessage(Component.translatable("credit.paid_off_forced"));
        } else {
            c.setDirty();
        }
        return loot;
    }

    public static boolean hasDebt(MinecraftServer server, UUID id) {
        return id != null && Credits.get(server).at(id) != null;
    }

    // ---------- Просрочка ----------

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long now = level.getGameTime();
        if (now % 100 != 0) return;

        MinecraftServer server = level.getServer();
        Credits c = Credits.get(server);
        if (c.all().isEmpty()) return;

        for (Map.Entry<UUID, Credits.Debt> en : new ArrayList<>(c.all().entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null || p.isSpectator()) continue;

            Credits.Debt d = en.getValue();
            long left = d.due - now;
            if (left > 0) {
                if (left < 1200 && !d.warned) {
                    d.warned = true;
                    c.setDirty();
                    p.sendSystemMessage(Component.translatable("credit.warning"));
                }
                continue;
            }

            if (now - d.lastWave < WAVE_INTERVAL) continue;

            ServerLevel pl = p.serverLevel();
            if (pl.getDifficulty() == Difficulty.PEACEFUL) continue;

            int alive = pl.getEntitiesOfClass(SportikEntity.class, p.getBoundingBox().inflate(64),
                    s -> p.getUUID().equals(s.getDebtor())).size();
            int n = Math.min(2 + d.waves, 6) - alive;
            d.lastWave = now;
            c.setDirty();
            if (n <= 0) continue;

            for (int i = 0; i < n; i++) {
                SportikEntity.spawnFor(pl, p);
            }
            d.waves++;
            p.sendSystemMessage(Component.translatable("credit.sportiks_arrived"));
        }
    }
}
