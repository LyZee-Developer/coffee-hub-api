package com.coffeehub;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CoffeeHubApiApplication {

	public static void main(String[] args) {
		// Entity times are LocalDateTime in UTC: fix the JVM zone so it never depends on the PC's or server's zone.
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(CoffeeHubApiApplication.class, args);
	}

}
