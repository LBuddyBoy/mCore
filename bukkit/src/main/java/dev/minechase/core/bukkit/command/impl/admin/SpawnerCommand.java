package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

@CommandAlias("spawner")
@CommandPermission("core.command.spawner")
public class SpawnerCommand extends BaseCommand {

    @Default
    @CommandCompletion("@living-entities")
    public void spawner(Player sender, @Name("type") String type) {
        EntityType entityType = EntityType.valueOf(type.toUpperCase());
        ItemStack stack = new ItemStack(Material.SPAWNER);
        BlockStateMeta blockStateMeta = (BlockStateMeta) stack.getItemMeta();

        if (blockStateMeta != null && blockStateMeta.getBlockState() instanceof CreatureSpawner spawner) {
            spawner.setSpawnedType(entityType);
            blockStateMeta.setBlockState(spawner);
            stack.setItemMeta(blockStateMeta);
        }

        sender.getInventory().addItem(stack);

    }

    @Subcommand("give")
    public void spawnerGive(Player sender, @Name("player") OnlinePlayer target, @Name("type") String type) {
        EntityType entityType = EntityType.valueOf(type.toUpperCase());
        ItemStack stack = new ItemStack(Material.SPAWNER);
        BlockStateMeta blockStateMeta = (BlockStateMeta) stack.getItemMeta();

        if (blockStateMeta != null && blockStateMeta.getBlockState() instanceof CreatureSpawner spawner) {
            spawner.setSpawnedType(entityType);
            blockStateMeta.setBlockState(spawner);
            stack.setItemMeta(blockStateMeta);
        }

        target.getPlayer().getInventory().addItem(stack);
    }
}
