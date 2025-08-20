package fr.lafossas.tts.narravoicebackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoiceInfo {
	private String id;       // nom du modèle (basename)
	private String file;     // chemin du .onnx
	private String locale;   // si détectable depuis le nom (facultatif)
}

