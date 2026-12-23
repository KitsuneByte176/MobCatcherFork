package mcf;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.Registry;

public class Client implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, Mod.id("net"),
                (EntityRendererProvider<NetEntity>) ThrownItemRenderer::new);
    }
}
