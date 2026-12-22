package com.bibmod.client;

import com.bibmod.BibMod;
import com.bibmod.entity.BibEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BibRenderer extends MobRenderer<BibEntity, BibModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(BibMod.MOD_ID, "textures/entity/bib.png");

    public BibRenderer(EntityRendererProvider.Context context) {
        super(context, new BibModel(context.bakeLayer(BibModel.LAYER_LOCATION)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(BibEntity entity) {
        return TEXTURE;
    }
}
