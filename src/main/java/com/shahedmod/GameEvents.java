package com.shahedmod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class GameEvents {

    /** 1 бессонная ночь = 24000 тиков без сна (у ваниль-фантомов это 72000). */
    private static final int SLEEPLESS_TICKS = 24000;

    // ---------- Фантомы -> шахеды ----------

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent e) {
        if (e.getEntity().getType() == EntityType.PHANTOM) {
            e.setCanceled(true); // обычных фантомов больше нет
        }
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % 200 == 0 && level.dimension() == Level.OVERWORLD) {
            tickInsomnia(level);
        }
    }

    private void tickInsomnia(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOINSOMNIA)) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;

        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative()) continue;

            int since = p.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
            if (since < SLEEPLESS_TICKS) continue;

            BlockPos pos = p.blockPosition();
            if (pos.getY() < level.getSeaLevel() || !level.canSeeSky(pos)) continue;
            if (level.random.nextInt(3) != 0) continue;

            int near = level.getEntitiesOfClass(ShahedEntity.class, new AABB(pos).inflate(64)).size();
            if (near >= 4) continue;

            int count = 1 + level.random.nextInt(level.getDifficulty().getId() + 1);
            for (int i = 0; i < count; i++) {
                ShahedEntity.spawn(level, pos, 10, 18, p, null);
            }
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.5F);
            p.displayClientMessage(Component.translatable("message.shahedmod.alarm"), true);
        }
    }

    // ---------- Апгрейдер в любом сундуке ----------

    public static boolean isStorage(BlockState st) {
        return st.getBlock() instanceof ChestBlock || st.getBlock() instanceof BarrelBlock;
    }

    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (e.getHand() != InteractionHand.MAIN_HAND) return;

        Player player = e.getEntity();
        if (!player.isShiftKeyDown()) return;

        ItemStack held = e.getItemStack();
        if (held.isEmpty() || !ChestUpgrader.accepts(held)) return;

        BlockPos pos = e.getPos();
        BlockState st = level.getBlockState(pos);
        if (!isStorage(st)) return;

        ChestUpgrader.use(level, player, pos, st, held);
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
    }
}
