package com.example.razvod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.ChickenEntityRenderer;
import net.minecraft.client.render.entity.PigEntityRenderer;

public class RazvodClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Razvod.COP, CopRenderer::new);
        EntityRendererRegistry.register(Razvod.AGENT, CopRenderer::new);
        EntityRendererRegistry.register(Razvod.COMBAT_CHICKEN, ChickenEntityRenderer::new);
        EntityRendererRegistry.register(Razvod.PROJECTILE_PIG, PigEntityRenderer::new);
        Razvod.openScreen = () -> {
            MinecraftClient.getInstance().setScreen(new PhoneScreen());
            PhoneScreen.send("refresh");
        };
        ClientPlayNetworking.registerGlobalReceiver(Razvod.STATE, (client, handler, buf, sender) -> {
            Snapshot s = Snapshot.read(buf);
            client.execute(() -> PhoneScreen.apply(s));
        });
    }
}
