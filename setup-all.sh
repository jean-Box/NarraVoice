#!/bin/bash

# Configuration complète de Piper pour NarraVoice
set -e

echo "🚀 Configuration de Piper TTS pour NarraVoice"
echo "============================================="

# Vérifier les dépendances
command -v wget >/dev/null 2>&1 || { echo "❌ wget requis. Installez-le d'abord."; exit 1; }
command -v unzip >/dev/null 2>&1 || { echo "❌ unzip requis. Installez-le d'abord."; exit 1; }
command -v tar >/dev/null 2>&1 || { echo "❌ tar requis. Installez-le d'abord."; exit 1; }

# 1. Télécharger et installer Piper
echo "📦 Installation de Piper..."
./setup-piper.sh

# 2. Télécharger les modèles
echo "🎭 Téléchargement des modèles de voix..."
./setup-models.sh

# 3. Créer le dossier de sortie
mkdir -p piper/output

# 4. Test rapide
echo "🧪 Test de l'installation..."
if [[ -f "piper/bin/piper" ]]; then
    echo "Hello world" | ./pipper/bin/piper \
        --model pipper/models/en_US-lessac-medium.onnx \
        --output_file pipper/output/test.wav

    if [[ -f "pipper/output/test.wav" ]]; then
        echo "✅ Installation réussie ! Fichier test généré."
    else
        echo "❌ Erreur lors du test"
        exit 1
    fi
else
    echo "❌ Binaire Piper non trouvé"
    exit 1
fi

echo ""
echo "🎉 Configuration terminée !"
echo "   Binaire: pipper/bin/piper"
echo "   Modèles: $(ls pipper/models/*.onnx | wc -l) modèles installés"
echo "   Sortie: pipper/output/"
echo ""
echo "Vous pouvez maintenant démarrer votre application Spring Boot."