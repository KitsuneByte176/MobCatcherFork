package mcf;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

@net.neoforged.fml.common.Mod(value = Mod.ID, dist = Dist.CLIENT)
public class NeoClient {
    public NeoClient(IEventBus bus) {
        bus.addListener((RegisterEvent e) ->
                e.register(ClientRegistries.ENTITY_RENDERER, Mod.id("net"),
                        () -> (EntityRendererProvider<NetEntity>) ThrownItemRenderer::new));
    }
}
