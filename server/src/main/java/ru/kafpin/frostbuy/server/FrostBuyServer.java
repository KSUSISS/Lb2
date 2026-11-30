package ru.kafpin.frostbuy.server;

import org.h2.tools.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Bean;

import java.sql.SQLException;

@SpringBootApplication
public class FrostBuyServer {
    public static void main(String[] args) {
        System.setProperty("h2.bindAddress", "127.0.0.1");
        SpringApplication.run(FrostBuyServer.class, args);
    }

    @Bean(destroyMethod = "stop")
    @DependsOnDatabaseInitialization
    Server localH2Server(@Value("${frostbuy.h2.port}") int port) throws SQLException {
        // Остальные DAO курсовой используют ту же H2 напрямую.
        return Server.createTcpServer("-tcpPort", Integer.toString(port), "-ifExists").start();
    }
}
