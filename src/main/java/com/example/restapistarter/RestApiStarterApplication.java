package com.example.restapistarter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan({
        "com.example.restapistarter.auth.mapper",
        "com.example.restapistarter.example.user.mapper"
})
@SpringBootApplication
public class RestApiStarterApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestApiStarterApplication.class, args);
    }
}
