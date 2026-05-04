package ru.florestdev.antiBot;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.concurrent.ThreadLocalRandom;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class AntiBot extends JavaPlugin implements Listener {

    private final Set<UUID> checkingPlayers = new HashSet<>();
    private final String guiTitle = "Подтвердите, что вы не бот";

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("AntiBot включен. Боты не пройдут!");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        openVerificationGui(player);

        // Добавляем в список проверяемых
        checkingPlayers.add(player.getUniqueId());

        // Таймер на 20 секунд (20 тиков * 20 секунд = 400 тиков)
        new BukkitRunnable() {
            @Override
            public void run() {
                if (checkingPlayers.contains(player.getUniqueId())) {
                    player.kickPlayer("§cВы не успели пройти проверку за 20 секунд!");
                    checkingPlayers.remove(player.getUniqueId());
                }
            }
        }.runTaskLater(this, 400L);
    }

    private void openVerificationGui(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, guiTitle);

        // 1. Создаем "заполнитель" для фона
        ItemStack decoration = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta decMeta = decoration.getItemMeta();
        if (decMeta != null) {
            decMeta.setDisplayName("§7???");
            decoration.setItemMeta(decMeta);
        }

        // 2. Заполняем весь инвентарь фоном
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, decoration);
        }

        // 3. Создаем кнопку подтверждения
        ItemStack greenConcrete = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta meta = greenConcrete.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§aЯ не бот (Нажми сюда)");
            greenConcrete.setItemMeta(meta);
        }

        // 4. Ставим кнопку в случайный слот (перезаписывая фон)
        int randomSlot = ThreadLocalRandom.current().nextInt(inv.getSize());
        inv.setItem(randomSlot, greenConcrete);

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(guiTitle)) return;

        event.setCancelled(true); // Запрещаем забирать предметы

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();

        if (clickedItem != null && clickedItem.getType() == Material.LIME_CONCRETE) {
            checkingPlayers.remove(player.getUniqueId());
            player.closeInventory();
            player.sendMessage("§aПроверка пройдена! Приятной игры.");
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();

        // Если игрок закрыл инвентарь (Esc), находясь в списке на проверку — кикаем
        if (checkingPlayers.contains(player.getUniqueId())) {
            // Используем scheduler, чтобы избежать ошибок при закрытии инвентаря в событии закрытия
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline() && checkingPlayers.contains(player.getUniqueId())) {
                        player.kickPlayer("§cНельзя закрывать меню проверки!");
                        checkingPlayers.remove(player.getUniqueId());
                    }
                }
            }.runTask(this);
        }
    }
}