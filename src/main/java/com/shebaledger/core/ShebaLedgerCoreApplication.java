package com.shebaledger.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(basePackages = {"com.shebaledger.core", "com.shebaledger.fraud_detection"})
@EnableCaching
@EnableAsync
@EnableScheduling
@EnableJpaRepositories(basePackages = {"com.shebaledger.core", "com.shebaledger.fraud_detection"})
public class ShebaLedgerCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShebaLedgerCoreApplication.class, args);
    }
}
