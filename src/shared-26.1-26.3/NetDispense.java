package mcf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;

public class NetDispense extends DefaultDispenseItemBehavior {
    public static final NetDispense INSTANCE = new NetDispense();

    @Override
    protected ItemStack execute(BlockSource source, ItemStack stack) {
        Direction face = source.state().getValue(DispenserBlock.FACING);
        BlockPos front = source.pos().relative(face);
        if (NetItem.filled(stack)) {
            NetItem.release(stack, source.level(), source.pos(), face, null);
            return stack;
        }
        var mobs = source.level().getEntitiesOfClass(LivingEntity.class, new AABB(front),
                e -> NetItem.refusal(e, null) == null);
        if (mobs.isEmpty()) return stack;
        ItemStack full = stack.copyWithCount(1);
        NetItem.capture(full, mobs.get(0), null);
        stack.shrink(1);
        if (stack.isEmpty()) return full;
        ItemStack left = source.blockEntity().insertItem(full);
        if (!left.isEmpty()) Block.popResource(source.level(), front, left);
        return stack;
    }
}
