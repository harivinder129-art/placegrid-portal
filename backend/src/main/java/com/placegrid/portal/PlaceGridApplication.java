package com.placegrid.portal;

import com.placegrid.portal.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class PlaceGridApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlaceGridApplication.class, args);
    }
}
