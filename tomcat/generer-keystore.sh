#!/usr/bin/env bash
# Crée un certificat auto-signé pour le connecteur HTTPS de Tomcat (port 8443).
# Usage : ./tomcat/generer-keystore.sh [adresse IP du PC sur le Wi-Fi, pour le téléphone]
IP="${1:-127.0.0.1}"
cd "$(dirname "$0")"
keytool -genkeypair -alias clubconnect -keyalg RSA -keysize 2048 -validity 365 \
  -storetype PKCS12 -keystore keystore.p12 -storepass changeit -keypass changeit \
  -dname "CN=ClubConnect FSS, OU=LSI3, O=FSS, L=Sfax, C=TN" \
  -ext "SAN=dns:localhost,ip:127.0.0.1,ip:$IP"
echo "keystore.p12 créé. Copiez-le dans \$CATALINA_HOME/conf/ puis ajoutez le connecteur de server-https.xml à conf/server.xml."
