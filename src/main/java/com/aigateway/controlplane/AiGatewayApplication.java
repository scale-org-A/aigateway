package com.aigateway.controlplane;

import me.paulschwarz.springdotenv.spring.DotenvApplicationInitializer;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class AiGatewayApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(AiGatewayApplication.class)
				.initializers(new DotenvApplicationInitializer())
				.run(args);
	}

}
