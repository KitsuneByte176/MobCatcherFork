package mcf;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@net.neoforged.fml.common.Mod(Mod.ID)
public class NeoEntry {
    public NeoEntry(IEventBus bus) {
        Config.load(FMLPaths.CONFIGDIR.get());
        bus.addListener((RegisterEvent e) -> {
        e.register(Registries.DATA_COMPONENT_TYPE, Mod.id("release"), Mod::makeRelease);
        e.register(Registries.ENTITY_TYPE, Mod.id("net"), Mod::makeNetType);
        e.register(Registries.ITEM, Mod.id("net"), Mod::makeNet);
        e.register(Registries.ITEM, Mod.id("net_launcher"), Mod::makeLauncher);
        e.register(Registries.CREATIVE_MODE_TAB, Mod.id("tab"), Mod::makeTab);
        });
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            if (Config.dispensers) net.minecraft.world.level.block.DispenserBlock.registerBehavior(Mod.NET, NetDispense.INSTANCE);
        }));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            var player = e.getEntity();
            var stack = player.getItemInHand(e.getHand());
            if (player.isSpectator() || !stack.is(Mod.NET) || !(e.getTarget() instanceof LivingEntity target)) return;
            e.setCancellationResult(NetItem.useOnMob(stack, player, target, e.getHand()));
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Mod.commands(e.getDispatcher()));
    }
}
