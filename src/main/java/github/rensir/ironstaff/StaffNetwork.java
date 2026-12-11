package github.rensir.ironstaff;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class StaffNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(StaffExpansion.location("main"), () -> "1", "1"::equals, "1"::equals);

    private StaffNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(OpenStaff.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenStaff::encode).decoder(OpenStaff::new).consumerMainThread(OpenStaff::handle).add();
    }

    public record OpenStaff(InteractionHand hand) {
        public OpenStaff(FriendlyByteBuf buffer) { this(buffer.readEnum(InteractionHand.class)); }
        public void encode(FriendlyByteBuf buffer) { buffer.writeEnum(hand); }

        public void handle(Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            var player = context.getSender();
            if (player != null && player.isAlive() && !player.isSpectator()
                    && player.containerMenu instanceof InventoryMenu && !player.isUsingItem()
                    && !MagicData.getPlayerMagicData(player).isCasting()) {
                var staff = player.getItemInHand(hand);
                if (StaffStorage.isStaff(staff)) {
                    int index = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
                    NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, owner) ->
                            new StaffMenu(id, inventory, index), staff.getHoverName()), buffer -> buffer.writeVarInt(index));
                }
            }
            context.setPacketHandled(true);
        }
    }
}
