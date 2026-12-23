package id.my.javrocksmp.vanilla.creeper;

import id.my.javrocksmp.vanilla.JavRockVanillaPlugin;
import org.bukkit.entity.Creeper;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExplodeEvent;

public final class CreeperGuardListener implements Listener {

    private final JavRockVanillaPlugin plugin;

    public CreeperGuardListener(JavRockVanillaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCreeperExplode(EntityExplodeEvent event) {
        if (!plugin.getConfig().getBoolean("creeper.prevent-block-damage-all-worlds", true)) {
            return;
        }
        if (event.getEntity() instanceof Creeper) {
            event.blockList().clear();
            event.setYield(0f);
        }
    }
}
