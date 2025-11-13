package com.pwc.amp.marketplace;

import com.pwc.amp.marketplace.config.ClientConfig;
import com.pwc.amp.marketplace.config.ProviderConfig;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Slf4j
@SpringBootApplication
public class AmpMarketplaceApplication {

	public static void main(String[] args) {
		log.info("Starting AmpMarketplaceApp...");
		SpringApplication.run(AmpMarketplaceApplication.class, args);
	}

//	@PostConstruct
//	public void init() {
//		try {
//			File logDir = new File("logs");
//			if (!logDir.exists()) {
//				logDir.mkdirs();
//			}
//
//			Path path = Paths.get("logs/audit.csv");
//			if (Files.notExists(path)) {
//				try (BufferedWriter writer = Files.newBufferedWriter(path, StandardOpenOption.CREATE)) {
//					writer.write("Timestamp,LogType,RequestId,ClientId,ApiKey,Endpoint,ProviderName,HttpMethod,HttpStatus,ResponseCode\n");
//				}
//			}
//		} catch (IOException e) {
//			log.error("Failed to write audit log header", e);
//		}
//	}

}
