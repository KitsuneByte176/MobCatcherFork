package mcf;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class FabricEntry implements ModInitializer {
    @Override public void onInitialize() {
        Config.load(FabricLoader.getInstance().getConfigDir());
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mod.id("release"), Mod.makeRelease());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Mod.id("net"), Mod.makeNetType());
        Registry.register(BuiltInRegistries.ITEM, Mod.id("net"), Mod.makeNet());
        Registry.register(BuiltInRegistries.ITEM, Mod.id("net_launcher"), Mod.makeLauncher());
        if (Config.dispensers) net.minecraft.world.level.block.DispenserBlock.registerBehavior(Mod.NET, NetDispense.INSTANCE);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mod.id("tab"), Mod.makeTab());
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            var stack = player.getItemInHand(hand);
            if (hit == null || player.isSpectator() || !stack.is(Mod.NET) || !(entity instanceof LivingEntity target))
                return InteractionResult.PASS;
            return NetItem.useOnMob(stack, player, target, hand);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> Mod.commands(dispatcher));
    }
}
