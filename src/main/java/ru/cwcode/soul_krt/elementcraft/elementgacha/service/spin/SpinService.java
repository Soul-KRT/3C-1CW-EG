package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.cwcode.cwutils.collections.CollectionUtils;
import ru.cwcode.soul_krt.elementcraft.elementgacha.ElementGacha;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.Messages;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.*;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.CaseOpenEvent;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.RarityRandomEvent;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.RewardRandomEvent;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.RewardsMenu;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.RewardRepository;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.AnimationService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeyService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkService;
import ru.cwcode.tkach.locale.MessageArr;
import ru.cwcode.tkach.locale.Placeholder;
import ru.cwcode.tkach.minedi.annotation.Service;
import ru.cwcode.tkach.refreshmenu.MenuManager;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class SpinService implements Listener {
    private final Map<String, Map<String, List<SpinHistory>>> spinsHistoryCache = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Pity>> spinsCache = new ConcurrentHashMap<>();
    private SpinSqlService spinSqlService;
    private SparkService sparkService;
    private KeyService keyService;
    private AnimationService animationService;
    private MenuManager menuManager;
    private CaseRepository caseRepository;
    private RewardRepository rewardRepository;
    private Messages messages;
    private ElementGacha elementGacha;

    @Getter
    @Setter
    private int additionalDays = 0;

    private SpinService() {
    }

    public Map<String, List<SpinHistory>> getSpinsHistoryCache(Player player) {
        return Collections.unmodifiableMap(spinsHistoryCache.getOrDefault(player.getName(), Collections.emptyMap()));
    }

    public List<SpinHistory> getSpinsHistoryCache(Player player, Case caseImpl) {
        return Collections.unmodifiableList(getSpinsHistoryCache(player).getOrDefault(caseImpl.getKey(), Collections.emptyList()));
    }

    public void updateSpinsCache(Player player) {
        spinSqlService.getSpinsByCases(player.getName()).thenAccept(spinsByCase -> {
            spinsByCase.forEach((caseName, spinHistory) -> caseRepository.get(caseName).ifPresent(caseInst -> {
                Pity pity = computePityFromHistory(caseInst, spinHistory.stream().map(SpinHistory::rewardName).toList());
                spinsHistoryCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                                 .put(caseName, spinHistory);
                spinsCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                          .put(caseName, pity);
            }));
        });
    }

    public void spin1(Player player, Case caseImpl, Block caseBlock) {
        spin(player, caseImpl, caseBlock, 1);
    }

    public void spin10(Player player, Case caseImpl, Block caseBlock) {
        spin(player, caseImpl, caseBlock, 10);
    }

    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        updateSpinsCache(event.getPlayer());
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        spinsHistoryCache.remove(event.getPlayer().getName());
        spinsCache.remove(event.getPlayer().getName());
    }

    @ru.cwcode.tkach.minedi.extension.paper.placeholder.Placeholder(name = "spins-left")
    private String getSpinsLeft(OfflinePlayer offlinePlayer, String caseName, String rewardType) {
        if (offlinePlayer == null || !offlinePlayer.isOnline()) return "~";

        RewardRarity type;
        try {
            type = RewardRarity.valueOf(rewardType);
        } catch (IllegalArgumentException ignored) {
            return "~";
        }

        Case caseInst = caseRepository.get(caseName).orElse(null);
        if (caseInst == null) return "case is null";

        int defaultPity = ((type == RewardRarity.LEGENDARY) ? caseInst.getPityLegendary() : caseInst.getPityMythical());

        Map<String, Pity> perCase = spinsCache.get(offlinePlayer.getName());
        if (perCase == null) return String.valueOf(defaultPity);

        Pity pity = perCase.get(caseName);
        if (pity == null) return String.valueOf(defaultPity);

        return String.valueOf((type == RewardRarity.LEGENDARY ? pity.toLegendary() : pity.toMythical()));
    }

    private void spin(Player player, Case caseImpl, Block caseBlock, int spinsCount) {
        SpinCost cost = SpinCost.of(caseImpl, spinsCount);

        if (!hasEnoughResources(player, caseImpl, cost)) return;

        caseImpl.lock(player);

        spinSqlService.getSpins(player, caseImpl)
                      .thenCompose(spinHistory -> {
                          PreparedSpin prepared = prepareSpin(player, caseImpl, spinsCount, spinHistory);
                          if (prepared == null) {
                              caseImpl.unlock(player);
                              return CompletableFuture.completedFuture(null);
                          }

                          return takePayment(player, caseImpl, cost)
                              .thenCompose(paid -> {
                                  if (!paid) {
                                      caseImpl.unlock(player);
                                      return CompletableFuture.completedFuture(null);
                                  }

                                  return animationService.run(player, caseBlock)
                                                         .thenRun(() -> {
                                                             long date = System.currentTimeMillis() + additionalDays * 24L * 60L * 60L * 1000L;
                                                             spinSqlService.insertSpins(player, caseImpl, prepared.rewards(), date);

                                                             Bukkit.getScheduler().runTask(elementGacha, () -> {
                                                                 List<RewardIngredient> rewardIngredients = new ArrayList<>();

                                                                 Set<String> uniqueRewards = prepared.uniqueRewards();

                                                                 List<Reward> sortedRewards = new ArrayList<>(prepared.rewards());
                                                                 sortedRewards.sort(Comparator.comparingInt(x -> x.getType().ordinal()));

                                                                 for (Reward reward : sortedRewards) {
                                                                     boolean repeat = uniqueRewards.contains(reward.getKey());

                                                                     rewardIngredients.add(new RewardIngredient(player, reward, repeat));

                                                                     reward.give(player, repeat);

                                                                     uniqueRewards.add(reward.getKey());
                                                                 }

                                                                 menuManager.open(new RewardsMenu(rewardIngredients), player);


                                                                 spinsHistoryCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                                                                                  .computeIfAbsent(caseImpl.getKey(), __ -> new ArrayList<>())
                                                                                  .addAll(
                                                                                      prepared.rewards.stream()
                                                                                                      .map(reward -> new SpinHistory(
                                                                                                          caseImpl.getKey(),
                                                                                                          reward.getName(),
                                                                                                          date)
                                                                                                      )
                                                                                                      .toList()
                                                                                  );
                                                                 spinsCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                                                                           .put(caseImpl.getKey(), prepared.pityAfter());

                                                                 new CaseOpenEvent(player, caseImpl, prepared.rewards()).callEvent();
                                                                 caseImpl.unlock(player);
                                                             });
                                                         });
                              });
                      })
                      .exceptionally(throwable -> {
                          caseImpl.unlock(player);
                          System.out.println(throwable.getMessage());
                          throwable.printStackTrace();
                          return null;
                      });
    }

    private boolean hasEnoughResources(Player player, Case caseImpl, SpinCost cost) {
        if (caseImpl.isRequireKey()) {
            Map<String, Integer> keys = keyService.getCachedKeys(player);
            int keysCount = keys.getOrDefault(caseImpl.getKey(), 0);
            if (keysCount < cost.keys()) {
                messages.no_keys.send(player);
                return false;
            }
            return true;
        }

        if (sparkService.getCachedSparks(player) < cost.sparks()) {
            messages.no_sparks.send(player, Placeholder.add("sparks", cost.sparks()));
            return false;
        }

        return true;
    }

    private CompletableFuture<Boolean> takePayment(Player player, Case caseImpl, SpinCost cost) {
        if (caseImpl.isRequireKey()) {
            return keyService.takeKeys(player, caseImpl, cost.keys()).thenApply(keysTaken -> {
                if (!keysTaken) {
                    messages.no_keys.send(player);
                }
                return keysTaken;
            });
        }

        return sparkService
            .takeSparks(player, cost.sparks(), "Gacha:%s".formatted(caseImpl.getKey()))
            .thenApply(sparksTaken -> {
                if (!sparksTaken) {
                    messages.no_sparks.send(player, Placeholder.add("sparks", cost.sparks()));
                }
                return sparksTaken;
            });
    }

    private PreparedSpin prepareSpin(Player player, Case caseImpl, int spinsCount, List<String> spinHistory) {
        Set<String> uniqueRewards = new HashSet<>(spinHistory);

        Set<String> caseRewards = new HashSet<>(caseImpl.getRewards());
        if (caseImpl.isUniqueRewards()) {
            caseRewards.removeAll(uniqueRewards);

            int rewardsCount = caseRewards.size();
            if (rewardsCount == 0) {
                messages.case_empty.send(player);
                return null;
            }

            if (rewardsCount < spinsCount) {
                messages.no_available_rewards.send(player, Placeholder.add("count", rewardsCount));
                return null;
            }
        }

        Map<RewardRarity, List<Reward>> availableRewards = caseRewards.stream()
                                                                      .flatMap(rewardKey -> rewardRepository.get(rewardKey).stream())
                                                                      .filter(reward -> reward.canTake(player))
                                                                      .filter(reward -> reward.isAllowDuplicates() || !uniqueRewards.contains(reward.getKey()))
                                                                      .collect(Collectors.groupingBy(Reward::getType));

        if (availableRewards.isEmpty()) {
            messages.case_empty.send(player);
            return null;
        }

        int totalAvailable = availableRewards.values().stream().mapToInt(List::size).sum();
        if (totalAvailable < spinsCount) {
            messages.no_available_rewards.send(player, Placeholder.add("count", totalAvailable));
            return null;
        }

        if (caseImpl.isUniqueRewards()) {
            int legendaryAvailable = availableRewards.getOrDefault(RewardRarity.LEGENDARY, Collections.emptyList()).size();

            boolean manyLegendaryRewards = legendaryAvailable != totalAvailable && totalAvailable - legendaryAvailable < spinsCount;
            if (manyLegendaryRewards) {
                messages.many_legendary_rewards.send(player);
                return null;
            }
        }

        Pity pity = computePityFromHistory(caseImpl, spinHistory);

        List<Reward> rolled = new ArrayList<>(spinsCount);
        for (int i = 0; i < spinsCount; i++) {
            pity = pity.tick();

            RewardRarity rarity = randomRarity(availableRewards, caseImpl.getChances(), pity.toMythical(), pity.toLegendary());
            RarityRandomEvent rarityRandomEvent = new RarityRandomEvent(player, caseImpl, rarity);
            rarityRandomEvent.callEvent();
            rarity = rarityRandomEvent.getRewardRarity();

            Reward reward = randomReward(rarity, availableRewards);
            RewardRandomEvent rewardRandomEvent = new RewardRandomEvent(player, caseImpl, availableRewards, reward);
            rewardRandomEvent.callEvent();
            reward = rewardRandomEvent.getReward();

            rolled.add(reward);

            pity = pity.afterReward(reward.getType(), caseImpl);

            if (caseImpl.isUniqueRewards()) {
                List<Reward> byType = availableRewards.get(reward.getType());
                if (byType != null) byType.remove(reward);
            }
            if (!reward.isAllowDuplicates()) {
                List<Reward> byType = availableRewards.get(reward.getType());
                if (byType != null) byType.remove(reward);
            }
        }

        return new PreparedSpin(uniqueRewards, rolled, pity);
    }

    private Pity computePityFromHistory(Case caseInst, List<String> spinHistory) {
        int toLegendary = caseInst.getPityLegendary();
        int toMythical = caseInst.getPityMythical();

        boolean lastMythicalFound = false;

        for (String rewardName : spinHistory) {
            Reward reward = rewardRepository.get(rewardName).orElse(null);
            if (reward == null) continue;

            RewardRarity type = reward.getType();
            if (type == RewardRarity.LEGENDARY) {
                break;
            }

            toLegendary = Math.max(0, toLegendary - 1);

            if (!lastMythicalFound) {
                if (type == RewardRarity.MYTHICAL) {
                    lastMythicalFound = true;
                } else {
                    toMythical = Math.max(0, toMythical - 1);
                }
            }
        }

        return new Pity(toLegendary, toMythical);
    }

    private RewardRarity randomRarity(Map<RewardRarity, List<Reward>> rewards,
                                      Map<RewardRarity, Double> chances,
                                      int spinsTo4,
                                      int spinsTo5) {

        Map<RewardRarity, Double> filteredChances = new HashMap<>(chances);
        filteredChances.entrySet().removeIf(x -> rewards.getOrDefault(x.getKey(), List.of()).isEmpty());

        boolean isLegendary = spinsTo5 <= 0 && filteredChances.containsKey(RewardRarity.LEGENDARY);
        if (isLegendary) return RewardRarity.LEGENDARY;

        boolean isMythical = spinsTo4 <= 0 && filteredChances.containsKey(RewardRarity.MYTHICAL);
        if (isMythical) return RewardRarity.MYTHICAL;

        return CollectionUtils.getRandomWeightedElement(filteredChances);
    }

    private Reward randomReward(RewardRarity rarity, Map<RewardRarity, List<Reward>> rewards) {
        return CollectionUtils.getRandomListEntry(rewards.get(rarity));
    }

    private record SpinCost(int sparks, int keys) {
        static SpinCost of(Case caseImpl, int spinsCount) {
            if (caseImpl.isRequireKey()) {
                return new SpinCost(0, spinsCount);
            }

            int sparks = (spinsCount == 1) ? caseImpl.getSpin1Price() : caseImpl.getSpin10Price();
            return new SpinCost(sparks, 0);
        }
    }

    private record Pity(int toLegendary, int toMythical) {
        Pity tick() {
            return new Pity(Math.max(0, toLegendary - 1), Math.max(0, toMythical - 1));
        }

        Pity afterReward(RewardRarity type, Case caseImpl) {
            return switch (type) {
                case LEGENDARY -> new Pity(caseImpl.getPityLegendary(), caseImpl.getPityMythical());
                case MYTHICAL -> new Pity(toLegendary, caseImpl.getPityMythical());
                default -> this;
            };
        }
    }

    private record PreparedSpin(Set<String> uniqueRewards, List<Reward> rewards, Pity pityAfter) {
    }
}
