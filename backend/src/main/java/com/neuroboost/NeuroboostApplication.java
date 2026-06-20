package com.neuroboost;

import com.neuroboost.config.NeuroboostProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(NeuroboostProperties.class)
public class NeuroboostApplication {
    public static void main(String[] args) {
        SpringApplication.run(NeuroboostApplication.class, args);
    }
}
