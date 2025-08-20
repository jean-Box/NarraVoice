package fr.lafossas.tts.narravoicebackend.service;

import fr.lafossas.tts.narravoicebackend.config.PiperProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class PiperService {

	private final PiperProperties props;
	private Map<String, PiperModel> availableModels = new HashMap<>();

	@PostConstruct
	public void initializeModels() {
		scanAndLoadModels();
	}

	public static class PiperModel {
		private final String id;
		private final String file;
		private final String locale;
		private final String name;
		private final ModelQuality quality;

		public enum ModelQuality {
			LOW("low"),
			MEDIUM("medium"),
			HIGH("high");

			private final String value;

			ModelQuality(String value) {
				this.value = value;
			}

			public String getValue() { return value; }
		}

		public PiperModel(String id, String file, String locale, String name, ModelQuality quality) {
			this.id = id;
			this.file = file;
			this.locale = locale;
			this.name = name;
			this.quality = quality;
		}

		// Getters
		public String getId() { return id; }
		public String getFile() { return file; }
		public String getLocale() { return locale; }
		public String getName() { return name; }
		public ModelQuality getQuality() { return quality; }
	}

	/**
	 * Scanne et charge tous les modèles disponibles
	 */
	private void scanAndLoadModels() {
		Path modelsDir = props.getModelsDir();

		try (Stream<Path> paths = Files.walk(modelsDir)) {
			paths.filter(Files::isRegularFile)
				 .filter(path -> path.toString().endsWith(".onnx"))
				 .forEach(this::loadModel);
		} catch (IOException e) {
			log.error("Erreur lors du scan des modèles: {}", e.getMessage());
		}

		log.info("Modèles chargés: {}", availableModels.size());
	}

	/**
	 * Charge un modèle spécifique
	 */
	private void loadModel(Path modelPath) {
		String fileName = modelPath.getFileName().toString();
		String modelId = stripExtension(fileName);

		try {
			// Vérifier si le fichier JSON associé existe
			Path jsonPath = modelPath.getParent().resolve(modelId + ".onnx.json");

			if (Files.exists(jsonPath)) {
				// Lire les métadonnées du modèle
				String locale = extractLocaleFromName(fileName);
				String name = extractNameFromFileName(fileName);
				PiperModel.ModelQuality quality = extractQualityFromName(fileName);

				PiperModel model = new PiperModel(modelId, fileName, locale, name, quality);
				availableModels.put(modelId, model);

				log.debug("Modèle chargé: {} ({})", name, locale);
			} else {
				log.warn("Fichier JSON manquant pour le modèle: {}", fileName);
			}
		} catch (Exception e) {
			log.error("Erreur lors du chargement du modèle {}: {}", fileName, e.getMessage());
		}
	}

	/**
	 * Retourne la liste des modèles disponibles
	 */
	public List<PiperModel> listModels() {
		return new ArrayList<>(availableModels.values());
	}

	/**
	 * Retourne les modèles filtrés par locale
	 */
	public List<PiperModel> listModelsByLocale(String locale) {
		return availableModels.values().stream()
							  .filter(model -> model.getLocale().equals(locale))
							  .toList();
	}

	/**
	 * Synthétise du texte en audio
	 */
	public Path synthesize(String text, String voiceId, SynthesisOptions options) throws IOException, InterruptedException {
		if (!availableModels.containsKey(voiceId)) {
			throw new IllegalArgumentException("Modèle de voix introuvable: " + voiceId);
		}

		Path modelPath = resolveModelPath(voiceId);
		String outputFileName = generateOutputFileName(text, voiceId, options);
		Path outputPath = props.getOutputDir().resolve(outputFileName);

		// Construction de la commande Piper
		List<String> command = buildPiperCommand(modelPath, outputPath, options);

		log.debug("Exécution de la commande: {}", String.join(" ", command));

		ProcessBuilder processBuilder = new ProcessBuilder(command);
		processBuilder.redirectErrorStream(true);

		Process process = processBuilder.start();

		// Envoyer le texte via stdin
		try (var writer = process.outputWriter()) {
			writer.write(text);
			writer.flush();
		}

		// Attendre la fin du processus avec timeout
		boolean finished = process.waitFor(60, TimeUnit.SECONDS);

		if (!finished) {
			process.destroyForcibly();
			throw new RuntimeException("Timeout lors de la synthèse TTS");
		}

		int exitCode = process.exitValue();
		if (exitCode != 0) {
			String output = readProcessOutput(process);
			throw new RuntimeException("Erreur Piper (code " + exitCode + "): " + output);
		}

		if (!Files.exists(outputPath)) {
			throw new RuntimeException("Fichier de sortie non généré: " + outputPath);
		}

		log.info("Synthèse réussie: {} -> {}", text.length() + " caractères", outputPath.getFileName());
		return outputPath;
	}

	/**
	 * Options de synthèse
	 */
	public static class SynthesisOptions {
		private Double lengthScale = 1.0;
		private Double noiseScale = 0.667;
		private Double noiseW = 0.8;
		private Integer sampleRate = 22050;
		private String format = "wav";

		// Getters et setters
		public Double getLengthScale() { return lengthScale; }
		public void setLengthScale(Double lengthScale) { this.lengthScale = lengthScale; }

		public Double getNoiseScale() { return noiseScale; }
		public void setNoiseScale(Double noiseScale) { this.noiseScale = noiseScale; }

		public Double getNoiseW() { return noiseW; }
		public void setNoiseW(Double noiseW) { this.noiseW = noiseW; }

		public Integer getSampleRate() { return sampleRate; }
		public void setSampleRate(Integer sampleRate) { this.sampleRate = sampleRate; }

		public String getFormat() { return format; }
		public void setFormat(String format) { this.format = format; }
	}

	/**
	 * Construction de la commande Piper
	 */
	private List<String> buildPiperCommand(Path modelPath, Path outputPath, SynthesisOptions options) {
		List<String> command = new ArrayList<>();

		command.add(props.getBin().toString());
		command.add("--model");
		command.add(modelPath.toString());
		command.add("--output_file");
		command.add(outputPath.toString());

		if (options.getLengthScale() != null) {
			command.add("--length_scale");
			command.add(options.getLengthScale().toString());
		}

		if (options.getNoiseScale() != null) {
			command.add("--noise_scale");
			command.add(options.getNoiseScale().toString());
		}

		if (options.getNoiseW() != null) {
			command.add("--noise_w");
			command.add(options.getNoiseW().toString());
		}

		if (options.getSampleRate() != null) {
			command.add("--sample_rate");
			command.add(options.getSampleRate().toString());
		}

		// Ajouter les arguments par défaut si configurés
		if (props.getDefaultArgs() != null && !props.getDefaultArgs().isEmpty()) {
			String[] defaultArgs = props.getDefaultArgs().split("\\s+");
			command.addAll(Arrays.asList(defaultArgs));
		}

		return command;
	}

	/**
	 * Résout le chemin du modèle
	 */
	private Path resolveModelPath(String voiceId) {
		PiperModel model = availableModels.get(voiceId);
		return props.getModelsDir().resolve(model.getFile());
	}

	/**
	 * Génère un nom de fichier de sortie
	 */
	private String generateOutputFileName(String text, String voiceId, SynthesisOptions options) {
		String sanitizedText = sanitizeText(text);
		String timestamp = String.valueOf(System.currentTimeMillis());
		return String.format("%s_%s_%s.%s",
				sanitizedText.substring(0, Math.min(sanitizedText.length(), 30)),
				voiceId,
				timestamp,
				options.getFormat()
		);
	}

	/**
	 * Lit la sortie d'un processus
	 */
	private String readProcessOutput(Process process) {
		StringBuilder output = new StringBuilder();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
			String line;
			while ((line = reader.readLine()) != null) {
				output.append(line).append("\n");
			}
		} catch (IOException e) {
			log.warn("Erreur lors de la lecture de la sortie du processus: {}", e.getMessage());
		}
		return output.toString();
	}

	// Méthodes utilitaires
	private String stripExtension(String fileName) {
		int lastDot = fileName.lastIndexOf('.');
		return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
	}

	private String extractLocaleFromName(String fileName) {
		// Ex: "fr_FR-gilles-low.onnx" -> "fr_FR"
		String[] parts = fileName.split("-");
		if (parts.length > 0) {
			String locale = parts[0];
			if (locale.contains("_")) {
				return locale;
			}
		}
		return "unknown";
	}

	private String extractNameFromFileName(String fileName) {
		// Ex: "fr_FR-gilles-low.onnx" -> "gilles"
		String[] parts = fileName.split("-");
		if (parts.length > 1) {
			return parts[1];
		}
		return stripExtension(fileName);
	}

	private PiperModel.ModelQuality extractQualityFromName(String fileName) {
		if (fileName.contains("-low")) return PiperModel.ModelQuality.LOW;
		if (fileName.contains("-medium")) return PiperModel.ModelQuality.MEDIUM;
		if (fileName.contains("-high")) return PiperModel.ModelQuality.HIGH;
		return PiperModel.ModelQuality.MEDIUM;
	}

	private String sanitizeText(String text) {
		return text.replaceAll("[^a-zA-Z0-9_-]", "_")
				   .replaceAll("_{2,}", "_")
				   .toLowerCase();
	}
}