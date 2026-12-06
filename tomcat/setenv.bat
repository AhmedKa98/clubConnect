@echo off
REM Tomcat 10.1 et ce WAR exigent Java 17 : si le JDK 17 d'IntelliJ existe, Tomcat l'utilise (meme si JAVA_HOME = Java 8)
if exist "%USERPROFILE%\.jdks\openjdk-17.0.2\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-17.0.2"
REM A copier dans %CATALINA_HOME%\bin\setenv.bat : Tomcat le lit au demarrage.
set "DB_URL=jdbc:mysql://localhost:3307/clubconnect?useSSL=false&allowPublicKeyRetrieval=true"
set "DB_USER=clubconnect"
set "DB_PASS=clubconnect"
set "APP_SECRET=remplacez-moi-par-une-longue-chaine-aleatoire"
set "PUBLIC_URL=https://localhost:8443/clubconnect"
REM Accents corrects dans les journaux ; adresse annoncee par RMI aux clients d'autres machines
set "CATALINA_OPTS=%CATALINA_OPTS% -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Djava.rmi.server.hostname=localhost"
