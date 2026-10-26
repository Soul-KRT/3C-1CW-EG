package ru.cwcode.soul_krt.elementcraft.elementgacha.repository;

import lombok.Getter;
import org.bukkit.Material;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.ElementReward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;
import ru.cwcode.tkach.config.repository.RepositoryOptions;
import ru.cwcode.tkach.config.repository.yml.YmlRepository;
import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.MessageArr;
import ru.cwcode.tkach.locale.paper.data.ItemData;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;

import java.util.Collections;
import java.util.List;


@Getter
@Config
@RepositoryOptions(name = "config/rewards")
public class RewardRepository extends YmlRepository<String, Reward> {
    private RewardRepository() {
        Reward reward = new Reward(
            "test-reward",
            RewardRarity.MYTHICAL,
            "",
            new ItemData(Material.DIAMOND, new Message("reward"), new MessageArr(""), 0),
            500,
            List.of("testgive <player>"),
            List.of("testgiverepeat <player>"),
            true
        );
        put(reward.getKey(), reward);

        ElementReward elementReward = new ElementReward(
            "test-element-reward",
            RewardRarity.LEGENDARY,
            "",
            Collections.emptySet(),
            new ItemData(Material.DIAMOND, new Message("element reward"), new MessageArr(""), 0),
            new ItemData(Material.DIAMOND, new Message("element reward"), new MessageArr(""), 0),
            new ItemData(Material.DIAMOND, new Message("element reward"), new MessageArr(""), 0),
            500,
            List.of("testgive <player>"),
            List.of("testgiverepeat <player>"),
            true
        );
        put(reward.getKey(), elementReward);
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
