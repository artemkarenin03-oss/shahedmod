package com.shahedmod.client;

import com.shahedmod.ShahedMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Phantom;

public class ShahedRenderer extends PhantomRenderer {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ShahedMod.MODID, "textures/entity/shahed.png");

    public ShahedRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Phantom entity) {
        return TEXTURE;
    }
}
