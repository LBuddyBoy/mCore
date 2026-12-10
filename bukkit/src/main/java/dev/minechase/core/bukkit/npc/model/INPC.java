package dev.minechase.core.bukkit.npc.model;

import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface INPC {

    /**
     * Default range (in blocks) players need to be within to see an NPC.
     */
    double DEFAULT_VIEW_DISTANCE = 48.0D;

    /**
     * Default per-player click cooldown in milliseconds.
     */
    long DEFAULT_CLICK_COOLDOWN = 1_000L;

    String getName();
    UUID getUniqueId();
    int getId();
    String getWorld();
    Location getSpawnLocation();
    String getSkinTexture();
    String getSkinSignature();
    String getRightClickCommand();
    List<String> getHologramLines();
    void spawnNPC();
    void despawnNPC();
    void updateNPC(Player viewer);
    void showNPC(Player viewer);
    void hideNPC(Player viewer);
    NPCHologram getHologram();
    ItemStack[] getEquipment();
    ItemStack[] getHeldItems();
    boolean isSpawned();

    /**
     * Players (by uuid) this NPC is currently shown to. Maintained by the NPC tracker task,
     * which shows/hides the NPC as players move in and out of {@link #getViewDistance()}.
     */
    Set<UUID> getShownTo();

    /**
     * @return the online players the NPC is currently shown to
     */
    default List<Player> getViewers() {
        List<Player> viewers = new ArrayList<>();

        for (UUID uuid : this.getShownTo()) {
            Player player = Bukkit.getPlayer(uuid);

            if (player != null) viewers.add(player);
        }

        return viewers;
    }

    /**
     * Click actions, in the order they run. The default keeps old NPCs that only have a right click command working.
     */
    default List<NPCAction> getActions() {
        List<NPCAction> actions = new ArrayList<>();
        String command = this.getRightClickCommand();

        if (command != null && !command.isEmpty()) {
            actions.add(new NPCAction(NPCAction.ClickTrigger.RIGHT, NPCAction.ActionType.PLAYER_COMMAND, command));
        }

        return actions;
    }

    default NPCLooks getLooks() {
        return new NPCLooks();
    }

    /**
     * Permission needed to use this NPC's click actions, empty for none.
     */
    default String getClickPermission() {
        return "";
    }

    default long getClickCooldown() {
        return DEFAULT_CLICK_COOLDOWN;
    }

    /**
     * Whether the NPC turns its head to look at nearby players.
     */
    default boolean isLookClose() {
        return false;
    }

    /**
     * @return view distance in blocks, 0 or less for the whole world
     */
    default double getViewDistance() {
        return DEFAULT_VIEW_DISTANCE;
    }

    /**
     * Where the hologram sits; accounts for the NPC's scale and hologram height setting.
     */
    default Location getHologramLocation() {
        Location location = this.getSpawnLocation();
        NPCLooks looks = this.getLooks();

        return new Location(
                location.getWorld(),
                location.getX(),
                location.getY() - NPCHologram.HOLOGRAM_OFFSET + (1.8D * (looks.getScale() - 1.0D)) + looks.getHologramHeight(),
                location.getZ()
        );
    }

    default ItemStack getMainHandItem() {
        return this.getHeldItems()[0];
    }

    default ItemStack getOffHandItem() {
        return this.getHeldItems()[1];
    }

    default ItemStack getHelmet() {
        return this.getEquipment()[0];
    }

    default ItemStack getChestplate() {
        return this.getEquipment()[1];
    }

    default ItemStack getLeggings() {
        return this.getEquipment()[2];
    }

    default ItemStack getBoots() {
        return this.getEquipment()[3];
    }

    default void onEntityAttack(Player attacker) {

    }

    default void onEntityCreate(NPCEntity entity) {

    }

    default void delete() {
        CorePlugin.getInstance().getNpcHandler().getNpcs().remove(this.getName());

        if (!this.isSpawned()) return;

        CorePlugin.getInstance().getNpcHandler().getNpcById().remove(this.getId());

        this.getHologram().delete();
        this.despawnNPC();
    }

    default void updateNPC() {
        this.getViewers().forEach(this::updateNPC);
    }

    default void showNPC() {
        this.getViewers().forEach(this::showNPC);
    }

    default void hideNPC() {
        this.getViewers().forEach(this::hideNPC);
    }

}
