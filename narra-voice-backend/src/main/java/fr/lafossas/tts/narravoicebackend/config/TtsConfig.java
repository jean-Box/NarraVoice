package fr.lafossas.tts.narravoicebackend.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class TtsConfig {

	private final PiperProperties props;

	@PostConstruct
	public void validateAndPrepare() throws Exception {
		Path bin = props.getBin();
		if (!Files.exists(bin) || !Files.isRegularFile(bin)) {
			throw new IllegalStateException("Binaire Piper introuvable: " + bin.toAbsolutePath());
		}
		if (!bin.toFile().canExecute()) {
			log.warn("Le binaire Piper n'est pas exécutable: {}", bin.toAbsolutePath());
		}

		Path models = props.getModelsDir();
		if (!Files.exists(models) || !Files.isDirectory(models)) {
			throw new IllegalStateException("Dossier des modèles introuvable: " + models.toAbsolutePath());
		}

		Path out = props.getOutputDir();
		if (!Files.exists(out)) {
			Files.createDirectories(out);
			log.info("Création du dossier de sortie: {}", out.toAbsolutePath());
		} else if (!Files.isDirectory(out)) {
			throw new IllegalStateException("Le chemin de sortie n'est pas un dossier: " + out.toAbsolutePath());
		}

		log.info("Piper bin: {}", bin.toAbsolutePath());
		log.info("Models dir: {}", models.toAbsolutePath());
		log.info("Output dir: {}", out.toAbsolutePath());
	}
}