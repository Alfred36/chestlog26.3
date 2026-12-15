package dev.chestlog;

import dev.chestlog.mixin.CompoundContainerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ChestLogHelper {
    private ChestLogHelper() {}

    public static String key(Level level, BlockPos pos) {
        return level.dimension() + "|" + pos.asLong();
    }

    /**
     * Eindeutiger Schluessel einer Truhe/eines Fasses. Bei Doppeltruhen wird immer die kleinere
     * der beiden Positionen verwendet. Null = wird nicht protokolliert (Endertruhe, Loren, ...).
     */
    public static String keyOf(Container container) {
        if (container instanceof CompoundContainer compound) {
            CompoundContainerAccessor acc = (CompoundContainerAccessor) (Object) compound;
            if (acc.chestlog$first() instanceof BlockEntity a
                    && acc.chestlog$second() instanceof BlockEntity b
                    && a.getLevel() != null) {
                BlockPos p = a.getBlockPos().asLong() <= b.getBlockPos().asLong() ? a.getBlockPos() : b.getBlockPos();
                return key(a.getLevel(), p);
            }
            return null;
        }
        if (container instanceof BlockEntity be && be.getLevel() != null) {
            return key(be.getLevel(), be.getBlockPos());
        }
        return null;
    }

    /** Zaehlt alle Items im Behaelter pro Item-Typ. */
    public static Map<String, Integer> count(Container container) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                map.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        return map;
    }

    /** before - after: positiv = entnommen, negativ = hineingelegt. */
    public static Map<String, Integer> diff(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> out = new HashMap<>();
        Set<String> keys = new HashSet<>(before.keySet());
        keys.addAll(after.keySet());
        for (String k : keys) {
            int d = before.getOrDefault(k, 0) - after.getOrDefault(k, 0);
            if (d != 0) out.put(k, d);
        }
        return out;
    }
}
