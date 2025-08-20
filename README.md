# NarraVoice
générer de la voix en local via piper1-gpl.
## Objectif
- Backend Java 11 (Spring Boot MVC): expose des endpoints REST pour:
    - lister les modèles vocaux disponibles localement
    - synthétiser un texte en invoquant le binaire piper1-gpl (processus local)

- Frontend Vue 3 + Vite + TypeScript: UI simple pour saisir le texte, choisir la voix et écouter/télécharger l’audio
- Configuration par variables d’environnement (chemin binaire Piper, dossier modèles, etc.)
- Pas de base de données requise

## Arborescence (monorepo backend + frontend)
```markdown
- projet/
  ├── backend/
  │   ├── src/...
  │   ├── src/main/resources/application.yaml
  ├── frontend/
  ├── pipper/
  │   ├── bin/
  │   │   ├── piper              # (ou piper.exe sur Windows)
  │   │   ├── espeak-ng-data/    # Données pour la phonétisation
  │   │   └── piper_phonemize    # Binaire de phonétisation
  │   ├── models/
  │   │   ├── fr_FR-gilles-low.onnx
  │   │   ├── fr_FR-gilles-low.onnx.json
  │   │   ├── en_US-lessac-medium.onnx
  │   │   ├── en_US-lessac-medium.onnx.json
  │   │   └── ... (autres modèles)
  │   └── output/               # Créé automatiquement
  ├── setup-piper.sh
  ├── download-models.sh
  └── ...
```



## Prérequis sur la machine
- Java 21 (SDK)
- Maven 3.x
- Node.js 18+ et npm
- piper1-gpl (binaire local) + au moins un modèle (*.onnx, *.json, etc.)
    - Tu pointeras simplement vers ce binaire et le répertoire des modèles (pas besoin d’intégrer le code source de Piper dans le projet)

Arborescence cible
- backend/ (Spring Boot)
- frontend/ (Vite + Vue 3)
- models/ (tes modèles piper)
- output/ (fichiers audio générés en dev)

## Instructions d'initialisation de piper et des modeles

1. **Rendez les scripts exécutables** :
```shell
chmod +x setup-piper.sh setup-models.sh setup-all.sh
```
2**Exécutez la configuration complète** :
``` bash
./setup-all.sh
```
```shell
# Tester la connectivité internet
ping -c 4 8.8.8.8

# Tester la résolution DNS
nslookup github.com
nslookup huggingface.co

```

