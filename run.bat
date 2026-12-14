@echo off
REM Usage:  set DB_USER=root & set DB_PASS=secret & run.bat [port]
cd /d "%~dp0"
if not exist lib\mysql-connector-j-8.4.0.jar (
  echo Downloading MySQL Connector/J 8.4.0 ...
  mkdir lib 2>nul
  curl -fL -o lib\mysql-connector-j-8.4.0.jar https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar
)
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out -cp "lib/*" @sources.txt && java -cp "out;lib/*" com.busbook.Main %*
