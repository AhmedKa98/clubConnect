#!/usr/bin/env bash
# Tests REST T1 à T5 (équivalent ligne de commande de la collection Postman).
# Prérequis : Tomcat démarré avec clubconnect.war, base initialisée par db/schema.sql.
# Usage : ./scripts/tests-api.sh [http://localhost:8080/clubconnect/api]
set -u
API="${1:-http://localhost:8080/clubconnect/api}"
JSON='Content-Type: application/json'
ok=0; ko=0

verifier() { # nom attendu obtenu
  if [ "$2" = "$3" ]; then echo "  [OK]  $1 -> $3"; ok=$((ok+1)); else echo "  [KO]  $1 -> attendu $2, obtenu $3"; ko=$((ko+1)); fi
}
statut() { curl -s -o /tmp/cc_corps -w '%{http_code}' "$@"; }
jeton() { curl -s -X POST "$API/auth/login" -H "$JSON" -d "{\"nom\":\"$1\",\"motDePasse\":\"$2\"}" | sed -n 's/.*"jeton":"\([^"]*\)".*/\1/p'; }

echo "T1 - Connexion"
verifier "login correct" 200 "$(statut -X POST "$API/auth/login" -H "$JSON" -d '{"nom":"officer.ieee","motDePasse":"officer123"}')"
verifier "login incorrect" 401 "$(statut -X POST "$API/auth/login" -H "$JSON" -d '{"nom":"officer.ieee","motDePasse":"faux"}')"
verifier "login sans mot de passe" 400 "$(statut -X POST "$API/auth/login" -H "$JSON" -d '{"nom":"officer.ieee"}')"
OFF=$(jeton officer.ieee officer123); ETU=$(jeton yassine etudiant123)
AO="Authorization: Bearer $OFF"; AE="Authorization: Bearer $ETU"

echo "T2 - CRUD complet sur /salles"
NOM="Salle test $RANDOM"
verifier "POST /salles" 201 "$(curl -s -D /tmp/cc_entetes -o /tmp/cc_corps -w '%{http_code}' -X POST "$API/salles" -H "$AO" -H "$JSON" -d "{\"nom\":\"$NOM\",\"capacite\":30,\"type\":\"LABO\"}")"
LOC=$(grep -i '^Location:' /tmp/cc_entetes | tr -d '\r' | awk '{print $2}'); ID=${LOC##*/}
echo "        Location: $LOC"
verifier "GET /salles/$ID" 200 "$(statut "$API/salles/$ID")"
verifier "PUT /salles/$ID" 200 "$(statut -X PUT "$API/salles/$ID" -H "$AO" -H "$JSON" -d "{\"nom\":\"$NOM\",\"capacite\":35,\"type\":\"LABO\"}")"
verifier "DELETE /salles/$ID" 204 "$(statut -X DELETE "$API/salles/$ID" -H "$AO")"
verifier "GET après suppression" 404 "$(statut "$API/salles/$ID")"
verifier "capacité 0 refusée" 400 "$(statut -X POST "$API/salles" -H "$AO" -H "$JSON" -d '{"nom":"Salle vide","capacite":0}')"
verifier "nom déjà pris" 409 "$(statut -X POST "$API/salles" -H "$AO" -H "$JSON" -d '{"nom":"Amphi A","capacite":10}')"
verifier "liste vide = 200" 200 "$(statut "$API/evenements?date=2099-01-01")"

echo "T3 - Événement sur un créneau occupé"
JOUR=$(date -d "+$((RANDOM % 300 + 400)) days" +%F 2>/dev/null || date -v+500d +%F)
EVT="{\"titre\":\"Test conflit\",\"clubId\":1,\"salleId\":2,\"debut\":\"${JOUR}T10:00\",\"fin\":\"${JOUR}T12:00\"}"
verifier "1re réservation" 201 "$(statut -X POST "$API/evenements" -H "$AO" -H "$JSON" -d "$EVT")"
verifier "même créneau" 409 "$(statut -X POST "$API/evenements" -H "$AO" -H "$JSON" -d "$EVT")"
echo "        corps : $(cat /tmp/cc_corps)"

echo "T4 - Écriture refusée"
verifier "POST en tant qu'étudiant" 403 "$(statut -X POST "$API/clubs" -H "$AE" -H "$JSON" -d '{"nom":"Club pirate"}')"
verifier "POST sans jeton" 401 "$(statut -X POST "$API/clubs" -H "$JSON" -d '{"nom":"Club pirate"}')"
verifier "jeton falsifié" 401 "$(statut "$API/me" -H "Authorization: Bearer abc.def.ghi")"

echo "T5 - Supprimer une salle utilisée"
verifier "DELETE /salles/2" 409 "$(statut -X DELETE "$API/salles/2" -H "$AO")"
echo "        corps : $(cat /tmp/cc_corps)"

echo "Autres"
verifier "GET /me (étudiant)" 200 "$(statut "$API/me" -H "$AE")"
verifier "GET /me/qr" 200 "$(statut "$API/me/qr" -H "$AE")"
verifier "GET /classement" 200 "$(statut "$API/classement")"
verifier "GET /planning.xml" 200 "$(statut "$API/planning.xml")"

echo; echo "Résultat : $ok OK, $ko KO"
[ "$ko" -eq 0 ]
