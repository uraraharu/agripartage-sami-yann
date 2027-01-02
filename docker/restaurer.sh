#!/bin/sh
# Remplace le contenu de la base par une sauvegarde. Usage : restaurer.sh agripartage-AAAAMMJJ-HHMMSS.dump
# Tout ou rien : en cas d'erreur, la base reste telle qu'elle était.
set -eu
umask 077

if [ $# -ne 1 ] || [ ! -f "/sauvegardes/$1" ]; then
    echo "Indiquez une sauvegarde existante :" >&2
    ls /sauvegardes >&2
    exit 1
fi

connexions=$(psql -v ON_ERROR_STOP=1 -Atc "SELECT count(*) FROM pg_stat_activity
    WHERE datname = current_database() AND pid <> pg_backend_pid() AND backend_type = 'client backend'")
if [ "$connexions" -ne 0 ]; then
    echo "La base est utilisée : arrêtez d'abord l'application (docker compose stop app)" >&2
    exit 1
fi

script=$(mktemp)
trap 'rm -f "$script"' EXIT
pg_restore --no-owner --file="$script" "/sauvegardes/$1"

echo "Sauvegarde de l'état actuel avant remplacement"
sh /scripts/sauvegarder.sh

psql --quiet --single-transaction -v ON_ERROR_STOP=1 \
    -c "SET client_min_messages = warning" \
    -c "DROP SCHEMA public CASCADE" \
    -c "CREATE SCHEMA public AUTHORIZATION pg_database_owner" \
    -f "$script" > /dev/null
echo "Base restaurée depuis $1"
