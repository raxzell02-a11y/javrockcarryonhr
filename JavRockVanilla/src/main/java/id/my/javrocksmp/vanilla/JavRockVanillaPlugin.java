package id.my.javrocksmp.vanilla;

import id.my.javrocksmp.vanilla.backpack.BackpackManager;
import id.my.javrocksmp.vanilla.blast.BlastEnchantManager;
import id.my.javrocksmp.vanilla.creeper.CreeperGuardListener;
import id.my.javrocksmp.vanilla.stack.VirtualStackManager;
import id.my.javrocksmp.vanilla.waystone.WaystoneManager;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class JavRockVanillaPlugin extends JavaPlugin {

    private static JavRockVanillaPlugin instance;

    private NamespacedKey virtualCountKey;
    private NamespacedKey blastBookKey;
    private NamespacedKey blastToolKey;
    private NamespacedKey waystoneKey;
    private NamespacedKey backpackIdKey;

    private VirtualStackManager stackManager;
    private WaystoneManager waystoneManager;
    private BackpackManager backpackManager;
    private BlastEnchantManager blastEnchantManager;

    public static JavRockVanillaPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.virtualCountKey = new NamespacedKey(this, "virtual_count");
        this.blastBookKey = new NamespacedKey(this, "blast_book");
        this.blastToolKey = new NamespacedKey(this, "blast_3x3");
        this.waystoneKey = new NamespacedKey(this, "waystone_item");
        this.backpackIdKey = new NamespacedKey(this, "backpack_id");

        this.stackManager = new VirtualStackManager(this);
        this.waystoneManager = new WaystoneManager(this);
        this.backpackManager = new BackpackManager(this);
        this.blastEnchantManager = new BlastEnchantManager(this);

        Bukkit.getPluginManager().registerEvents(new CreeperGuardListener(this), this);
        Bukkit.getPluginManager().registerEvents(stackManager, this);
        Bukkit.getPluginManager().registerEvents(waystoneManager, this);
        Bukkit.getPluginManager().registerEvents(backpackManager, this);
        Bukkit.getPluginManager().registerEvents(blastEnchantManager, this);

        waystoneManager.loadWaystones();
        waystoneManager.registerRecipes();
        backpackManager.loadBackpacks();
        backpackManager.registerRecipe();

        getLogger().info("JavRockVanilla enabled for Paper 1.21.11!");
    }

    @Override
    public void onDisable() {
        if (waystoneManager != null) {
            waystoneManager.saveWaystones();
        }
        if (backpackManager != null) {
            backpackManager.saveBackpacks();
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!command.getName().equalsIgnoreCase("javrockvanilla")) return false;
        if (!sender.isOp() && !sender.hasPermission("javrockvanilla.admin")) {
            sender.sendMessage("§cNo permission.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§b/jrv reload | givebook <player> | givebackpack <player> | givewaystone <player>");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "reload" -> {
                reloadConfig();
                waystoneManager.loadWaystones();
                backpackManager.loadBackpacks();
                sender.sendMessage("§aJavRockVanilla config reloaded.");
            }
            case "givebook" -> {
                Player target = args.length > 1 ? Bukkit.getPlayer(args[1]) : (sender instanceof Player p ? p : null);
                if (target != null) target.getInventory().addItem(blastEnchantManager.createBlastBook());
            }
            case "givebackpack" -> {
                Player target = args.length > 1 ? Bukkit.getPlayer(args[1]) : (sender instanceof Player p ? p : null);
                if (target != null) target.getInventory().addItem(backpackManager.createBackpackItem());
            }
            case "givewaystone" -> {
                Player target = args.length > 1 ? Bukkit.getPlayer(args[1]) : (sender instanceof Player p ? p : null);
                if (target != null) target.getInventory().addItem(waystoneManager.createWaystoneItem());
            }
            default -> sender.sendMessage("§cUnknown subcommand.");
        }
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("reload", "givebook", "givebackpack", "givewaystone");
        }
        return List.of();
    }

    public NamespacedKey getVirtualCountKey() { return virtualCountKey; }
    public NamespacedKey getBlastBookKey() { return blastBookKey; }
    public NamespacedKey getBlastToolKey() { return blastToolKey; }
    public NamespacedKey getWaystoneKey() { return waystoneKey; }
    public NamespacedKey getBackpackIdKey() { return backpackIdKey; }

    public VirtualStackManager getStackManager() { return stackManager; }
    public WaystoneManager getWaystoneManager() { return waystoneManager; }
    public BackpackManager getBackpackManager() { return backpackManager; }
    public BlastEnchantManager getBlastEnchantManager() { return blastEnchantManager; }
}
