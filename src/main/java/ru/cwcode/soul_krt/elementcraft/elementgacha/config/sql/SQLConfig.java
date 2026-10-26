package ru.cwcode.soul_krt.elementcraft.elementgacha.config.sql;

import lombok.Getter;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;

@Getter
@Config(path = "config/sql")
public class SQLConfig extends YmlConfig {

    private String url = "jdbc:mysql://localhost:3306/elementcraft?useUnicode=true&characterEncoding=utf8&autoReconnect=true";
    private String username = "admin";
    private String password = "admin";
    private int timeout = 3000;
    private int maxPoolSize = 5;

    private SQLConfig() {
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
