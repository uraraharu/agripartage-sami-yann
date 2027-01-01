#!/usr/bin/env bash
# Démarre la configuration de production avec des secrets jetables et vérifie l'essentiel (P3).
# Prévu pour la CI ; projet Docker séparé, supprimé à la fin. Utilise les ports 80 et 443.
set -euo pipefail

export COMPOSE_PROJECT_NAME=agripartage-ci
URL=https://localhost
ENV_CI=$(mktemp)

compose() { docker compose --env-file "$ENV_CI" "$@"; }

terminer() {
    code=$?
    if [ "$code" -ne 0 ]; then
        compose ps || true
        compose logs --tail 80 || true
    fi
    compose down -v --rmi local > /dev/null 2>&1 || true
    rm -f "$ENV_CI"
    exit "$code"
}
trap terminer EXIT

# verifier_code <code attendu> <adresse>
verifier_code() {
    obtenu=$(curl -sk -o /dev/null -w '%{http_code}' --max-time 10 "$2" || true)
    if [ "$obtenu" != "$1" ]; then
        echo "ÉCHEC : $2 répond $obtenu au lieu de $1" >&2
        exit 1
    fi
    echo "OK : $2 répond $1"
}

cat > "$ENV_CI" <<FIN
DOMAINE=localhost
DB_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -hex 32)
ADMIN_MOT_DE_PASSE=$(openssl rand -hex 16)
FIN

compose -f docker-compose.yml -f docker-compose.dev.yml config --quiet
compose build
# Échoue si un des quatre conteneurs n'est pas en bonne santé
compose up -d --wait --wait-timeout 240

verifier_code 308 http://localhost/
verifier_code 200 "$URL/connexion"
for chemin in /api/salaries /swagger-ui/index.html /v3/api-docs /actuator/health; do
    verifier_code 404 "$URL$chemin"
done

echo "Sauvegarde puis restauration"
compose stop app
sauvegarde=$(compose exec -T sauvegarde sh -c 'ls /sauvegardes | grep "^agripartage-.*dump$" | tail -n 1')
compose exec -T sauvegarde sh /scripts/restaurer.sh "$sauvegarde"
compose up -d --wait --wait-timeout 240 app
verifier_code 200 "$URL/connexion"
echo "Configuration de production vérifiée"
