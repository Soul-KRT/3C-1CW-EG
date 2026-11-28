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
    private final Set<UUID> activeOpeners = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Object> historyGeneration = new ConcurrentHashMap<>();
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
        Object generation = new Object();
        historyGeneration.put(player.getUniqueId(), generation);
        spinSqlService.getSpinsByCases(player.getName()).thenCompose(spinsByCase -> onMain(() -> {
            if (!player.isOnline() || activeOpeners.contains(player.getUniqueId()) ||
                generation != historyGeneration.get(player.getUniqueId())) return null;
            spinsByCase.forEach((caseName, spinHistory) -> caseRepository.get(caseName).ifPresent(caseInst -> {
                Pity pity = computePityFromHistory(caseInst, spinHistory.stream().map(SpinHistory::rewardName).toList());
                spinsHistoryCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                                 .put(caseName, spinHistory);
                spinsCache.computeIfAbsent(player.getName(), __ -> new ConcurrentHashMap<>())
                          .put(caseName, pity);
            }));
            return null;
        })).exceptionally(failure -> {
            elementGacha.getLogger().log(java.util.logging.Level.SEVERE, "Failed to load spin history for " + player.getName(), failure);
            return null;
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
        historyGeneration.remove(event.getPlayer().getUniqueId());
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
        if (caseImpl.isLocked(player) || !hasEnoughResources(player, caseImpl, cost)) return;
        if (!activeOpeners.add(player.getUniqueId())) return;
        historyGeneration.put(player.getUniqueId(), new Object());
        caseImpl.lock(player);

        spinSqlService.getSpinHistory(player.getName(), caseImpl.getKey())
            .thenCompose(selected -> onMain(() -> {
                if (!player.isOnline()) throw new IllegalStateException("Player left before payment");
                spinsHistoryCache.computeIfAbsent(player.getName(), ignored -> new ConcurrentHashMap<>())
                    .put(caseImpl.getKey(), new ArrayList<>(selected));
                return prepareSpin(player, caseImpl, spinsCount, selected.stream().map(SpinHistory::rewardName).toList());
            }))
            .thenCompose(prepared -> {
                if (prepared == null) return CompletableFuture.completedFuture(null);
                long date = System.currentTimeMillis() + additionalDays * 86_400_000L;
                return SpinWorkflow.run(
                    () -> takePayment(player, caseImpl, cost),
                    () -> onMain(() -> animationService.run(player, caseBlock))
                        .thenCompose(java.util.function.Function.identity())
                        .thenCompose(ignored -> spinSqlService.insertSpinSession(player, caseImpl, prepared.rewards(), date)),
                    sessionId -> onMain(() -> {
                        deliver(player, caseImpl, prepared, date);
                        return null;
                    }),
                    () -> refundPayment(player, caseImpl, cost));
            })
            .whenComplete((ignored, failure) -> onMain(() -> {
                try {
                    if (failure != null) {
                        elementGacha.getLogger().log(java.util.logging.Level.SEVERE,
                            "Case opening failed for " + player.getName() + " / " + caseImpl.getKey(), failure);
                        if (player.isOnline()) messages.database_error.send(player);
                    }
                } finally {
                    caseImpl.unlock(player);
                    activeOpeners.remove(player.getUniqueId());
                }
                return null;
            }));
    }

    private void deliver(Player player, Case caseImpl, PreparedSpin prepared, long date) {
        // History is already committed, so give-commands run even if the player has left; only the menu and cache need them online.
        boolean online = player.isOnline();
        List<RewardIngredient> ingredients = new ArrayList<>();
        Set<String> unique = prepared.uniqueRewards();
        List<Reward> sorted = new ArrayList<>(prepared.rewards());
        sorted.sort(Comparator.comparingInt(reward -> reward.getType().ordinal()));
        for (Reward reward : sorted) {
            boolean repeat = unique.contains(reward.getKey());
            if (online) ingredients.add(new RewardIngredient(player, reward, repeat));
            reward.give(player, repeat);
            unique.add(reward.getKey());
        }
        if (!online) {
            elementGacha.getLogger().warning("Player " + player.getName() + " left before the result menu; " +
                prepared.rewards().size() + " reward(s) of " + caseImpl.getKey() + " were issued by commands");
            new CaseOpenEvent(player, caseImpl, prepared.rewards()).callEvent();
            return;
        }
        menuManager.open(new RewardsMenu(ingredients), player);
        List<SpinHistory> latest = new ArrayList<>();
        for (int i = prepared.rewards().size() - 1; i >= 0; i--) {
            latest.add(new SpinHistory(caseImpl.getKey(), prepared.rewards().get(i).getKey(), date));
        }
        Map<String, List<SpinHistory>> byCase = spinsHistoryCache.computeIfAbsent(player.getName(), ignored -> new ConcurrentHashMap<>());
        latest.addAll(byCase.getOrDefault(caseImpl.getKey(), List.of()));
        byCase.put(caseImpl.getKey(), latest);
        spinsCache.computeIfAbsent(player.getName(), ignored -> new ConcurrentHashMap<>()).put(caseImpl.getKey(), prepared.pityAfter());
        new CaseOpenEvent(player, caseImpl, prepared.rewards()).callEvent();
    }

    private CompletableFuture<Boolean> refundPayment(Player player, Case caseImpl, SpinCost cost) {
        CompletableFuture<Boolean> refund = caseImpl.isRequireKey()
            ? keyService.giveKeys(player, caseImpl, cost.keys())
            : sparkService.giveSparks(player, cost.sparks(), "GachaRollback:" + caseImpl.getKey());
        return refund.whenComplete((success, failure) -> {
            if (failure != null || !Boolean.TRUE.equals(success)) {
                elementGacha.getLogger().severe("PAYMENT REFUND FAILED: player=" + player.getName() +
                    ", case=" + caseImpl.getKey() + ", keys=" + cost.keys() + ", sparks=" + cost.sparks());
            }
        });
    }

    private <T> CompletableFuture<T> onMain(java.util.function.Supplier<T> action) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Runnable task = () -> {
            try { result.complete(action.get()); }
            catch (Throwable failure) { result.completeExceptionally(failure); }
        };
        try {
            if (Bukkit.isPrimaryThread()) task.run();
            else Bukkit.getScheduler().runTask(elementGacha, task);
        } catch (Throwable failure) { result.completeExceptionally(failure); }
        return result;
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
                    onMain(() -> { messages.no_keys.send(player); return null; });
                }
                return keysTaken;
            });
        }

        return sparkService
            .takeSparks(player, cost.sparks(), "Gacha:%s".formatted(caseImpl.getKey()))
            .thenApply(sparksTaken -> {
                if (!sparksTaken) {
                    onMain(() -> { messages.no_sparks.send(player, Placeholder.add("sparks", cost.sparks())); return null; });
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

    record SpinCost(int sparks, int keys) {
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
