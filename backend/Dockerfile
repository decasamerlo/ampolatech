# syntax=docker/dockerfile:1@sha256:572cebbc2b15e6f84c077742952674889cb63cd5e9b80abdffcbe587b6f19183

# Built from the repository root, since the build generates the web adapter
# from api/openapi.yaml. Dockerfile.dockerignore sends only api/ and backend/.

# Docker Hub's Temurin build, which can trail the one mise.lock pins.
FROM eclipse-temurin:25.0.4.1_1-jdk AS build
WORKDIR /workspace
COPY api/ api/
COPY backend/ backend/
WORKDIR /workspace/backend
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon :app:bootJar

FROM eclipse-temurin:25.0.4.1_1-jre
# uid and gid 999, written out: useradd --system takes the highest free
# number below 1000, which another account in the base image would change.
# A server hands the backend its password files owned by 999 at mode 400,
# the uid PostgreSQL's image runs as, so both containers read them.
RUN groupadd --system --gid 999 ampolatech \
    && useradd --system --uid 999 --gid ampolatech ampolatech
COPY --from=build /workspace/backend/app/build/libs/ampolatech.jar /opt/ampolatech/ampolatech.jar
USER ampolatech
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/opt/ampolatech/ampolatech.jar"]
