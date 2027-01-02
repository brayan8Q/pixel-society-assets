#!/bin/bash
# Pasa los personajes de la app (Java) a monito.js para la pagina. Necesita JDK y Maven.
set -e
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
T=${TRABAJO:-$(mktemp -d)}
mkdir -p "$T/lib" "$T/clases" "$T/compila" "$T/sale"
if [ -z "$(ls "$T/lib")" ]; then
  for a in teavm-tooling teavm-jso teavm-classlib; do deps+="<dependency><groupId>org.teavm</groupId><artifactId>$a</artifactId><version>0.14.1</version></dependency>"; done
  echo "<project><modelVersion>4.0.0</modelVersion><groupId>x</groupId><artifactId>x</artifactId><version>1</version><dependencies>$deps</dependencies></project>" > "$T/pom.xml"
  mvn -q -B -f "$T/pom.xml" dependency:copy-dependencies -DoutputDirectory="$T/lib"
fi
motor=../fondo-vivo/app/java/com/pixelsociety/fondovivo
javac -nowarn -d "$T/clases" -cp "$T/lib/*" $motor/{Lienzo,Paleta,Aspecto,Volumen,Persona,Interior,Lugares,Comercios,Hogar,Escenario,Mundo,Sprites,Clientela,Cafeteria}.java Closet.java
javac -d "$T/compila" -cp "$T/lib/*" Compila.java
java -cp "$T/compila:$T/clases:$T/lib/*" Compila "$T/clases" "$T/sale"
cp "$T/sale/monito.js" .
ls -l monito.js
