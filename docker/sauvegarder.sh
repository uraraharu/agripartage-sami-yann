#!/bin/sh
# Sauvegarde la base dans /sauvegardes. Le fichier n'apparaît sous son nom définitif qu'une fois complet.
set -eu
umask 077

fichier="/sauvegardes/agripartage-$(date +%Y%m%d-%H%M%S).dump"
trap 'rm -f "$fichier.partiel"' EXIT

pg_dump --format=custom --file="$fichier.partiel"
mv "$fichier.partiel" "$fichier"
echo "Sauvegarde créée : $(basename "$fichier")"
