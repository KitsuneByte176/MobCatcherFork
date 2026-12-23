package mcf;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;

class ForgeClient {
    static void register() {
        EntityRenderersEvent.RegisterRenderers.BUS.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(Mod.NET_ENTITY, ThrownItemRenderer::new));
    }
}
