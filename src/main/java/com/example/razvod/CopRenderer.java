package com.example.razvod;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.util.Identifier;

/** Рисует и участкового, и агента ФСБ в виде человека (у каждого своя текстура). */
public class CopRenderer extends MobEntityRenderer<IronGolemEntity, BipedEntityModel<IronGolemEntity>> {
    private static final Identifier COP = new Identifier("razvod", "textures/entity/cop.png");
    private static final Identifier AGENT = new Identifier("razvod", "textures/entity/agent.png");

    public CopRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public Identifier getTexture(IronGolemEntity entity) { return entity instanceof AgentEntity ? AGENT : COP; }
}
