package mcf;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;

public class NetDispense implements DispenseBehavior {
    public static final NetDispense INSTANCE = new NetDispense();
    public static final MapCodec<NetDispense> CODEC = MapCodec.unit(INSTANCE);
    @Override public MapCodec<NetDispense> codec() { return CODEC; }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        Direction face = source.state().getValue(DispenserBlock.FACING);
        BlockPos front = source.pos().relative(face);
        if (NetItem.filled(stack)) {
            if (!NetItem.release(stack, source.level(), source.pos(), face, null)) return DispenseResult.failure();
            return DispenseResult.success(stack);
        }
        var mobs = source.level().getEntitiesOfClass(LivingEntity.class, new AABB(front),
                e -> NetItem.refusal(e, null) == null);
        if (mobs.isEmpty()) return DispenseResult.failure();
        ItemStack full = stack.copyWithCount(1);
        NetItem.capture(full, mobs.get(0), null);
        stack.shrink(1);
        if (stack.isEmpty()) return DispenseResult.success(full);
        ItemStack left = source.blockEntity().insertItem(full);
        if (!left.isEmpty()) Block.popResource(source.level(), front, left);
        return DispenseResult.success(stack);
    }
}
