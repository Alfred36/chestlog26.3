package dev.chestlog.mixin;

import dev.chestlog.ChestLogHelper;
import dev.chestlog.ChestLogManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Vergleicht den Truheninhalt vor und nach jedem Klick des Spielers. Dadurch werden Klick,
 * Shift-Klick, Ziehen, Doppelklick, Zahlentasten usw. erfasst und dem klickenden Spieler zugeordnet.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class ContainerClickMixin {
    @Unique
    private Map<String, Integer> chestlog$before;
    @Unique
    private ChestLogManager.Entry chestlog$current;

    @Inject(method = "clicked", at = @At("HEAD"))
    private void chestlog$head(int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        chestlog$before = null;
        if (!(player instanceof ServerPlayer)) return;
        if (!((Object) this instanceof ChestMenu menu)) return;
        Container container = menu.getContainer();
        if (ChestLogHelper.keyOf(container) == null) return;
        chestlog$before = ChestLogHelper.count(container);
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void chestlog$return(int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        Map<String, Integer> before = chestlog$before;
        chestlog$before = null;
        if (before == null || !(player instanceof ServerPlayer serverPlayer)) return;
        if (!((Object) this instanceof ChestMenu menu)) return;

        Container container = menu.getContainer();
        Map<String, Integer> delta = ChestLogHelper.diff(before, ChestLogHelper.count(container));
        if (delta.isEmpty()) return;

        String key = ChestLogHelper.keyOf(container);
        if (key == null) return;
        chestlog$current = ChestLogManager.record(key, chestlog$current, serverPlayer.getName().getString(), delta);
    }
}
