package id.my.javrocksmp.vanilla.blast;

import id.my.javrocksmp.vanilla.JavRockVanillaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.view.AnvilView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.loot.LootTables;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public final class BlastEnchantManager implements Listener {

    private final JavRockVanillaPlugin plugin;
    private final Set<UUID> activeBreakers = new HashSet<>();
    private final Random random = new Random();

    public BlastEnchantManager(JavRockVanillaPlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack createBlastBook() {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK, 1);
        ItemMeta meta = book.getItemMeta();
        meta.displayName(Component.text("Enchanted Book: Blast 3x3", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Combine with a Pickaxe in an Anvil.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
        ));
        meta.setCustomModelData(plugin.getConfig().getInt("blast-enchant.book-custom-model-data", 1001));
        meta.getPersistentDataContainer().set(plugin.getBlastBookKey(), PersistentDataType.BYTE, (byte) 1);
        book.setItemMeta(meta);
        return book;
    }

    public boolean isBlastBook(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(plugin.getBlastBookKey(), PersistentDataType.BYTE);
    }

    public boolean hasBlastTool(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(plugin.getBlastToolKey(), PersistentDataType.BYTE);
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!plugin.getConfig().getBoolean("blast-enchant.enabled", true)) return;
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getFirstItem();
        ItemStack second = inv.getSecondItem();
        if (first == null || second == null) return;
        if (!first.getType().name().endsWith("_PICKAXE")) return;
        if (!isBlastBook(second)) return;

        ItemStack result = first.clone();
        ItemMeta meta = result.getItemMeta();
        meta.getPersistentDataContainer().set(plugin.getBlastToolKey(), PersistentDataType.BYTE, (byte) 1);
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(Component.text("Blast I (3x3)", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        result.setItemMeta(meta);

        event.setResult(result);
        if (event.getView() instanceof AnvilView anvilView) {
            anvilView.setRepairCost(plugin.getConfig().getInt("blast-enchant.anvil-xp-cost", 5));
        }
    }

    @EventHandler
    public void onLootGenerate(LootGenerateEvent event) {
        if (!plugin.getConfig().getBoolean("blast-enchant.enabled", true)) return;
        if (event.getLootTable() == null) return;
        var key = event.getLootTable().getKey();
        double chance = -1;
        if (key.equals(LootTables.ANCIENT_CITY.getKey())) {
            chance = plugin.getConfig().getDouble("blast-enchant.loot-chance-ancient-city", 0.22);
        } else if (key.equals(LootTables.WOODLAND_MANSION.getKey())) {
            chance = plugin.getConfig().getDouble("blast-enchant.loot-chance-mansion", 0.25);
        }
        if (chance > 0 && random.nextDouble() < chance) {
            event.getLoot().add(createBlastBook());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (activeBreakers.contains(player.getUniqueId())) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!hasBlastTool(tool)) return;

        Block center = event.getBlock();
        activeBreakers.add(player.getUniqueId());
        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block b = center.getRelative(dx, dy, dz);
                        if (b.getType().isAir() || b.getType().getHardness() < 0) continue;
                        if (b.getType() == Material.BEDROCK) continue;
                        b.breakNaturally(tool);
                    }
                }
            }
        } finally {
            activeBreakers.remove(player.getUniqueId());
        }
    }
}
