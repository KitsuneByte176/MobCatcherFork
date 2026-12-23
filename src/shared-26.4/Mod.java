package mcf;
import java.util.List;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionResult;

public class Mod {
    public static final String ID = "mobcatcherfork";
    public static Identifier id(String p) { return Identifier.fromNamespaceAndPath(ID, p); }
    public static final TagKey<EntityType<?>> BLACKLIST = TagKey.create(Registries.ENTITY_TYPE, id("blacklisted"));
    public static EntityType<NetEntity> NET_ENTITY;
    public static Item NET, LAUNCHER;
    public static DataComponentType<Unit> RELEASE;

    public static DataComponentType<Unit> makeRelease() {
        return RELEASE = DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build();
    }
    public static EntityType<NetEntity> makeNetType() {
        return NET_ENTITY = EntityType.Builder.<NetEntity>of(NetEntity::new, MobCategory.MISC).sized(.6f, .6f)
                .clientTrackingRange(4).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, id("net")));
    }
    public static Item makeNet() {
        Item.Properties props = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("net")));
        if (Config.dispensers) props.delayedHolderComponent(DataComponents.DISPENSE_BEHAVIOR,
                ResourceKey.create(Registries.DISPENSE_BEHAVIOR, id("net")));
        return NET = new NetItem(props);
    }
    public static Item makeLauncher() {
        return LAUNCHER = new LauncherItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("net_launcher"))));
    }
    public static CreativeModeTab makeTab() {
        return CreativeModeTab.builder(null, -1).icon(() -> NET.getDefaultInstance())
                .title(Component.translatable("itemGroup.mobcatcherfork"))
                .displayItems((params, out) -> { out.accept(NET); out.accept(LAUNCHER); }).build();
    }
    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mobcatcher")
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                .then(Commands.literal("log").executes(c -> CatchLog.show(c.getSource(), 10))
                        .then(Commands.argument("lines", net.minecraft.commands.arguments.IntegerArgument.integer(1, 100))
                                .executes(c -> CatchLog.show(c.getSource(), net.minecraft.commands.arguments.IntegerArgument.getInteger(c, "lines"))))));
    }
}
