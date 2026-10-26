package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Getter;
import lombok.extern.java.Log;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.sql.SQLConfig;
import ru.cwcode.tkach.minedi.annotation.EventListener;
import ru.cwcode.tkach.minedi.annotation.Service;
import ru.cwcode.tkach.minedi.processing.event.BeanConstructedEvent;

import java.sql.Connection;
import java.sql.Statement;

@Log
@Service
public class SQLService {
    private SQLConfig sqlConfig;

    private boolean connected;
    @Getter
    private HikariDataSource dataSource;
    private final HikariConfig config = new HikariConfig();

    private boolean connect(SQLConfig sqlConfig) {
        try {
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setJdbcUrl(sqlConfig.getUrl());
            config.setUsername(sqlConfig.getUsername());
            config.setPassword(sqlConfig.getPassword());
            config.setConnectionTimeout(sqlConfig.getTimeout());
            config.setMaximumPoolSize(sqlConfig.getMaxPoolSize());
            dataSource = new HikariDataSource(config);

            Connection connection = dataSource.getConnection();

            Statement statement = connection.createStatement();
            statement.execute(
                """
                    CREATE TABLE IF NOT EXISTS `sparks`(
                                    `player` VARCHAR(32) PRIMARY KEY,
                                    `amount` int(10) NOT NULL DEFAULT 0
                        )
                    """
            );

            statement = connection.createStatement();
            statement.execute(
                "CREATE TABLE IF NOT EXISTS `sparks_history`(" +
                "`id` int(10) PRIMARY KEY auto_increment," +
                "`player` VARCHAR(32) NOT NULL," +
                "`amount` int(10) NOT NULL DEFAULT 0," +
                "`operation` VARCHAR(16) NOT NULL," +
                "`reason` VARCHAR(256) NOT NULL," +
                "`date` bigint NOT NULL)"
            );

            statement = connection.createStatement();
            statement.execute(
                "CREATE TABLE IF NOT EXISTS `spins`(" +
                "`id` int(10) PRIMARY KEY auto_increment," +
                "`nickname` VARCHAR(32) NOT NULL," +
                "`case_name` VARCHAR(128) NOT NULL," +
                "`reward` VARCHAR(128) NOT NULL," +
                "`date` bigint NOT NULL)"
            );

            statement = connection.createStatement();
            statement.execute(
                "CREATE TABLE IF NOT EXISTS `keys`(" +
                "`nickname` VARCHAR(32) NOT NULL," +
                "`case_name` VARCHAR(128) NOT NULL," +
                "`amount` int(10) NOT NULL," +
                "PRIMARY KEY (`nickname`, `case_name`))"
            );

            connection.close();

            return true;
        } catch (Exception e) {
            connected = false;
            log.severe("Не удалось установить соединение с базой данных");
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return false;
    }

    public boolean isConnected() {
        return connected && dataSource != null;
    }

    public boolean reconnect() {
        log.warning("Переподключение к базе данных...");
        return connect(sqlConfig);
    }

    @EventListener
    void onConstructed(BeanConstructedEvent event) {
        connected = connect(sqlConfig);
    }
}
