package isensehostility.lost_expedition.item;

import isensehostility.lost_expedition.mixin.VaultServerDataAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;

/** Makes a vault forget that you opened it, so it takes another Trial Key from you. */
public class FiledKeyItem extends RelicItem {
    public FiledKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof VaultBlockEntity)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
            reopen(level, context.getClickedPos(), player, context.getItemInHand());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer user) {
            user.displayClientMessage(Component.translatable("message.lost_expedition.no_vault"), true);
        }
        return InteractionResultHolder.fail(player.getItemInHand(hand));
    }

    /** Also called when the vault is lit for someone else, as it takes the click for a key then. */
    public static void reopen(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack key) {
        if (!(level.getBlockEntity(pos) instanceof VaultBlockEntity vault) || vault.getServerData() == null) {
            return;
        }
        VaultServerDataAccessor data = (VaultServerDataAccessor) vault.getServerData();
        if (!data.lost_expedition$getRewardedPlayers().contains(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.lost_expedition.vault_untouched"), true);
            return;
        }
        if (spend(key, player)) {
            data.lost_expedition$getRewardedPlayers().remove(player.getUUID());
            data.lost_expedition$markChanged();
            vault.setChanged();
            playSound(player, SoundEvents.VAULT_OPEN_SHUTTER);
            player.displayClientMessage(Component.translatable("message.lost_expedition.vault_reopened"), true);
        }
    }
}
