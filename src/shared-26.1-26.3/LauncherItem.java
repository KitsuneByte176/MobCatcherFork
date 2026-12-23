package mcf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LauncherItem extends Item {
    public LauncherItem(Properties p) { super(p); }

    static boolean catching(ItemStack s) { return !s.has(Mod.RELEASE); }

    private ItemStack findNet(Player p, boolean wantFilled) {
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(h);
            if (s.is(Mod.NET) && NetItem.filled(s) == wantFilled) return s;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Mod.NET) && NetItem.filled(s) == wantFilled) return s;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCrouching()) {
            boolean wasCatching = catching(stack);
            if (wasCatching) stack.set(Mod.RELEASE, Unit.INSTANCE); else stack.remove(Mod.RELEASE);
            player.sendOverlayMessage(Component.translatable(wasCatching ? "mobcatcherfork.releasing" : "mobcatcherfork.capturing"));
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild && findNet(player, !catching(stack)).isEmpty()) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player)) return false;
        ItemStack net = findNet(player, !catching(stack));
        boolean creative = player.getAbilities().instabuild;
        if (net.isEmpty() && !(creative && catching(stack))) return false;
        // full power after half a second; even a quick tap throws far
        float charge = Math.min((getUseDuration(stack, user) - timeLeft) / 10f, 1f);
        float power = 2.2f + charge * 2.3f;
        if (!level.isClientSide()) {
            ItemStack shot = net.isEmpty() ? new ItemStack(Mod.NET) : net.copyWithCount(1);
            NetEntity e = new NetEntity(player.getX(), player.getY() + 1.25, player.getZ(), level, shot);
            e.setOwner(player);
            e.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, power, 0);
            level.addFreshEntity(e);
            // a filled net is always used up, so a mob can never be copied
            if (!creative || NetItem.filled(net)) net.shrink(1);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1f, 1f);
        return true;
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }

    @Override
    public Component getName(ItemStack s) {
        return super.getName(s).copy().append(" (")
                .append(Component.translatable(catching(s) ? "mobcatcherfork.capturing" : "mobcatcherfork.releasing")).append(")");
    }
}
