#!/bin/bash

# Script de téléchargement des modèles Piper avec alternatives
set -e

MODELS_DIR="pipper/models"
mkdir -p "${MODELS_DIR}"

echo "🚀 Configuration des modèles Piper..."

# Fonction pour tester la connectivité
test_connectivity() {
    echo "🔍 Test de connectivité..."

    if ping -c 1 8.8.8.8 >/dev/null 2>&1; then
        echo "✅ Connectivité internet OK"
    else
        echo "❌ Pas de connectivité internet"
        return 1
    fi

    if nslookup huggingface.co >/dev/null 2>&1; then
        echo "✅ Résolution DNS OK"
        return 0
    else
        echo "❌ Problème de résolution DNS"
        return 1
    fi
}

# Fonction pour télécharger avec curl comme alternative
download_with_alternatives() {
    local url=$1
    local output=$2
    local filename=$(basename "$output")

    echo "📥 Téléchargement de ${filename}..."

    # Essayer wget d'abord
    if command -v wget >/dev/null 2>&1; then
        if wget --timeout=30 --tries=3 -O "$output" "$url" 2>/dev/null; then
            echo "✅ Téléchargé avec wget: ${filename}"
            return 0
        else
            echo "⚠️ Échec avec wget pour ${filename}"
        fi
    fi

    # Essayer curl comme alternative
    if command -v curl >/dev/null 2>&1; then
        if curl -L --max-time 30 --retry 3 -o "$output" "$url" 2>/dev/null; then
            echo "✅ Téléchargé avec curl: ${filename}"
            return 0
        else
            echo "⚠️ Échec avec curl pour ${filename}"
        fi
    fi

    echo "❌ Impossible de télécharger ${filename}"
    return 1
}

# Fonction pour télécharger un modèle
download_model() {
    local lang=$1
    local country=$2
    local voice=$3
    local quality=$4

    local model_path="${lang}/${lang}_${country}/${voice}/${quality}"
    local filename="${lang}_${country}-${voice}-${quality}"
    local base_url="https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0"

    # Télécharger le fichier .onnx
    local onnx_url="${base_url}/${model_path}/${filename}.onnx"
    local onnx_file="${MODELS_DIR}/${filename}.onnx"

    # Télécharger le fichier .onnx.json
    local json_url="${base_url}/${model_path}/${filename}.onnx.json"
    local json_file="${MODELS_DIR}/${filename}.onnx.json"

    if download_with_alternatives "$onnx_url" "$onnx_file" && \
       download_with_alternatives "$json_url" "$json_file"; then
        echo "✅ Modèle ${filename} téléchargé complètement"
        return 0
    else
        echo "❌ Échec du téléchargement pour ${filename}"
        # Nettoyer les fichiers partiels
        rm -f "$onnx_file" "$json_file"
        return 1
    fi
}

# Test de connectivité
if ! test_connectivity; then
    echo ""
    echo "🔧 Solutions possibles:"
    echo "1. Vérifiez votre connexion internet"
    echo "2. Configurez les DNS : sudo echo 'nameserver 8.8.8.8' > /etc/resolv.conf"
    echo "3. Utilisez un VPN si vous êtes dans un environnement restreint"
    echo "4. Téléchargez manuellement (voir instructions ci-dessous)"
    echo ""

    read -p "Voulez-vous continuer malgré tout ? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Liste des modèles à télécharger
declare -a MODELS=(
    "fr FR upmc medium"
    "fr FR mls_1840 low"
)

# Statistiques
TOTAL_MODELS=${#MODELS[@]}
SUCCESSFUL_DOWNLOADS=0
FAILED_DOWNLOADS=0

echo "📦 Téléchargement de ${TOTAL_MODELS} modèles..."

# Télécharger chaque modèle
for model_info in "${MODELS[@]}"; do
    read -r lang country voice quality <<< "$model_info"

    if download_model "$lang" "$country" "$voice" "$quality"; then
        ((SUCCESSFUL_DOWNLOADS++))
    else
        ((FAILED_DOWNLOADS++))
    fi

    # Pause courte entre les téléchargements
    sleep 1
done

echo ""
echo "📊 Résumé des téléchargements:"
echo "   ✅ Réussis: ${SUCCESSFUL_DOWNLOADS}"
echo "   ❌ Échoués: ${FAILED_DOWNLOADS}"
echo "   📁 Dossier: ${MODELS_DIR}"

if [[ $SUCCESSFUL_DOWNLOADS -gt 0 ]]; then
    echo ""
    echo "📋 Modèles disponibles:"
    ls -la "${MODELS_DIR}"
fi

if [[ $FAILED_DOWNLOADS -gt 0 ]]; then
    echo ""
    echo "🔄 Pour télécharger manuellement les modèles manquants:"
    echo "   1. Visitez: https://huggingface.co/rhasspy/piper-voices/tree/v1.0.0"
    echo "   2. Naviguez vers le modèle souhaité"
    echo "   3. Téléchargez les fichiers .onnx et .onnx.json"
    echo "   4. Placez-les dans ${MODELS_DIR}/"
fi

echo ""
echo "✨ Configuration terminée!"