package pl.easyminestar;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import java.util.ArrayList;
import java.util.List;

public class Zamek {
    public static final Identifier MODEL = Identifier.of("easyminestar", "zamek");
    private static final int TIME = 20 * 10; // 10 sekund
    private static final List<BlockPos> blocks = new ArrayList<>();
    private static ServerWorld castleWorld;
    private static int ticks;

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> use(player, world, hand));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> use(player, world, hand));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) ->
                !(world == castleWorld && blocks.contains(pos)));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ticks > 0 && --ticks == 0) remove();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> remove());
    }

    private static ActionResult use(PlayerEntity player, World world, Hand hand) {
        if (player.isSpectator()
                || !MODEL.equals(player.getStackInHand(hand).get(DataComponentTypes.ITEM_MODEL))) {
            return ActionResult.PASS;
        }
        if (world instanceof ServerWorld server && blocks.isEmpty()) build(server, player.getBlockPos());
        return ActionResult.SUCCESS;
    }

    private static void build(ServerWorld world, BlockPos center) {
        castleWorld = world;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                for (int y = -1; y <= 4; y++) {
                    boolean shell = y == -1 || y == 3 || (edge && y < 3)
                            || (edge && y == 4 && (x + z) % 2 == 0);
                    BlockPos pos = center.add(x, y, z);
                    // tylko puste miejsca, żeby nie niszczyć terenu
                    if (shell && world.getBlockState(pos).isReplaceable()) {
                        world.setBlockState(pos, Blocks.SANDSTONE.getDefaultState());
                        blocks.add(pos);
                    }
                }
            }
        }
        ticks = TIME;
    }

    private static void remove() {
        for (BlockPos pos : blocks) {
            if (castleWorld.getBlockState(pos).isOf(Blocks.SANDSTONE)) {
                castleWorld.setBlockState(pos, Blocks.AIR.getDefaultState());
            }
        }
        blocks.clear();
        ticks = 0;
    }
}
