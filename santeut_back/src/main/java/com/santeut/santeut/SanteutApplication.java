package com.santeut.santeut;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class SanteutApplication {

	public static void main(String[] args) {
		SpringApplication.run(SanteutApplication.class, args);
	}

}
