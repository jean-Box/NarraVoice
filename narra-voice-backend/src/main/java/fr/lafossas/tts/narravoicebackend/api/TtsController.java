package fr.lafossas.tts.narravoicebackend.api;

import fr.lafossas.tts.narravoicebackend.service.PiperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/tts")
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // Ajustez selon vos besoins de sécurité
public class TtsController {

	private final PiperService piperService;

	/**
	 * Liste tous les modèles disponibles
	 */
	@GetMapping("/models")
	public ResponseEntity<List<PiperService.PiperModel>> listModels() {
		try {
			List<PiperService.PiperModel> models = piperService.listModels();
			return ResponseEntity.ok(models);
		} catch (Exception e) {
			log.error("Erreur lors de la récupération des modèles: {}", e.getMessage());
			return ResponseEntity.internalServerError().build();
		}
	}

	/**
	 * Liste les modèles par locale
	 */
	@GetMapping("/models/{locale}")
	public ResponseEntity<List<PiperService.PiperModel>> listModelsByLocale(@PathVariable String locale) {
		try {
			List<PiperService.PiperModel> models = piperService.listModelsByLocale(locale);
			return ResponseEntity.ok(models);
		} catch (Exception e) {
			log.error("Erreur lors de la récupération des modèles pour {}: {}", locale, e.getMessage());
			return ResponseEntity.internalServerError().build();
		}
	}

	/**
	 * Synthétise du texte en audio
	 */
	@PostMapping("/synthesize")
	public ResponseEntity<Resource> synthesize(@RequestBody SynthesisRequest request) {
		try {
			// Validation des paramètres
			if (request.getText() == null || request.getText().trim().isEmpty()) {
				return ResponseEntity.badRequest().build();
			}

			if (request.getVoiceId() == null) {
				return ResponseEntity.badRequest().build();
			}

			// Configuration des options
			PiperService.SynthesisOptions options = new PiperService.SynthesisOptions();
			if (request.getLengthScale() != null) options.setLengthScale(request.getLengthScale());
			if (request.getNoiseScale() != null) options.setNoiseScale(request.getNoiseScale());
			if (request.getNoiseW() != null) options.setNoiseW(request.getNoiseW());
			if (request.getSampleRate() != null) options.setSampleRate(request.getSampleRate());
			if (request.getFormat() != null) options.setFormat(request.getFormat());

			// Synthèse
			Path audioFile = piperService.synthesize(request.getText(), request.getVoiceId(), options);

			// Préparation de la réponse
			Resource resource = new FileSystemResource(audioFile);
			String mediaType = getMediaType(options.getFormat());

			return ResponseEntity.ok()
								 .contentType(MediaType.parseMediaType(mediaType))
								 .header(HttpHeaders.CONTENT_DISPOSITION,
										 "attachment; filename=\"" + audioFile.getFileName().toString() + "\"")
								 .body(resource);

		} catch (IllegalArgumentException e) {
			log.warn("Paramètres invalides: {}", e.getMessage());
			return ResponseEntity.badRequest().build();
		} catch (IOException | InterruptedException e) {
			log.error("Erreur lors de la synthèse: {}", e.getMessage());
			return ResponseEntity.internalServerError().build();
		}
	}

	/**
	 * Synthèse simple via GET (pour tests rapides)
	 */
	@GetMapping("/synthesize")
	public ResponseEntity<Map<String, String>> synthesizeSimple(
			@RequestParam String text,
			@RequestParam String voiceId,
			@RequestParam(defaultValue = "1.0") Double lengthScale) {

		try {
			PiperService.SynthesisOptions options = new PiperService.SynthesisOptions();
			options.setLengthScale(lengthScale);

			Path audioFile = piperService.synthesize(text, voiceId, options);

			return ResponseEntity.ok(Map.of(
					"message", "Synthèse réussie",
					"file", audioFile.getFileName().toString(),
					"path", audioFile.toString()
			));

		} catch (Exception e) {
			log.error("Erreur lors de la synthèse simple: {}", e.getMessage());
			return ResponseEntity.internalServerError()
								 .body(Map.of("error", e.getMessage()));
		}
	}

	/**
	 * Télécharger un fichier audio généré
	 */
	@GetMapping("/download/{filename}")
	public ResponseEntity<Resource> downloadFile(@PathVariable String filename) {
		try {
			// Sécurité: vérifier que le fichier est dans le dossier de sortie
			Path filePath = piperService.getProps().getOutputDir().resolve(filename).normalize();

			if (!filePath.startsWith(piperService.getProps().getOutputDir())) {
				return ResponseEntity.badRequest().build();
			}

			Resource resource = new FileSystemResource(filePath);

			if (!resource.exists()) {
				return ResponseEntity.notFound().build();
			}

			String mediaType = getMediaType(getFileExtension(filename));

			return ResponseEntity.ok()
								 .contentType(MediaType.parseMediaType(mediaType))
								 .header(HttpHeaders.CONTENT_DISPOSITION,
										 "attachment; filename=\"" + filename + "\"")
								 .body(resource);

		} catch (Exception e) {
			log.error("Erreur lors du téléchargement de {}: {}", filename, e.getMessage());
			return ResponseEntity.internalServerError().build();
		}
	}

	/**
	 * Statut du service
	 */
	@GetMapping("/status")
	public ResponseEntity<Map<String, Object>> getStatus() {
		try {
			List<PiperService.PiperModel> models = piperService.listModels();

			return ResponseEntity.ok(Map.of(
					"status", "running",
					"modelsCount", models.size(),
					"piperBin", piperService.getProps().getBin().toString(),
					"modelsDir", piperService.getProps().getModelsDir().toString(),
					"outputDir", piperService.getProps().getOutputDir().toString()
			));
		} catch (Exception e) {
			return ResponseEntity.ok(Map.of(
					"status", "error",
					"error", e.getMessage()
			));
		}
	}

	// Classes de données pour les requêtes
	public static class SynthesisRequest {
		private String text;
		private String voiceId;
		private Double lengthScale;
		private Double noiseScale;
		private Double noiseW;
		private Integer sampleRate;
		private String format;

		// Getters et setters
		public String getText() { return text; }
		public void setText(String text) { this.text = text; }

		public String getVoiceId() { return voiceId; }
		public void setVoiceId(String voiceId) { this.voiceId = voiceId; }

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

	// Méthodes utilitaires
	private String getMediaType(String format) {
		return switch (format.toLowerCase()) {
			case "wav" -> "audio/wav";
			case "mp3" -> "audio/mpeg";
			case "ogg" -> "audio/ogg";
			case "flac" -> "audio/flac";
			default -> "application/octet-stream";
		};
	}

	private String getFileExtension(String filename) {
		int lastDot = filename.lastIndexOf('.');
		return lastDot > 0 ? filename.substring(lastDot + 1) : "";
	}
}