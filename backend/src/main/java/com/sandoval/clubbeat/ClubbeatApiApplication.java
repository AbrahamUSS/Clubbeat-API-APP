package com.sandoval.clubbeat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ClubbeatApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ClubbeatApiApplication.class, args);
	}

}
