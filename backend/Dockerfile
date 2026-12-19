# syntax=docker/dockerfile:1

# ---------- 1ª fase: compila o projeto ----------
# Esta fase tem o JDK e o Maven, e é descartada no fim: nada dela vai para a imagem final.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# O cache guarda as dependências baixadas entre um build e outro.
# Os testes não rodam aqui: eles precisam do Docker (Testcontainers) e já rodam no GitHub Actions.
RUN --mount=type=cache,target=/root/.m2 sh mvnw -q -B package -DskipTests

# Separa o .jar em camadas. As bibliotecas quase nunca mudam, então numa versão nova
# o servidor só baixa de novo a camada com o nosso código, que é pequena.
RUN java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination extraido

# ---------- 2ª fase: a imagem que vai para o ar ----------
# Só o JRE (para rodar), sem compilador nem código-fonte.
FROM eclipse-temurin:21-jre
WORKDIR /app

# Um usuário sem privilégios: se alguém explorar uma falha na API, não é root dentro do container.
RUN useradd --system --uid 10001 --no-create-home vintem

COPY --from=build /app/extraido/dependencies/ ./
COPY --from=build /app/extraido/spring-boot-loader/ ./
COPY --from=build /app/extraido/snapshot-dependencies/ ./
COPY --from=build /app/extraido/application/ ./

# Liga a imagem ao repositório na página do GitHub.
LABEL org.opencontainers.image.source=https://github.com/spptz/vintem-bank

USER vintem
EXPOSE 8080

# Forma de lista (sem shell): o Java recebe direto o aviso de parada e termina o que está fazendo antes de sair.
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
