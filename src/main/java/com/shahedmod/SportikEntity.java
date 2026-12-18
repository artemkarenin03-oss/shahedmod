package com.shahedmod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Спортик: приезжает выбивать долг. Охотится только на своего должника,
 * не горит на солнце, бьёт и забирает изумруды (или имущество).
 * Если убить, часть отобранного выпадает обратно.
 */
public class SportikEntity extends Zombie {

    private UUID debtor;
    /** Отобранное (не сохраняется при перезагрузке мира). */
    private final List<ItemStack> loot = new ArrayList<>();

    public SportikEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createSportikAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0);
    }

    public UUID getDebtor() {
        return debtor;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    /** Интересует только должник. */
    @Override
    public boolean canAttack(LivingEntity target) {
        if (debtor != null && !target.getUUID().equals(debtor)) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide && target instanceof ServerPlayer p && p.getUUID().equals(debtor)) {
            loot.addAll(CreditSystem.collectFrom(p));
            p.sendSystemMessage(Component.translatable("message.shahedmod.sportik_" + getRandom().nextInt(4)));
        }
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        // Долг погашен: спортики уезжают
        if (!level().isClientSide && tickCount % 40 == 0) {
            if (level().getServer() != null && !CreditSystem.hasDebt(level().getServer(), debtor)) {
                discard();
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (ItemStack st : loot) {
            if (getRandom().nextFloat() < 0.6F) {
                spawnAtLocation(st);
            }
        }
        loot.clear();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (debtor != null) {
            tag.putUUID("Debtor", debtor);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Debtor")) {
            debtor = tag.getUUID("Debtor");
        }
    }

    /** Спавнит спортика на расстоянии 10-16 блоков от должника. */
    public static void spawnFor(ServerLevel level, ServerPlayer p) {
        SportikEntity s = ShahedMod.SPORTIK.get().create(level);
        if (s == null) {
            return;
        }
        RandomSource r = level.random;
        double ang = r.nextDouble() * Math.PI * 2.0;
        double dist = 10 + r.nextInt(7);
        int x = Mth.floor(p.getX() + Math.cos(ang) * dist);
        int z = Mth.floor(p.getZ() + Math.sin(ang) * dist);

        int y;
        if (level.dimensionType().hasCeiling()) {
            y = p.getBlockY();
        } else {
            y = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).getY();
        }

        s.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
        s.debtor = p.getUUID();
        s.finalizeSpawn(level, level.getCurrentDifficultyAt(new BlockPos(x, y, z)), MobSpawnType.EVENT, null);
        s.setBaby(false);
        s.setTarget(p);
        s.setPersistenceRequired();
        level.addFreshEntityWithPassengers(s);
    }
}
