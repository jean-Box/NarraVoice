package fr.lafossas.tts.narravoicebackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
@ConfigurationPropertiesScan(basePackages = "fr.lafossas.tts.narravoicebackend.config")
public class NarraVoiceBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(NarraVoiceBackendApplication.class, args);
	}

}
