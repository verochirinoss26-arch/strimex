# Strimex en Render: compila el servidor Java y lo abre con PostgreSQL (Neon).
FROM eclipse-temurin:17-jdk AS compilar
WORKDIR /app
COPY backend/src backend/src
COPY backend/lib backend/lib
RUN find backend/src -name "*.java" > fuentes.txt && javac -encoding UTF-8 -d clases -cp "backend/lib/*" @fuentes.txt

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=compilar /app/clases clases
COPY backend/lib backend/lib
COPY frontend frontend
COPY base_datos base_datos
ENV JAVA_TOOL_OPTIONS="-Xmx300m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8"
CMD ["java", "-cp", "clases:backend/lib/*", "strimex.Arranque"]
