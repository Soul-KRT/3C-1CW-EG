package ru.cwcode.soul_krt.elementcraft.elementgacha.data;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import ru.cwcode.cwutils.collections.ExpiredSet;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.ingredient.SpinButtonIngredient;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonCreator;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.config.repository.RepositoryEntry;
import ru.cwcode.tkach.refreshmenu.inventory.ingredient.Ingredient;
import ru.cwcode.tkach.refreshmenu.inventory.shape.InventoryShape;

import java.time.Duration;
import java.util.*;

@Getter
public class Case implements RepositoryEntry<String> {
    private final String name;

    private final Set<String> rewards;

    private final Map<RewardRarity, Double> chances;

    @JsonProperty("spin-1-price")
    private final int spin1Price;

    @JsonProperty("spin-10-price")
    private final int spin10Price;

    @JsonProperty("require-key")
    private final boolean requireKey;

    @JsonProperty("pity-legendary")
    private final int pityLegendary;

    @JsonProperty("pity-mythical")
    private final int pityMythical;

    @JsonProperty("unique-rewards")
    private final boolean uniqueRewards;

    @JsonProperty("hologram-lines")
    private final List<String> hologramLines;

    private InventoryShape spinShape = InventoryShape.builder()
                                                     .name("<green>Крути!")
                                                     .chest(45)
                                                     .shape(
                                                         "#########",
                                                         "#III#XXX#",
                                                         "#III#XXX#",
                                                         "#III#XXX#",
                                                         "#########"
                                                     )
                                                     .build();

    private SpinButtonIngredient spinButtonIngredient = new SpinButtonIngredient(
        'I',
        (byte) -1,
        Ingredient.builder()
                  .type(Material.RED_STAINED_GLASS)
                  .name("Крутить 1 раз")
                  .description("Стоимость: <spin1price>")
                  .build(),

        Ingredient.builder()
                  .type(Material.RED_STAINED_GLASS)
                  .name("Крутить 10 раз")
                  .description("Стоимость: <spin10price>")
                  .build()
    );

    private final Set<Location> locations = new HashSet<>();

    private final transient ExpiredSet<Player> openers = new ExpiredSet<>();


    @JsonCreator
    public Case(
        @JsonProperty("name") String name,
        @JsonProperty("rewards") Set<String> rewards,
        @JsonProperty("chances") Map<RewardRarity, Double> chances,
        @JsonProperty("spin-1-price") int spin1Price,
        @JsonProperty("spin-10-price") int spin10Price,
        @JsonProperty("require-key") boolean requireKey,
        @JsonProperty("pity-legendary") int pityLegendary,
        @JsonProperty("pity-mythical") int pityMythical,
        @JsonProperty("unique-rewards") boolean uniqueRewards,
        @JsonProperty("hologram-lines") List<String> hologramLines
    ) {
        this.name = name;
        this.rewards = rewards;
        this.chances = chances;
        this.spin1Price = spin1Price;
        this.spin10Price = spin10Price;
        this.requireKey = requireKey;
        this.pityLegendary = pityLegendary;
        this.pityMythical = pityMythical;
        this.uniqueRewards = uniqueRewards;
        this.hologramLines = hologramLines;
    }

    public boolean isCase(Location location) {
        return locations.contains(location.toBlockLocation());
    }


    public void addLocation(Location location) {
        locations.add(location.toBlockLocation());
    }

    public void removeLocation(Location location) {
        locations.remove(location.toBlockLocation());
    }

    public Collection<Location> getLocations() {
        return Set.copyOf(locations);
    }

    public InventoryShape getSpinShape() {
        return spinShape.clone();
    }

    public SpinButtonIngredient getSpinButtonIngredient() {
        return spinButtonIngredient.clone();
    }

    public synchronized boolean isLocked(Player player) {
        return openers.isActive(player);
    }

    public synchronized void lock(Player player) {
        openers.setExpired(player, Duration.ofSeconds(30));
    }

    public synchronized void unlock(Player player) {
        openers.remove(player);
    }

    @Override
    public String getKey() {
        return getName();
    }
}
