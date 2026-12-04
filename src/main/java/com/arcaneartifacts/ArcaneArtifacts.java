package com.arcaneartifacts;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

public final class ArcaneArtifacts extends JavaPlugin implements Listener, TabExecutor {
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private NamespacedKey artifactKey;

    private record Artifact(String id, String name, Material base, int model, String ability, int cooldown) {}
    private final List<Artifact> artifacts = List.of(
        new Artifact("wayfinder", "Wayfinder Compass", Material.COMPASS, 1, "Return safely to world spawn", 90),
        new Artifact("skyglass", "Skyglass Feather", Material.FEATHER, 2, "Gain a short burst of safe, controlled flight", 120),
        new Artifact("mender", "Mender's Bloom", Material.POPPY, 3, "Restore health and remove common negative effects", 90),
        new Artifact("tidecaller", "Tidecaller Shell", Material.NAUTILUS_SHELL, 4, "Breathe and move freely underwater", 150),
        new Artifact("groveheart", "Groveheart Seed", Material.WHEAT_SEEDS, 5, "Encourage nearby crops to grow", 75),
        new Artifact("echo_lantern", "Echo Lantern", Material.LANTERN, 6, "Reveal nearby points of interest with particles", 60),
        new Artifact("recall_stone", "Recall Stone", Material.AMETHYST_SHARD, 7, "Return to your saved safe location", 120),
        new Artifact("hearth_charm", "Hearth Charm", Material.FIRE_CHARGE, 8, "Gain temporary fire and fall protection", 150),
        new Artifact("builder_prism", "Builder's Prism", Material.PRISMARINE_CRYSTALS, 9, "Receive a temporary supply of building blocks", 90),
        new Artifact("companion_bell", "Companion Bell", Material.BELL, 10, "Call a friendly Allay companion", 180)
    );

