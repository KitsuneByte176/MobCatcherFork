package mcf;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@net.neoforged.fml.common.Mod(value = Mod.ID, dist = Dist.CLIENT)
public class NeoClient {
    public NeoClient(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(Mod.NET_ENTITY, ThrownItemRenderer::new));
    }
}
