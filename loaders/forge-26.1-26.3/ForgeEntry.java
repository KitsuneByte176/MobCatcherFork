package mcf;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegisterEvent;

@net.minecraftforge.fml.common.Mod(Mod.ID)
public class ForgeEntry {
    public ForgeEntry(FMLJavaModLoadingContext context) {
        Config.load(FMLPaths.CONFIGDIR.get());
        RegisterEvent.getBus(context.getModBusGroup()).addListener((RegisterEvent e) -> {
        e.register(Registries.DATA_COMPONENT_TYPE, Mod.id("release"), Mod::makeRelease);
        e.register(Registries.ENTITY_TYPE, Mod.id("net"), Mod::makeNetType);
        e.register(Registries.ITEM, Mod.id("net"), Mod::makeNet);
        e.register(Registries.ITEM, Mod.id("net_launcher"), Mod::makeLauncher);
        e.register(Registries.CREATIVE_MODE_TAB, Mod.id("tab"), Mod::makeTab);
        });
        FMLCommonSetupEvent.getBus(context.getModBusGroup()).addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            if (Config.dispensers) net.minecraft.world.level.block.DispenserBlock.registerBehavior(Mod.NET, NetDispense.INSTANCE);
        }));
        if (FMLEnvironment.dist == Dist.CLIENT) ForgeClient.register();
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener((PlayerInteractEvent.EntityInteractSpecific e) -> {
            var player = e.getEntity();
            var stack = player.getItemInHand(e.getHand());
            if (player.isSpectator() || !stack.is(Mod.NET) || !(e.getTarget() instanceof LivingEntity target)) return false;
            e.setCancellationResult(NetItem.useOnMob(stack, player, target, e.getHand()));
            return true;
        });
        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent e) -> Mod.commands(e.getDispatcher()));
    }
}
