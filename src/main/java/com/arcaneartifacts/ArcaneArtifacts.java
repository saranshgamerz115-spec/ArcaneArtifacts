
package com.arcaneartifacts;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class ArcaneArtifacts extends JavaPlugin implements Listener {

    private NamespacedKey artifactKey;
    private final Map<String, Long> cooldowns = new HashMap<>();

    private final String[] ids = {
        "wind", "light", "ocean", "feather", "flame",
        "miner", "leap", "shadow", "dolphin", "guardian",
        "harvest", "swift", "vision", "fortune", "arcane"
    };

    private final String[] names = {
        "Wind Charm", "Light Orb", "Ocean Heart",
        "Feather Charm", "Flame Core", "Miner's Eye",
        "Leap Stone", "Shadow Veil", "Dolphin Pearl",
        "Guardian Crystal", "Harvest Amulet", "Swift Boots",
        "Night Vision Lens", "Fortune Star", "Arcane Heart"
    };

    private final Material[] materials = {
        Material.FEATHER, Material.GLOWSTONE_DUST,
        Material.HEART_OF_THE_SEA, Material.PHANTOM_MEMBRANE,
        Material.BLAZE_POWDER, Material.DIAMOND_PICKAXE,
        Material.RABBIT_FOOT, Material.ENDER_EYE,
        Material.NAUTILUS_SHELL, Material.PRISMARINE_CRYSTALS,
        Material.GOLDEN_CARROT, Material.SUGAR,
        Material.SPYGLASS, Material.EMERALD,
        Material.AMETHYST_SHARD
    };

    @Override
    public void onEnable() {
        artifactKey = new NamespacedKey(this, "artifact_id");
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("ArcaneArtifacts enabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {

        if (!command.getName().equalsIgnoreCase("artifact")) {
            return false;
        }

        if (args.length != 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("Usage: /artifact give <player>");
            return true;
        }

        if (!sender.hasPermission("arcaneartifacts.admin")) {
            sender.sendMessage("You don't have permission.");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);

        if (target == null) {
            sender.sendMessage("Player not found or offline.");
            return true;
        }

        for (int i = 0; i < ids.length; i++) {
            target.getInventory().addItem(createArtifact(i));
        }

        sender.sendMessage("All 15 artifacts given to " + target.getName() + "!");
        return true;
    }

    private ItemStack createArtifact(int index) {
        ItemStack item = new ItemStack(materials[index]);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName("§d§l" + names[index]);
        meta.setLore(java.util.Arrays.asList(
            "§7A mysterious magical artifact.",
            "§eRight-click to activate!",
            "§8Cooldown: 30 seconds"
        ));

        meta.getPersistentDataContainer().set(
            artifactKey, PersistentDataType.STRING, ids[index]
        );

        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onArtifactUse(PlayerInteractEvent event) {
        Action action = event.getAction();

        if (action != Action.RIGHT_CLICK_AIR &&
            action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();

        if (item == null || !item.hasItemMeta()) return;

        String id = item.getItemMeta()
            .getPersistentDataContainer()
            .get(artifactKey, PersistentDataType.STRING);

        if (id == null) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        String cooldownKey = player.getUniqueId() + ":" + id;
        long now = System.currentTimeMillis();

        if (cooldowns.containsKey(cooldownKey) &&
            now < cooldowns.get(cooldownKey)) {
            long seconds = (cooldowns.get(cooldownKey) - now + 999) / 1000;
            player.sendMessage("§cWait " + seconds + " seconds!");
            return;
        }

        if (activate(player, id)) {
            cooldowns.put(cooldownKey, now + 30000);
            player.getWorld().spawnParticle(
                Particle.END_ROD,
                player.getLocation().add(0, 1, 0),
                25, 0.5, 0.7, 0.5, 0.02
            );
            player.playSound(
                player.getLocation(),
                Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                1.0f, 1.3f
            );
        }
    }

    private boolean activate(Player player, String id) {
        switch (id) {
            case "wind":
                return effect(player, PotionEffectType.SPEED, 15);
            case "light":
                return effect(player, PotionEffectType.NIGHT_VISION, 60);
            case "ocean":
                return effect(player, PotionEffectType.WATER_BREATHING, 45);
            case "feather":
                return effect(player, PotionEffectType.SLOW_FALLING, 20);
            case "flame":
                return effect(player, PotionEffectType.FIRE_RESISTANCE, 30);
            case "miner":
                return effect(player, PotionEffectType.HASTE, 30);
            case "leap":
                return effect(player, PotionEffectType.JUMP_BOOST, 20);
            case "shadow":
                return effect(player, PotionEffectType.INVISIBILITY, 10);
            case "dolphin":
                return effect(player, PotionEffectType.DOLPHINS_GRACE, 30);
            case "guardian":
                return effect(player, PotionEffectType.CONDUIT_POWER, 30);
            case "harvest":
                return effect(player, PotionEffectType.SATURATION, 5);
            case "swift":
                return effect(player, PotionEffectType.SPEED, 30);
            case "vision":
                return effect(player, PotionEffectType.NIGHT_VISION, 120);
            case "fortune":
                return effect(player, PotionEffectType.LUCK, 60);
            case "arcane":
                return effect(player, PotionEffectType.REGENERATION, 10);
            default:
                return false;
        }
    }

    private boolean effect(Player player, PotionEffectType type, int seconds) {
        player.addPotionEffect(new PotionEffect(
            type, seconds * 20, 1, false, true, true
        ));
        player.sendMessage("§dArtifact activated!");
        return true;
    }
}
