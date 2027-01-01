#!/bin/sh
# Une sauvegarde au démarrage, puis une par jour. Les anciennes ne sont supprimées qu'après une réussite.
set -u

JOURS="${SAUVEGARDE_JOURS:-14}"
case "$JOURS" in
    ''|*[!0-9]*) echo "SAUVEGARDE_JOURS doit être un nombre de jours : $JOURS" >&2; exit 1 ;;
esac
INTERVALLE=86400
ATTENTE_APRES_ECHEC=300

trap 'exit 0' TERM INT

while true; do
    if sh /scripts/sauvegarder.sh; then
        find /sauvegardes -name 'agripartage-*.dump' -mtime "+$JOURS" -delete
        attente=$INTERVALLE
    else
        echo "Échec de la sauvegarde, nouvel essai dans $ATTENTE_APRES_ECHEC s" >&2
        attente=$ATTENTE_APRES_ECHEC
    fi
    sleep "$attente" &
    wait $!
done
