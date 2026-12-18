package com.shahedmod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Шахед-136: фантом, который при касании взрывается.
 * Наследуется от Phantom, чтобы использовать готовый ИИ полёта и пикирования.
 */
public class ShahedEntity extends Phantom {

    /** Владелец (запустил пультом или поставил сигнализацию). Его шахед не трогает. */
    private UUID owner;

    public ShahedEntity(EntityType<? extends Phantom> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createShahedAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (owner != null && target.getUUID().equals(owner)) {
            return false;
        }
        return super.canAttack(target);
    }

    /** Камикадзе: касание = взрыв. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!level().isClientSide) {
            level().explode(this, getX(), getY(), getZ(), 2.0F, Level.ExplosionInteraction.MOB);
            discard();
        }
        return true;
    }

    /** Жужжит как мопед (на самом деле как очень злая пчела). */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEE_LOOP_AGGRESSIVE;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("ShahedOwner", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("ShahedOwner")) {
            owner = tag.getUUID("ShahedOwner");
        }
    }

    /**
     * Спавнит шахед рядом с origin.
     *
     * @param spread разброс по горизонтали
     * @param up     высота над origin
     * @param target цель (может быть null)
     * @param owner  владелец (может быть null)
     */
    public static void spawn(ServerLevel level, BlockPos origin, int spread, int up, Player target, UUID owner) {
        ShahedEntity s = ShahedMod.SHAHED.get().create(level);
        if (s == null) {
            return;
        }
        RandomSource r = level.random;
        BlockPos p = origin.offset(r.nextInt(spread * 2 + 1) - spread, up + r.nextInt(5), r.nextInt(spread * 2 + 1) - spread);
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        s.setOwner(owner);
        s.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null);
        if (target != null) {
            s.setTarget(target);
        }
        level.addFreshEntityWithPassengers(s);
    }
}
