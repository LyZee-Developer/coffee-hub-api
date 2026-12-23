package com.coffeehub;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class CoffeeHubApiApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

        System.out.println(
            encoder.encode("Work@System9900")
        );

        SpringApplication.run(CoffeeHubApiApplication.class, args);
    }

}
