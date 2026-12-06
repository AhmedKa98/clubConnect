@echo off
REM Crée un certificat auto-signé pour le connecteur HTTPS de Tomcat (port 8443).
REM Usage : tomcat\generer-keystore.bat [adresse IP du PC sur le Wi-Fi]
set IP=%1
if "%IP%"=="" set IP=127.0.0.1
cd /d "%~dp0"
keytool -genkeypair -alias clubconnect -keyalg RSA -keysize 2048 -validity 365 ^
  -storetype PKCS12 -keystore keystore.p12 -storepass changeit -keypass changeit ^
  -dname "CN=ClubConnect FSS, OU=LSI3, O=FSS, L=Sfax, C=TN" ^
  -ext "SAN=dns:localhost,ip:127.0.0.1,ip:%IP%"
echo keystore.p12 cree. Copiez-le dans %%CATALINA_HOME%%\conf\ puis ajoutez le connecteur de server-https.xml a conf\server.xml.
