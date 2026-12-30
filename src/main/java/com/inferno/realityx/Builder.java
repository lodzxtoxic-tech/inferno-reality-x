package com.inferno.realityx;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Fill, sphere and undo. Private singleplayer worlds only. */
final class Builder {
    static final int BOX = 0, SPHERE = 1, WALLS = 2;
    private static final int LIMIT = 32768;
    private static final Map<BlockPos, BlockState> clipboard = new HashMap<>();
    private static BlockPos a, b;
    private static String pending = "";
    private static final Map<BlockPos, BlockState> undo = new HashMap<>();
    private static Object undoLevel;

    static void reset() { a = b = null; pending = ""; }

    private static void say(Minecraft mc, String text) { mc.player.sendOverlayMessage(Component.literal(text)); }

    static void select(Minecraft mc, boolean first) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (first) a = hit.getBlockPos().immutable(); else b = hit.getBlockPos().immutable();
        pending = "";
        say(mc, (first ? "Pos1 " : "Pos2 ") + hit.getBlockPos().toShortString());
    }

    static void build(Minecraft mc, int mode) {
        if (!InfernoClient.privateWorld(mc)) { say(mc, "Building works only in private singleplayer"); return; }
        if (a == null || b == null) { say(mc, "Set pos1 and pos2 first"); return; }
        if (!(mc.player.getMainHandItem().getItem() instanceof BlockItem item)) { say(mc, "Hold a block"); return; }
        BlockState state = item.getBlock().defaultBlockState();
        List<BlockPos> targets = new ArrayList<>();
        if (mode == SPHERE) { // centre = pos1, radius reaches pos2
            int r = (int) Math.round(Math.sqrt(a.distSqr(b)));
            if (r > 19) { say(mc, "Sphere radius limit is 19"); return; }
            for (BlockPos p : BlockPos.betweenClosed(a.offset(-r, -r, -r), a.offset(r, r, r)))
                if (p.distSqr(a) <= (r + 0.5) * (r + 0.5)) targets.add(p.immutable());
        } else {
            long volume = (Math.abs(a.getX() - b.getX()) + 1L) * (Math.abs(a.getY() - b.getY()) + 1L)
                * (Math.abs(a.getZ() - b.getZ()) + 1L);
            if (volume > LIMIT) { say(mc, "Too large: " + volume + " blocks"); return; }
            for (BlockPos p : BlockPos.betweenClosed(a, b))
                if (mode == BOX || p.getX() == a.getX() || p.getX() == b.getX()
                        || p.getZ() == a.getZ() || p.getZ() == b.getZ()) targets.add(p.immutable());
        }
        Map<BlockPos, BlockState> changes = new HashMap<>();
        for (BlockPos p : targets) changes.put(p, state);
        confirm(mc, mode + " " + a + b + state, changes);
    }

    static void copy(Minecraft mc) {
        if (!InfernoClient.privateWorld(mc) || a == null || b == null) { say(mc, "Set pos1 and pos2 in singleplayer"); return; }
        long volume = (Math.abs(a.getX() - b.getX()) + 1L) * (Math.abs(a.getY() - b.getY()) + 1L)
            * (Math.abs(a.getZ() - b.getZ()) + 1L);
        if (volume > LIMIT) { say(mc, "Too large: " + volume + " blocks"); return; }
        clipboard.clear();
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        for (BlockPos p : BlockPos.betweenClosed(a, b))
            clipboard.put(p.subtract(min).immutable(), mc.level.getBlockState(p));
        pending = "";
        say(mc, "Copied " + clipboard.size() + " blocks");
    }

    static void paste(Minecraft mc) {
        if (!InfernoClient.privateWorld(mc) || clipboard.isEmpty()) { say(mc, "Copy something first"); return; }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos origin = hit.getBlockPos().above();
        Map<BlockPos, BlockState> changes = new HashMap<>();
        clipboard.forEach((offset, state) -> changes.put(origin.offset(offset), state));
        confirm(mc, "paste " + origin, changes);
    }

    private static void confirm(Minecraft mc, String request, Map<BlockPos, BlockState> changes) {
        if (!request.equals(pending)) {
            pending = request;
            say(mc, changes.size() + " blocks. Press the same key again to confirm");
            return;
        }
        pending = "";
        var server = mc.getSingleplayerServer();
        var dimension = mc.level.dimension();
        server.execute(() -> {
            var level = server.getLevel(dimension);
            undo.clear();
            undoLevel = level;
            changes.forEach((p, state) -> {
                // skip unloaded positions and chests etc. so nothing stored is lost
                if (!level.isLoaded(p) || level.getBlockEntity(p) != null) return;
                undo.put(p, level.getBlockState(p));
                level.setBlock(p, state, 2);
            });
        });
    }

    static void undo(Minecraft mc) {
        if (!InfernoClient.privateWorld(mc)) return;
        var server = mc.getSingleplayerServer();
        var dimension = mc.level.dimension();
        server.execute(() -> {
            var level = server.getLevel(dimension);
            if (level != undoLevel) return;
            undo.forEach((p, s) -> level.setBlock(p, s, 2));
            undo.clear();
        });
    }
}
