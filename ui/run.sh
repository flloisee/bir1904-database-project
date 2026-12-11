#!/bin/sh
# Compile and launch the Swing UI. Requires the bir_1904 database to be loaded.
cd "$(dirname "$0")" || exit 1
CP="bin:lib/mysql-connector-j-9.7.0.jar"
javac -d bin -cp lib/mysql-connector-j-9.7.0.jar src/*.java || exit 1
exec java -cp "$CP" MainFrame
