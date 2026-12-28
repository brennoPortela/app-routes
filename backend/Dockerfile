# Imagem do backend para o Cloud Run.
#
# O Gradle roda FORA do Docker: o build raiz carrega os plugins do Android, que
# pedem o Android SDK. A imagem so recebe os .jar prontos:
#
#   ./gradlew :backend:installDist
#   docker build -f backend/Dockerfile -t backend backend/build/install/backend
#
# O contexto e a pasta da distribuicao, nao a raiz: assim o backend/.env e o
# local.properties nunca entram na imagem. As variaveis vem do Cloud Run.
FROM eclipse-temurin:21-jre

RUN useradd --system --no-create-home --uid 10001 backend

WORKDIR /app
COPY lib/ /app/lib/

USER 10001

# O Cloud Run define PORT (8080 por padrao); o backend le essa variavel.
EXPOSE 8080

# Sem shell no meio: o SIGTERM do Cloud Run chega direto na JVM.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Dfile.encoding=UTF-8", "-cp", "/app/lib/*", "com.xateenergia.vendedoresminum.backend.MainKt"]
