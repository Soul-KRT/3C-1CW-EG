package ru.cwcode.soul_krt.elementcraft.elementgacha.repository;

import lombok.Getter;
import org.bukkit.Location;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;
import ru.cwcode.tkach.config.repository.RepositoryOptions;
import ru.cwcode.tkach.config.repository.yml.YmlRepository;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


@Getter
@Config
@RepositoryOptions(name = "config/cases")
public class CaseRepository extends YmlRepository<String, Case> {
    private CaseRepository() {
        Case caseImpl = new Case(
            "test",
            Set.of("test-reward"),
            Map.of(RewardRarity.LEGENDARY, 0.6, RewardRarity.MYTHICAL, 5.1, RewardRarity.COMMON, 94.3),
            100,
            1000,
            false,
            89,
            9,
            false,
            List.of("Тестовый кейс")
        );
        put(caseImpl.getKey(), caseImpl);
    }

    public boolean isCase(Location location) {
        return copyOf().stream().anyMatch(x -> x.isCase(location));
    }

    public Optional<Case> findCase(Location location) {
        return copyOf().stream().filter(x -> x.isCase(location)).findFirst();
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
