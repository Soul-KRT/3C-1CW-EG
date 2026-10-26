package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.cwcode.cwutils.collections.CollectionUtils;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.ftue.FTUEConfig;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.SpinHistory;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.RewardRandomEvent;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.RewardRepository;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;
import ru.cwcode.tkach.minedi.annotation.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FTUEService implements Listener {
    private FTUEConfig ftueConfig;

    private RewardRepository rewardRepository;
    private SpinService spinService;

    private final String caseKey = "elements";
    private final List<String> elementRewards = List.of(
        "Water_Element",
        "Earth_Element",
        "Fire_Element",
        "Air_Element"
    );
    private final Map<Player, GuarantMode> cache = new HashMap<>();
    private final Set<Player> forcedDuplicateCache = new HashSet<>();

    private FTUEService() {
    }

    private int getCachedModePriority(Player player) {
        GuarantMode mode = cache.get(player);
        return mode == null ? 0 : mode.getPriority();
    }

    private LocalDate toLocalDate(long epochMillis, ZoneId zone) {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate();
    }

    private GuarantMode calculateGuarantMode(List<SpinHistory> spinsHistory) {
        ZoneId zone = ZoneId.systemDefault();

        List<SpinHistory> sorted = spinsHistory.stream()
                                               .sorted(Comparator.comparingLong(SpinHistory::date))
                                               .toList();

        GuarantMode[] steps = Arrays.stream(GuarantMode.values())
                                    .filter(mode -> mode != GuarantMode.NOTHING)
                                    .toArray(GuarantMode[]::new);

        int currentStepIndex = 0;
        LocalDate lastStepDate = null;
        int spinsInPhase = 0;

        for (SpinHistory spin : sorted) {
            if (currentStepIndex >= steps.length) break;

            LocalDate spinDate = toLocalDate(spin.date(), zone);
            GuarantMode lookingFor = steps[currentStepIndex];

            long daysPassed = (lastStepDate == null) ? 0 : spinDate.toEpochDay() - lastStepDate.toEpochDay();

            if (daysPassed >= lookingFor.getRequiredDaysSinceLast()) {
                spinsInPhase++;

                if (spinsInPhase == lookingFor.getRequiredDailySpin()) {
                    lastStepDate = spinDate;
                    currentStepIndex++;

                    boolean isNextPhase = currentStepIndex < steps.length && steps[currentStepIndex].getRequiredDaysSinceLast() > 0;
                    if (isNextPhase) spinsInPhase = 0;
                }
            }
        }

        if (currentStepIndex >= steps.length) return GuarantMode.NOTHING;

        GuarantMode nextStep = steps[currentStepIndex];
        LocalDate today = LocalDate.now(zone).plusDays(spinService.getAdditionalDays());

        long daysPassed = (lastStepDate == null) ? 0 : today.toEpochDay() - lastStepDate.toEpochDay();

        if (daysPassed >= nextStep.getRequiredDaysSinceLast()) {
            int currentSpinInPhase = spinsInPhase + 1;

            boolean isNextStep = currentSpinInPhase == nextStep.getRequiredDailySpin();
            if (isNextStep) return nextStep;
        }

        return GuarantMode.NOTHING;
    }

    private void onFirstCaseOpen(RewardRandomEvent event) {
        List<Reward> rewards = event.getAvailableRewards().getOrDefault(RewardRarity.COMMON, Collections.emptyList());

        Reward reward = CollectionUtils.getRandomListEntry(rewards);
        if (reward == null) return;

        event.setReward(reward);
    }

    private void onAbility4StarCaseOpen(RewardRandomEvent event) {
        List<Reward> rewards = event.getAvailableRewards().getOrDefault(RewardRarity.MYTHICAL, Collections.emptyList());
        rewards = rewards.stream().filter(reward -> !reward.getKey().endsWith("_Element")).toList();

        Reward reward = CollectionUtils.getRandomListEntry(rewards);
        if (reward == null) return;

        event.setReward(reward);
    }

    private void onElement4StarCaseOpen(RewardRandomEvent event) {
        Player player = event.getPlayer();
        List<Reward> rewards = elementRewards.stream()
                                             .map(rewardRepository::get)
                                             .flatMap(Optional::stream)
                                             .filter(reward -> reward.canTake(player))
                                             .toList();

        Reward reward = CollectionUtils.getRandomListEntry(rewards);
        if (reward == null) return;

        event.setReward(reward);
    }

    private void onElement5StarCaseOpen(RewardRandomEvent event) {
        List<Reward> rewards = event.getAvailableRewards().getOrDefault(RewardRarity.LEGENDARY, Collections.emptyList());
        rewards = rewards.stream().filter(reward -> reward.getKey().endsWith("_Element")).toList();

        Reward reward = CollectionUtils.getRandomListEntry(rewards);
        if (reward == null) return;

        event.setReward(reward);
    }

    @EventHandler
    void onGachaCaseOpen(RewardRandomEvent event) {
        if (!ru.cwcode.soul_krt.elementcraft.elementgacha.integration.RewardIntegration.isAvailable()) return;
        Player player = event.getPlayer();
        Case caseImpl = event.getCaseImpl();

        if (!caseImpl.getKey().equals(caseKey)) return;

        List<SpinHistory> history = spinService.getSpinsHistoryCache(player, caseImpl);

        if (history.size() == 3 && !forcedDuplicateCache.contains(player)) {
            List<String> rewards = history.stream()
                                          .map(SpinHistory::rewardName)
                                          .collect(Collectors.toList());

            Collections.shuffle(rewards);

            for (String rewardName : rewards) {
                Reward reward = rewardRepository.get(rewardName).orElse(null);
                if (reward == null) continue;
                event.setReward(reward);
                forcedDuplicateCache.add(player);
                return;
            }
        }

        GuarantMode mode = calculateGuarantMode(history);
        int cachedModePriority = getCachedModePriority(player);

        if (mode == GuarantMode.FIRST_OPEN && mode.getPriority() == cachedModePriority) {
            mode = GuarantMode.SECOND_OPEN;
        }

        if (mode.getPriority() <= cachedModePriority) return;

        if (mode != GuarantMode.NOTHING) {
            cache.put(player, mode);
        }

        if (!ftueConfig.isEnabled(mode)) return;
        switch (mode) {
            case FIRST_OPEN -> onFirstCaseOpen(event);
            case SECOND_OPEN, DAY_5 -> onAbility4StarCaseOpen(event);
            case DAY_1 -> onElement4StarCaseOpen(event);
            case DAY_3, DAY_7 -> onElement5StarCaseOpen(event);
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        cache.remove(player);
        forcedDuplicateCache.remove(player);
    }

    @Getter
    @RequiredArgsConstructor
    public enum GuarantMode {
        FIRST_OPEN(0, 1, 1),
        SECOND_OPEN(0, 2, 2),
        DAY_1(1, 1, 3),
        DAY_3(2, 1, 4),
        DAY_5(2, 1, 5),
        DAY_7(2, 2, 6),
        NOTHING(0, 0, -1);

        private final int requiredDaysSinceLast;
        private final int requiredDailySpin;
        private final int priority;
    }
}
