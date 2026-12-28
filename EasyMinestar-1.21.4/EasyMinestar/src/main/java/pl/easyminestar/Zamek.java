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
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class Zamek {
    public static final Identifier MODEL = Identifier.of("easyminestar", "zamek");
    private static final int TIME = 20 * 10; // 10 sekund
    // pozycja -> blok, który był tam wcześniej
    private static final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private static ServerWorld castleWorld;
    private static int ticks;

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> use(player, world, hand));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> use(player, world, hand));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) ->
                !(world == castleWorld && blocks.containsKey(pos)));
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
        if (world instanceof ServerWorld server && blocks.isEmpty()) {
            build(server, player.getBlockPos());
            player.getStackInHand(hand).decrementUnlessCreative(1, player);
            player.sendMessage(Text.literal("ZAMEK Z PIASKU » ").formatted(Formatting.YELLOW, Formatting.BOLD)
                    .append(Text.literal("Pomyślnie użyłeś zamku z piasku!").formatted(Formatting.GREEN)), false);
        }
        return ActionResult.SUCCESS;
    }

    // ośmiokąt: podłoga na -1, ściany 0..3, sufit na 4
    private static void build(ServerWorld world, BlockPos center) {
        castleWorld = world;
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                int ax = Math.abs(x), az = Math.abs(z);
                if (ax + az > 6) continue;
                boolean wall = ax == 4 || az == 4 || ax + az == 6;
                boolean window = (ax == 4 && az == 0) || (az == 4 && ax == 0) || (ax == 3 && az == 3);
                int ring = Math.max(Math.max(ax, az), ax + az - 2);
                for (int y = -1; y <= 4; y++) {
                    Block block;
                    if (y == -1) {
                        block = Blocks.SMOOTH_RED_SANDSTONE;
                    } else if (y == 4) {
                        block = ring <= 1 ? Blocks.ORANGE_STAINED_GLASS
                                : ring == 3 ? Blocks.SMOOTH_RED_SANDSTONE : Blocks.SANDSTONE;
                    } else if (wall) {
                        block = window && y < 3 ? Blocks.ORANGE_STAINED_GLASS
                                : y < 2 ? Blocks.SMOOTH_RED_SANDSTONE : Blocks.SMOOTH_SANDSTONE;
                    } else {
                        continue;
                    }
                    place(world, center.add(x, y, z), block);
                }
            }
        }
        ticks = TIME;
    }

    private static void place(ServerWorld world, BlockPos pos, Block block) {
        BlockState old = world.getBlockState(pos);
        // nie ruszaj skrzyń i niezniszczalnych bloków
        if (world.getBlockEntity(pos) != null || old.getHardness(world, pos) < 0) return;
        blocks.put(pos.toImmutable(), old);
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    private static void remove() {
        blocks.forEach((pos, old) ->
                castleWorld.setBlockState(pos, old, Block.NOTIFY_LISTENERS | Block.FORCE_STATE));
        blocks.clear();
        ticks = 0;
    }
}
