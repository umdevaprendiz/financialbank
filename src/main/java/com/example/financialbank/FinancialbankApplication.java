package com.example.financialbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // limpeza periódica do RateLimiter
public class FinancialbankApplication {

	public static void main(String[] args) {
		SpringApplication.run(FinancialbankApplication.class, args);
	}

}
