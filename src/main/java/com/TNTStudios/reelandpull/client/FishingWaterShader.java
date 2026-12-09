package com.TNTStudios.reelandpull.client;

import com.TNTStudios.reelandpull.Reelandpull;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

import java.io.IOException;

@EventBusSubscriber(modid = Reelandpull.MODID, value = Dist.CLIENT)
public final class FishingWaterShader {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "fishing_water");
    private static ShaderInstance shader;
    private static Uniform elapsed;
    private static Uniform strength;

    private FishingWaterShader() { }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        shader = null;
        try {
            ShaderInstance candidate = new ShaderInstance(event.getResourceProvider(), ID, DefaultVertexFormat.POSITION_TEX);
            event.registerShader(candidate, loaded -> {
                elapsed = loaded.getUniform("Elapsed");
                strength = loaded.getUniform("Strength");
                if (elapsed != null && strength != null) {
                    shader = loaded;
                }
            });
        } catch (IOException | RuntimeException error) {
            Reelandpull.LOGGER.warn("Fishing water shader unavailable. Using the static illustration.", error);
        }
    }

    public static void render(GuiGraphics graphics, int x, int y, int width, int height,
                              float time, float intensity) {
        if (shader == null || intensity <= 0) {
            return;
        }
        graphics.flush();
        ShaderInstance previous = RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(() -> shader);
        try {
            elapsed.set(time);
            strength.set(intensity);
            Matrix4f matrix = graphics.pose().last().pose();
            BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            quad.addVertex(matrix, x, y, 0).setUv(0, 0);
            quad.addVertex(matrix, x, y + height, 0).setUv(0, 1);
            quad.addVertex(matrix, x + width, y + height, 0).setUv(1, 1);
            quad.addVertex(matrix, x + width, y, 0).setUv(1, 0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
        } finally {
            RenderSystem.setShader(() -> previous);
            RenderSystem.disableBlend();
        }
    }
}
