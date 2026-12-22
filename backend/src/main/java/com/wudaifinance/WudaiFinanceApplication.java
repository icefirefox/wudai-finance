package com.wudaifinance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WudaiFinanceApplication {
    public static void main(String[] args) {
        SpringApplication.run(WudaiFinanceApplication.class, args);
    }
}
