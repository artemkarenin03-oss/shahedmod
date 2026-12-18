package com.shahedmod.client;

import com.shahedmod.ShahedMod;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ShahedMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.<Phantom>registerEntityRenderer(ShahedMod.SHAHED.get(), ShahedRenderer::new);
        e.<Zombie>registerEntityRenderer(ShahedMod.SPORTIK.get(), SportikRenderer::new);
    }
}
