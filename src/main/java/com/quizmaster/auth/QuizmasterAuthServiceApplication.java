package com.quizmaster.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class QuizmasterAuthServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(QuizmasterAuthServiceApplication.class, args);
	}

}
