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
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

@Log
@Service
public class SQLService implements AutoCloseable {
    private SQLConfig sqlConfig;
    private volatile boolean connected;
    @Getter
    private volatile HikariDataSource dataSource;
    private final ExecutorService executor = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "ElementGacha-SQL");
        thread.setDaemon(true);
        return thread;
    });

    public Executor getExecutor() {
        return executor;
    }

    private synchronized boolean connect(SQLConfig settings) {
        close();
        HikariDataSource candidate = null;
        try {
            HikariConfig config = new HikariConfig();
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setJdbcUrl(settings.getUrl());
            config.setUsername(settings.getUsername());
            config.setPassword(settings.getPassword());
            config.setConnectionTimeout(settings.getTimeout());
            config.setMaximumPoolSize(settings.getMaxPoolSize());
            candidate = new HikariDataSource(config);
            try (Connection connection = candidate.getConnection()) {
                SchemaManager.initialize(connection);
            }
            dataSource = candidate;
            connected = true;
            return true;
        } catch (Exception exception) {
            if (candidate != null) candidate.close();
            log.log(Level.SEVERE, "Не удалось подключить ElementGacha к совместимой базе данных", exception);
            return false;
        }
    }

    public boolean isConnected() {
        HikariDataSource pool = dataSource;
        return connected && pool != null && !pool.isClosed();
    }
    public boolean reconnect() {
        log.warning("Переподключение к базе данных...");
        return connect(sqlConfig);
    }
    @Override
    public synchronized void close() {
        connected = false;
        HikariDataSource previous = dataSource;
        dataSource = null;
        if (previous != null) previous.close();
    }
    public void shutdown() {
        close();
        executor.shutdown();
    }
    @EventListener
    void onConstructed(BeanConstructedEvent event) {
        if (!connect(sqlConfig)) throw new IllegalStateException("ElementGacha database initialization failed; see the previous error");
    }
}
