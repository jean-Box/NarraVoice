package fr.lafossas.tts.narravoicebackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class TtsRequest {
	private String text;
	private String voiceId;        // id d’un modèle listé
	private Double lengthScale;    // optionnel: vitesse (ex: 1.0 normal, >1 plus lent, <1 plus rapide)
	private Integer sampleRate;    // optionnel: 22050, 16000...
	private String format;         // "wav" (par défaut) ; conversion mp3 possible si tu ajoutes ffmpeg
}

