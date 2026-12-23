package mcf;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class Client implements ClientModInitializer {
    @Override public void onInitializeClient() { EntityRendererRegistry.register(Mod.NET_ENTITY, ThrownItemRenderer::new); }
}
