package com.bibmod.client;

import com.bibmod.BibMod;
import com.bibmod.entity.BibEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class BibModel extends EntityModel<BibEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(BibMod.MOD_ID, "bib"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public BibModel(ModelPart root) {
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.leftLeg = this.body.getChild("left_leg");
        this.rightLeg = this.body.getChild("right_leg");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        // Основное тело (из твоего .bbmodel)
        PartDefinition body = partdefinition.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 19.0F, 0.0F));

        // Большая чиби-голова
        body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-6.0F, -8.0F, -4.0F, 12.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -2.0F, 0.0F));

        // Левая нога
        body.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(24, 16)
                        .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-1.0F, 2.0F, 0.0F));

        // Правая нога
        body.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(24, 21)
                        .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(1.0F, 2.0F, 0.0F));

        // Правая рука
        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(16, 16)
                        .addBox(0.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(2.0F, -2.0F, 0.0F));

        // Левая рука
        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(16, 22)
                        .addBox(-2.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.0F, -2.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(BibEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // Сброс позиций
        this.body.xRot = 0.0F;
        this.body.yRot = 0.0F;
        this.body.zRot = 0.0F;
        this.body.y = 19.0F;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        this.head.zRot = 0.0F;

        int trick = entity.getTrickState();

        if (trick == 1) {
            // ТРЮК 1: Сальто назад!
            float flipProgress = (ageInTicks % 20.0F) / 20.0F;
            this.body.xRot = -flipProgress * ((float) Math.PI * 2.0F);
            this.body.y = 19.0F - Mth.sin(flipProgress * (float) Math.PI) * 8.0F;
            this.leftArm.xRot = -2.5F;
            this.rightArm.xRot = -2.5F;
        } else if (trick == 2) {
            // ТРЮК 2: Нелепый танец!
            this.body.y = 19.0F + Mth.abs(Mth.sin(ageInTicks * 0.4F)) * 1.5F;
            this.body.zRot = Mth.sin(ageInTicks * 0.3F) * 0.25F;
            this.head.zRot = -Mth.sin(ageInTicks * 0.3F) * 0.35F;
            this.leftArm.zRot = -2.2F + Mth.cos(ageInTicks * 0.6F) * 0.6F;
            this.rightArm.zRot = 2.2F + Mth.sin(ageInTicks * 0.6F) * 0.6F;
            this.leftLeg.xRot = Mth.sin(ageInTicks * 0.5F) * 0.5F;
            this.rightLeg.xRot = -Mth.sin(ageInTicks * 0.5F) * 0.5F;
        } else {
            // Обычная ходьба
            this.leftArm.zRot = 0.0F;
            this.rightArm.zRot = 0.0F;
            this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
            this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
            this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        body.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
