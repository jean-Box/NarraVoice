package fr.lafossas.tts.narravoicebackend.config;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "tts.piper")
public class PiperProperties {
	@NotNull(message = "La propriété tts.piper.bin est obligatoire (chemin vers le binaire Piper).")
	private Path bin;

	@NotNull(message = "La propriété tts.piper.models-dir est obligatoire (dossier des modèles).")
	private Path modelsDir;

	@NotNull(message = "La propriété tts.piper.output-dir est obligatoire (dossier de sortie).")
	private Path outputDir;

	// Optionnel: arguments par défaut à passer au binaire Piper
	private String defaultArgs;
}
