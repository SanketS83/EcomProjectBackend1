package com.EcomProjectBackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class EcomProjectBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(EcomProjectBackendApplication.class, args);
	}

}
