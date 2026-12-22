#!/usr/bin/env bash
set -e
ZIP=$(ls -t ciel_android*.zip 2>/dev/null | head -n 1)
if [ -z "$ZIP" ]; then
  echo "XATO: ciel_android*.zip fayli topilmadi!"
    exit 1
    fi
    echo "Topildi: $ZIP"
    unzip -o "$ZIP"
    rm -f "$ZIP"
    git add -A
    git commit -m "Update CIEL Android ($(date +%Y-%m-%d_%H:%M))" || echo "O'zgarish yo'q"
    git branch -M main
    git push -u origin main
    echo "TAYYOR! GitHub Actions'da APK yig'ilishi boshlandi."
    EOF
    chmod +x deploy.sh
    
