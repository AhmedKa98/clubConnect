#!/usr/bin/env bash
# À copier dans $CATALINA_HOME/bin/setenv.sh : Tomcat le lit au démarrage.
# Les valeurs viennent du fichier .env du dépôt (copie de .env.example).
export DB_URL="${DB_URL:-jdbc:mysql://localhost:3307/clubconnect?useSSL=false&allowPublicKeyRetrieval=true}"
export DB_USER="${DB_USER:-clubconnect}"
export DB_PASS="${DB_PASS:-clubconnect}"
export APP_SECRET="${APP_SECRET:-remplacez-moi-par-une-longue-chaine-aleatoire}"
export PUBLIC_URL="${PUBLIC_URL:-https://localhost:8443/clubconnect}"
# Accents corrects dans les journaux ; adresse annoncée par RMI aux clients d'autres machines
export CATALINA_OPTS="$CATALINA_OPTS -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Djava.rmi.server.hostname=${RMI_HOSTNAME:-localhost}"
