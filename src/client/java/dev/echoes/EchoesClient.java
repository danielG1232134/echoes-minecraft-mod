package dev.echoes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

public final class EchoesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
            EchoesMod.ECHO_LEAVES, EchoesMod.ECHO_SAPLING, EchoesMod.ECHO_GRASS);
    }
}
