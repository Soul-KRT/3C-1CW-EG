package ru.cwcode.soul_krt.elementcraft.elementgacha.config.integration;

import com.projectkorra.projectkorra.ability.Ability;
import lombok.Getter;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Config(path = "config/integration/abilities")
public class AbilitiesConfig extends ReloadableYmlConfig {
  @JsonProperty("rarity-string")
  private final Map<RewardRarity, String> rarityString = new EnumMap<>(RewardRarity.class) {{
    put(RewardRarity.LEGENDARY, "§6★★★★★");
    put(RewardRarity.MYTHICAL, "§6★★★★☆");
    put(RewardRarity.COMMON, "§6★★★☆☆");
  }};

  @JsonProperty("ability-rarity")
  private final Map<String, RewardRarity> abilityRarity = new LinkedHashMap<>() {{
    put("AirBlast", RewardRarity.LEGENDARY);
    put("ColorSwipe", RewardRarity.LEGENDARY);
    put("AirSwipe", RewardRarity.LEGENDARY);
    put("Dig", RewardRarity.LEGENDARY);
    put("ColorSlap", RewardRarity.LEGENDARY);
    put("CrystalPrison", RewardRarity.LEGENDARY);
    put("FireJet", RewardRarity.LEGENDARY);
    put("FireShots", RewardRarity.LEGENDARY);
    put("WaterSpout", RewardRarity.LEGENDARY);
    put("Torrent", RewardRarity.LEGENDARY);
    put("LavaFlux", RewardRarity.LEGENDARY);
    put("SonicVortex", RewardRarity.LEGENDARY);
    put("Extraction", RewardRarity.LEGENDARY);
    put("ColorScreen", RewardRarity.LEGENDARY);
    put("Paralyze", RewardRarity.LEGENDARY);
    put("RapidGrowth", RewardRarity.LEGENDARY);
    put("ElementSphere", RewardRarity.LEGENDARY);
    put("BloodRip", RewardRarity.LEGENDARY);
    put("FireSpray", RewardRarity.LEGENDARY);
    put("Alleviate", RewardRarity.LEGENDARY);
    put("Agility", RewardRarity.LEGENDARY);
    put("Shadow", RewardRarity.LEGENDARY);
    put("PowerfulSplash", RewardRarity.LEGENDARY);
    put("AirAgility", RewardRarity.MYTHICAL);
    put("AirCocoon", RewardRarity.MYTHICAL);
    put("Flatulate", RewardRarity.MYTHICAL);
    put("AirSpout", RewardRarity.MYTHICAL);
    put("EarthSurf", RewardRarity.MYTHICAL);
    put("EarthTunnel", RewardRarity.MYTHICAL);
    put("Bulldoze", RewardRarity.MYTHICAL);
    put("landLaunch", RewardRarity.MYTHICAL);
    put("RaiseEarth", RewardRarity.MYTHICAL);
    put("EarthGrab", RewardRarity.MYTHICAL);
    put("Catapult", RewardRarity.MYTHICAL);
    put("Blaze", RewardRarity.MYTHICAL);
    put("Combustion", RewardRarity.MYTHICAL);
    put("FireBreath", RewardRarity.MYTHICAL);
    put("FireBurst", RewardRarity.MYTHICAL);
    put("OctopusForm", RewardRarity.MYTHICAL);
    put("WaterArms", RewardRarity.MYTHICAL);
    put("Surge", RewardRarity.MYTHICAL);
    put("LavaFlow", RewardRarity.MYTHICAL);
    put("MagmaSlap", RewardRarity.MYTHICAL);
    put("SoundTherapy", RewardRarity.MYTHICAL);
    put("DiaphragmRoar", RewardRarity.MYTHICAL);
    put("MetalStrips", RewardRarity.MYTHICAL);
    put("Dodging", RewardRarity.MYTHICAL);
    put("NinjaStance", RewardRarity.MYTHICAL);
    put("RapidPunch", RewardRarity.MYTHICAL);
    put("Bola", RewardRarity.MYTHICAL);
    put("SpiritBeam", RewardRarity.MYTHICAL);
    put("Bloodbending", RewardRarity.MYTHICAL);
    put("BloodPuppet", RewardRarity.MYTHICAL);
    put("FireJab", RewardRarity.MYTHICAL);
    put("DragonsJet", RewardRarity.MYTHICAL);
    put("DragonsBolt", RewardRarity.MYTHICAL);
    put("WishfulThinking", RewardRarity.MYTHICAL);
    put("Enlightenment", RewardRarity.MYTHICAL);
    put("Shelter", RewardRarity.MYTHICAL);
    put("DarkAlliance", RewardRarity.MYTHICAL);
    put("Strike", RewardRarity.MYTHICAL);
    put("Intoxicate", RewardRarity.MYTHICAL);
    put("EnergyBlast", RewardRarity.MYTHICAL);
    put("EnergyHole", RewardRarity.MYTHICAL);
  }};

  private AbilitiesConfig() {
  }

  public String getRaritySting(RewardRarity rewardRarity) {
    return rarityString.get(rewardRarity);
  }

  public String getRaritySting(String abilityName) {
    return getRaritySting(getAbilityRarity(abilityName));
  }

  public String getRaritySting(Ability ability) {
    return getRaritySting(ability.getName());
  }

  public RewardRarity getAbilityRarity(String abilityName) {
    return abilityRarity.getOrDefault(abilityName, RewardRarity.COMMON);
  }

  public RewardRarity getAbilityRarity(Ability ability) {
    return getAbilityRarity(ability.getName());
  }

  public boolean hasRarity(String abilityName) {
    return abilityRarity.containsKey(abilityName);
  }

  public boolean hasRarity(Ability ability) {
    return hasRarity(ability.getName());
  }

  @Override
  public boolean saveAllEnabled() {
    return false;
  }
}
