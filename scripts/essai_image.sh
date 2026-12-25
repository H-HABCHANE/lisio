#!/bin/sh
# Essaie l'image comme un client : base neuve, site public, droits, création puis refus d'une leçon.
set -eu
IMAGE=${1:?image}
SECRET=$(head -c 18 /dev/urandom | base64)
fin() { docker rm -f lisio-essai lisio-essai-db >/dev/null 2>&1; docker network rm lisio-essai >/dev/null 2>&1; }
trap 'code=$?; [ $code = 0 ] || docker logs --tail 40 lisio-essai; fin; exit $code' EXIT
docker network create lisio-essai >/dev/null
docker run -d --name lisio-essai-db --network lisio-essai -e POSTGRES_DB=lisio -e POSTGRES_USER=lisio \
  -e POSTGRES_PASSWORD="$SECRET" --health-cmd 'pg_isready -h 127.0.0.1 -U lisio' --health-interval 2s postgres:18-alpine >/dev/null
attendre() { for _ in $(seq 60); do [ "$(docker inspect -f '{{.State.Health.Status}}' "$1")" = healthy ] && return; sleep 2; done; echo "$1 n'est pas prêt"; exit 1; }
attendre lisio-essai-db
docker run -d --name lisio-essai --network lisio-essai --read-only --tmpfs /tmp -p 127.0.0.1:18080:8080 \
  -e DB_URL=jdbc:postgresql://lisio-essai-db:5432/lisio -e POSTGRES_PASSWORD="$SECRET" \
  -e ENSEIGNANT_MOT_DE_PASSE="$SECRET" "$IMAGE" >/dev/null
attendre lisio-essai

U=http://127.0.0.1:18080
attendu() { # code attendu, puis arguments de curl
  code=$1; shift; recu=$(curl -s -o /tmp/lisio-reponse -w '%{http_code}' "$@")
  [ "$recu" = "$code" ] || { echo "attendu $code, reçu $recu : $*"; cat /tmp/lisio-reponse; exit 1; }
}
attendu 200 $U/
attendu 200 $U/enseignant/ && grep -q 'app-root' /tmp/lisio-reponse
attendu 200 "$U/enseignant/$(grep -o 'main-[A-Z0-9]*\.js' /tmp/lisio-reponse | head -1)"
attendu 200 $U/api/niveaux/6e/chapitres
ID=$(grep -o '"id":[0-9]*' /tmp/lisio-reponse | head -1 | cut -d: -f2)
JSON='Content-Type: application/json'
attendu 401 -X POST -H "$JSON" -d '{"titre":"T","contenu":"C"}' "$U/api/chapitres/$ID/lecons"
attendu 201 -u "enseignant:$SECRET" -H "$JSON" -d '{"titre":"Essai","contenu":"C"}' "$U/api/chapitres/$ID/lecons"
attendu 422 -u "enseignant:$SECRET" -H "$JSON" -d '{"titre":"Faux","contenu":"\\(x"}' "$U/api/chapitres/$ID/lecons"
[ "$(docker exec lisio-essai id -u)" = 10001 ]
echo "Image conforme."
