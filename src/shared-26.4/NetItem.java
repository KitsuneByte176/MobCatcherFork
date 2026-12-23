package mcf;
import java.util.List;
import java.util.function.Consumer;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public class NetItem extends Item implements ProjectileItem {
    public NetItem(Properties p) { super(p); }

    static boolean filled(ItemStack s) { return s.has(DataComponents.ENTITY_DATA); }

    static boolean isOp(Player p) {
        return p instanceof ServerPlayer sp && Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .test(sp.createCommandSourceStack());
    }

    /** Server side. Null means allowed, otherwise the reason. player is null for dispensers. */
    static String refusal(Entity t, Player player) {
        if (!(t instanceof LivingEntity) || t instanceof Player || !t.isAlive() || t.isPassenger() || t.isVehicle()
                || t.is(Mod.BLACKLIST) || Config.blocked.contains(BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).toString()))
            return "blocked";
        if (t instanceof OwnableEntity o && o.getOwnerReference() != null) {
            if (player != null && o.getOwnerReference().getUUID().equals(player.getUUID())) return null;
            if (Config.protectTamed) return "tamed";
        }
        boolean op = player != null && isOp(player);
        if (Config.protectNamed && t.hasCustomName() && !op) return "named";
        if (Config.protectVillagers && t instanceof AbstractVillager && !op) return "villager";
        return null;
    }

    /** Puts the mob into the (single) net stack and removes it from the world. */
    static void capture(ItemStack net, LivingEntity t, Player player) {
        CompoundTag info = new CompoundTag();
        info.putFloat("health", t.getHealth());
        info.putFloat("max", t.getMaxHealth());
        info.putBoolean("baby", t.isBaby());
        if (t.hasCustomName()) info.putString("name", t.getCustomName().getString());
        if (t instanceof OwnableEntity o && o.getOwnerReference() != null) {
            var server = t.level().getServer();
            var owner = server == null ? null : server.getPlayerList().getPlayer(o.getOwnerReference().getUUID());
            info.putString("owner", owner == null ? "an offline player" : owner.getPlainTextName());
        }
        if (t instanceof Villager v) {
            v.getVillagerData().profession().unwrapKey().ifPresent(k -> info.putString("job", k.identifier().getPath()));
            info.putInt("level", v.getVillagerData().level());
        }
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).toString();
        try (var reporter = new ProblemReporter.ScopedCollector(t.problemPath(), LogUtils.getLogger())) {
            TagValueOutput out = TagValueOutput.createWithContext(reporter, t.registryAccess());
            t.save(out);
            net.set(DataComponents.ENTITY_DATA, TypedEntityData.of(t.getType(), out.buildResult()));
        }
        net.set(DataComponents.CUSTOM_DATA, CustomData.of(info));
        net.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(type), List.of()));
        CatchLog.add(player, "caught", t);
        effect((ServerLevel) t.level(), t, SoundEvents.BUNDLE_INSERT);
        t.discard();
    }

    /** Releases the stored mob beside the given face. Empties the net on success. */
    static boolean release(ItemStack net, ServerLevel level, BlockPos pos, Direction face, Player player) {
        var data = net.get(DataComponents.ENTITY_DATA);
        if (data == null) return false;
        Entity e = data.type().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (e == null) return false;
        try (var reporter = new ProblemReporter.ScopedCollector(e.problemPath(), LogUtils.getLogger())) {
            e.load(TagValueInput.create(reporter, e.registryAccess(), data.copyTagWithoutId()));
        }
        BlockPos p = pos.relative(face);
        double y = face == Direction.DOWN ? pos.getY() - e.getBbHeight() : p.getY();
        e.snapTo(p.getX() + 0.5, y, p.getZ() + 0.5, 0, 0);
        if (!level.addFreshEntity(e)) return false;
        net.remove(DataComponents.ENTITY_DATA);
        net.remove(DataComponents.CUSTOM_DATA);
        net.remove(DataComponents.CUSTOM_MODEL_DATA);
        CatchLog.add(player, "released", e);
        effect(level, e, SoundEvents.BUNDLE_DROP_CONTENTS);
        return true;
    }

    static void effect(ServerLevel level, Entity e, SoundEvent sound) {
        if (!Config.effects) return;
        level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 15, .3, .3, .3, .02);
        level.playSound(null, e.getX(), e.getY(), e.getZ(), sound, SoundSource.PLAYERS, 1f, 1f);
    }

    static InteractionResult useOnMob(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (filled(stack)) return InteractionResult.FAIL;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        String no = refusal(target, player);
        if (no != null) {
            player.sendOverlayMessage(Component.translatable("mobcatcherfork.no." + no));
            return InteractionResult.FAIL;
        }
        ItemStack full = stack.copyWithCount(1);
        capture(full, target, player);
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, full, false));
        player.getCooldowns().addCooldown(full, Config.cooldown);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!filled(c.getItemInHand())) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        return release(c.getItemInHand(), level, c.getClickedPos(), c.getClickedFace(), c.getPlayer())
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        var data = stack.get(DataComponents.ENTITY_DATA);
        if (data == null) return;
        CompoundTag i = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        out.accept(data.type().getDescription());
        i.getString("name").ifPresent(v -> out.accept(Component.translatable("mobcatcherfork.name", v)));
        out.accept(Component.translatable("mobcatcherfork.health",
                (int) Math.ceil(i.getFloatOr("health", 0)), (int) Math.ceil(i.getFloatOr("max", 0))));
        out.accept(Component.translatable(i.getBooleanOr("baby", false) ? "mobcatcherfork.baby" : "mobcatcherfork.adult"));
        i.getString("owner").ifPresent(v -> out.accept(Component.translatable("mobcatcherfork.owner", v)));
        i.getString("job").ifPresent(v -> out.accept(Component.translatable("mobcatcherfork.job",
                Component.translatable("entity.minecraft.villager." + v), i.getIntOr("level", 1))));
    }

    @Override
    public Component getName(ItemStack s) {
        var data = s.get(DataComponents.ENTITY_DATA);
        if (data == null || s.has(DataComponents.CUSTOM_NAME)) return super.getName(s);
        return super.getName(s).copy().append(" (").append(data.type().getDescription()).append(")");
    }

    @Override
    public Projectile asProjectile(Level level, Position p, ItemStack stack, Direction dir) {
        return new NetEntity(p.x(), p.y(), p.z(), level, stack.copyWithCount(1));
    }
}
