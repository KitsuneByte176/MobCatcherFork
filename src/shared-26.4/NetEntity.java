package mcf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class NetEntity extends ThrowableItemProjectile {
    public NetEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) { super(type, level); }
    public NetEntity(double x, double y, double z, Level level, ItemStack stack) {
        super(Mod.NET_ENTITY, x, y, z, level, stack);
    }
    @Override protected Item getDefaultItem() { return Mod.NET; }

    private Player thrower() { return getOwner() instanceof Player p ? p : null; }

    private void drop(ServerLevel level, ItemStack stack) {
        spawnAtLocation(level, stack);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        super.onHitBlock(r);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        ItemStack stack = getItem().copy();
        NetItem.release(stack, level, r.getBlockPos(), r.getDirection(), thrower());
        drop(level, stack);
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        ItemStack stack = getItem().copy();
        // a filled net never overwrites its stored mob
        if (!NetItem.filled(stack) && r.getEntity() instanceof LivingEntity t && NetItem.refusal(t, thrower()) == null)
            NetItem.capture(stack, t, thrower());
        drop(level, stack);
    }
}