    @Override public void onEnable() {
        artifactKey = new NamespacedKey(this, "artifact_id");
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("arcane")).setExecutor(this);
        Objects.requireNonNull(getCommand("arcane")).setTabCompleter(this);
        registerRecipes();
        getLogger().info("ArcaneArtifacts enabled. Use /arcane help.");
    }

    private ItemStack makeArtifact(Artifact a) {
        ItemStack item = new ItemStack(a.base());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + a.name());
        meta.setLore(List.of(
            ChatColor.GRAY + a.ability(),
            ChatColor.DARK_PURPLE + "Arcane Artifact",
            ChatColor.YELLOW + "Right-click to activate",
            ChatColor.DARK_GRAY + "Cooldown: " + a.cooldown() + "s"
        ));
        meta.setItemModel(new NamespacedKey(this, a.id()));
        meta.getPersistentDataContainer().set(artifactKey, PersistentDataType.STRING, a.id());
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    private Artifact byId(String id) {
        return artifacts.stream().filter(a -> a.id().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private Artifact heldArtifact(Player p) {
        ItemStack item = p.getInventory().getItemInMainHand();
        if (item == null || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer().get(artifactKey, PersistentDataType.STRING);
        return id == null ? null : byId(id);
    }

    @EventHandler public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = event.getPlayer();
        Artifact a = heldArtifact(p);
        if (a == null) return;
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        long ready = cooldowns.getOrDefault(p.getUniqueId(), Map.of()).getOrDefault(a.id(), 0L);
        if (ready > now) {
            p.sendMessage(ChatColor.GRAY + "That artifact is ready in " + ((ready - now + 999) / 1000) + "s.");
            return;
        }
        boolean used = activate(p, a);
        if (used) {
            cooldowns.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>()).put(a.id(), now + a.cooldown() * 1000L);
            p.sendMessage(ChatColor.LIGHT_PURPLE + a.name() + ChatColor.GRAY + " activated.");
            p.getWorld().playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
        }
    }

    private boolean activate(Player p, Artifact a) {
        Location loc = p.getLocation();
        switch (a.id()) {
            case "wayfinder" -> {
                Location spawn = p.getWorld().getSpawnLocation().clone().add(0.5, 0, 0.5);
                if (!safe(spawn)) { p.sendMessage(ChatColor.RED + "The spawn location is not safe right now."); return false; }
                p.teleport(spawn); return true;
            }
            case "skyglass" -> {
                p.setAllowFlight(true); p.setFlying(true);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 20 * 12, 0, true, true, true));
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (p.isOnline() && p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) {
                        p.setFlying(false); p.setAllowFlight(false);
                    }
                }, 20L * 8);
                return true;
            }
            case "mender" -> {
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 6.0));
                p.setFoodLevel(Math.min(20, p.getFoodLevel() + 6));
                for (PotionEffectType type : List.of(PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS))
                    p.removePotionEffect(type);
                p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc.add(0, 1, 0), 24, 0.5, 0.7, 0.5, 0.02);
                return true;
            }
            case "tidecaller" -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 20 * 45, 0, true, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 20 * 45, 0, true, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 45, 0, true, false, true));
                return true;
            }
            case "groveheart" -> {
                int changed = 0;
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y <= 1; y++) {
                    Block b = loc.clone().add(x, y, z).getBlock();
                    if (b.getType() == Material.WHEAT || b.getType() == Material.CARROTS || b.getType() == Material.POTATOES ||
                        b.getType() == Material.BEETROOTS || b.getType() == Material.NETHER_WART) {
                        b.applyBoneMeal(BlockFace.UP); changed++;
                    }
                }
                if (changed == 0) p.sendMessage(ChatColor.GRAY + "No nearby crops were ready for a little magic.");
                return true;
            }
            case "echo_lantern" -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 30, 0, true, false, true));
                for (int x = -8; x <= 8; x += 2) for (int z = -8; z <= 8; z += 2) {
                    Location point = loc.clone().add(x, 0.2, z);
                    if (point.getBlock().getType().isSolid() && point.clone().add(0, 1, 0).getBlock().isPassable())
                        p.spawnParticle(Particle.END_ROD, point.add(0, 1, 0), 1, 0, 0.1, 0, 0);
                }
                return true;
            }
            case "recall_stone" -> {
                Location saved = p.getRespawnLocation();
                if (saved == null || !saved.getWorld().equals(p.getWorld())) {
                    p.sendMessage(ChatColor.GRAY + "Set a bed or respawn anchor in this world first."); return false;
                }
                Location target = saved.clone().add(0.5, 0, 0.5);
                if (!safe(target)) { p.sendMessage(ChatColor.RED + "Your respawn point is not safe to teleport to."); return false; }
                p.teleport(target); return true;
            }
            case "hearth_charm" -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 45, 0, true, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 20 * 15, 0, true, true, true));
                return true;
            }
            case "builder_prism" -> {
                ItemStack blocks = new ItemStack(Material.SCAFFOLDING, 16);
                HashMap<Integer, ItemStack> leftovers = p.getInventory().addItem(blocks);
                leftovers.values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
                return true;
            }
            case "companion_bell" -> {
                Allay allay = p.getWorld().spawn(loc.clone().add(1, 0, 0), Allay.class);
                allay.setCustomName(ChatColor.AQUA + p.getName() + "'s Arcane Companion");
                allay.setCustomNameVisible(true);
                allay.setCanPickupItems(false);
                allay.setPersistent(false);
                allay.setRemoveWhenFarAway(true);
                Bukkit.getScheduler().runTaskLater(this, () -> { if (allay.isValid()) allay.remove(); }, 20L * 60 * 5);
                return true;
            }
        }
        return false;
    }

    private boolean safe(Location l) {
        if (l.getWorld() == null) return false;
        Block feet = l.getBlock(), head = l.clone().add(0, 1, 0).getBlock(), floor = l.clone().subtract(0, 1, 0).getBlock();
        return feet.isPassable() && head.isPassable() && floor.getType().isSolid() && !floor.isLiquid();
    }

    private void registerRecipes() {
        // High-tier ingredients are intentionally required; each recipe produces one bound artifact.
        String[][] shapes = {
            {" E ", "CEC", " S "}, {" F ", "AGA", " F "}, {" R ", "GNG", " R "},
            {" P ", "SCS", " P "}, {" S ", "GAG", " S "}, {" L ", "ESE", " L "},
            {" O ", "AEA", " O "}, {" M ", "GNG", " M "}, {" P ", "SAS", " P "}, {" B ", "AEA", " B "}
        };
        Material[][] ingredients = {
            {Material.ENDER_EYE,Material.COMPASS,Material.NETHER_STAR,Material.ECHO_SHARD},
            {Material.PHANTOM_MEMBRANE,Material.FEATHER,Material.AMETHYST_SHARD,Material.GHAST_TEAR},
            {Material.POPPY,Material.GOLDEN_APPLE,Material.NETHER_STAR,Material.GLOW_BERRIES},
            {Material.PRISMARINE_SHARD,Material.NAUTILUS_SHELL,Material.HEART_OF_THE_SEA,Material.PRISMARINE_CRYSTALS},
            {Material.WHEAT,Material.GOLDEN_CARROT,Material.AMETHYST_SHARD,Material.MOSS_BLOCK},
            {Material.LANTERN,Material.END_ROD,Material.ECHO_SHARD,Material.GLOWSTONE},
            {Material.OBSIDIAN,Material.AMETHYST_SHARD,Material.ENDER_EYE,Material.CRYING_OBSIDIAN},
            {Material.MAGMA_CREAM,Material.GHAST_TEAR,Material.NETHER_STAR,Material.BLAZE_POWDER},
            {Material.PRISMARINE_CRYSTALS,Material.AMETHYST_SHARD,Material.AMETHYST_BLOCK,Material.QUARTZ_BLOCK},
            {Material.BELL,Material.AMETHYST_SHARD,Material.ECHO_SHARD,Material.BREEZE_ROD}
        };
        for (int i = 0; i < artifacts.size(); i++) {
            Artifact a = artifacts.get(i);
            NamespacedKey key = new NamespacedKey(this, "recipe_" + a.id());
            ShapedRecipe recipe = new ShapedRecipe(key, makeArtifact(a));
            recipe.shape("ABC", "DED", "FGH");
            // Distinct, expensive ingredients; shaped pattern is kept explicit for survival progression.
            Material[] mats = ingredients[i];
            recipe.setIngredient('A', new RecipeChoice.MaterialChoice(mats[0]));
            recipe.setIngredient('B', new RecipeChoice.MaterialChoice(mats[1]));
            recipe.setIngredient('C', new RecipeChoice.MaterialChoice(mats[2]));
            recipe.setIngredient('D', new RecipeChoice.MaterialChoice(mats[3]));
            recipe.setIngredient('E', Material.DIAMOND_BLOCK);
            recipe.setIngredient('F', Material.GOLD_BLOCK);
            recipe.setIngredient('G', Material.AMETHYST_BLOCK);
            recipe.setIngredient('H', Material.NETHERITE_INGOT);
            Bukkit.addRecipe(recipe);
        }
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "ArcaneArtifacts " + ChatColor.GRAY + "— /arcane list | /arcane give <player> <artifact>");
            return true;
        }
        if (args[0].equalsIgnoreCase("list")) {
            artifacts.forEach(a -> sender.sendMessage(ChatColor.LIGHT_PURPLE + a.id() + ChatColor.GRAY + " — " + a.name() + ChatColor.DARK_GRAY + " (" + a.ability() + ")"));
            return true;
        }
        if (args[0].equalsIgnoreCase("give") && sender.hasPermission("arcaneartifacts.admin") && args.length >= 3) {
            Player target = Bukkit.getPlayerExact(args[1]);
            Artifact a = byId(args[2]);
            if (target == null || a == null) { sender.sendMessage(ChatColor.RED + "Player or artifact not found. Use /arcane list."); return true; }
            target.getInventory().addItem(makeArtifact(a)).values().forEach(i -> target.getWorld().dropItemNaturally(target.getLocation(), i));
            sender.sendMessage(ChatColor.GREEN + "Gave " + a.name() + " to " + target.getName() + ".");
            return true;
        }
        sender.sendMessage(ChatColor.RED + "No permission or invalid command. Use /arcane help.");
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("help", "list", "give");
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) return artifacts.stream().map(Artifact::id).toList();
        return Collections.emptyList();
    }
}
