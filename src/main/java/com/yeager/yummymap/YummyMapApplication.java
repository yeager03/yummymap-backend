package com.yeager.yummymap;

import com.yeager.yummymap.config.DotenvInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication
public class YummyMapApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(YummyMapApplication.class);

        application.addInitializers(new DotenvInitializer());
        application.run(args);
    }
}

