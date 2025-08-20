#!/bin/bash

# Script de configuration automatique de Piper TTS
set -e

PIPER_VERSION="v1.2.0"
PLATFORM=""
ARCHITECTURE=""

# Détecter la plateforme
if [[ "$OSTYPE" == "linux-gnu"* ]]; then
    PLATFORM="linux"
elif [[ "$OSTYPE" == "darwin"* ]]; then
    PLATFORM="macos"
elif [[ "$OSTYPE" == "msys" || "$OSTYPE" == "cygwin" ]]; then
    PLATFORM="windows"
else
    echo "Plateforme non supportée: $OSTYPE"
    exit 1
fi

# Détecter l'architecture
ARCH=$(uname -m)
case $ARCH in
    x86_64|amd64)
        if [[ "$PLATFORM" == "linux" ]]; then
            ARCHITECTURE="x86_64"
        elif [[ "$PLATFORM" == "macos" ]]; then
            ARCHITECTURE="x64"
        elif [[ "$PLATFORM" == "windows" ]]; then
            ARCHITECTURE="amd64"
        fi
        ;;
    aarch64|arm64)
        ARCHITECTURE="aarch64"
        ;;
    armv7l)
        ARCHITECTURE="armv7l"
        ;;
    *)
        echo "Architecture non supportée: $ARCH"
        exit 1
        ;;
esac

# Construction du nom de fichier
if [[ "$PLATFORM" == "windows" ]]; then
    FILENAME="piper_${PLATFORM}_${ARCHITECTURE}.zip"
else
    FILENAME="piper_${PLATFORM}_${ARCHITECTURE}.tar.gz"
fi

DOWNLOAD_URL="https://github.com/rhasspy/piper/releases/download/${PIPER_VERSION}/${FILENAME}"

echo "Téléchargement de Piper ${PIPER_VERSION} pour ${PLATFORM} ${ARCHITECTURE}..."
echo "URL: ${DOWNLOAD_URL}"

# Créer le dossier piper s'il n'existe pas
mkdir -p piper/bin

# Télécharger le fichier
cd piper
wget -O "${FILENAME}" "${DOWNLOAD_URL}"

# Extraire selon le type de fichier
if [[ "$FILENAME" == *.zip ]]; then
    unzip "${FILENAME}"
    rm "${FILENAME}"
else
    tar -xzf "${FILENAME}"
    rm "${FILENAME}"
fi

# Déplacer les fichiers vers bin/
mv piper/* bin/ 2>/dev/null || true
rmdir piper 2>/dev/null || true

# Rendre le binaire exécutable
chmod +x bin/piper*

echo "✅ Piper installé dans piper/bin/"
ls -la bin/