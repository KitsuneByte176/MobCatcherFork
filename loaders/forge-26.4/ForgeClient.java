package mcf;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.registries.RegisterEvent;

class ForgeClient {
    static void register(RegisterEvent e) {
        e.register(ClientRegistries.ENTITY_RENDERER, Mod.id("net"),
                () -> (EntityRendererProvider<NetEntity>) ThrownItemRenderer::new);
    }
}
