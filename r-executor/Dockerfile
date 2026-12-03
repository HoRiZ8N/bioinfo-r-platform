FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -pl r-executor -am package -DskipTests

FROM rocker/r-ver:4.4.2 AS r-runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends zlib1g-dev \
    && rm -rf /var/lib/apt/lists/*
RUN install2.r --error --skipinstalled jsonlite BiocManager \
    && Rscript -e 'BiocManager::install("Biostrings", ask = FALSE, update = FALSE); library(Biostrings)'

FROM r-runtime
ENV JAVA_HOME=/opt/java/openjdk \
    PATH=/opt/java/openjdk/bin:$PATH \
    LANG=C.UTF-8 \
    SCRIPTS_DIR=/opt/r-scripts \
    WORK_DIR=/var/lib/r-executor/jobs \
    CACHE_DIR=/var/lib/r-executor/cache
COPY --from=eclipse-temurin:21-jre /opt/java/openjdk /opt/java/openjdk
RUN useradd --system --uid 10001 --create-home app \
    && mkdir -p /var/lib/r-executor/jobs /var/lib/r-executor/cache \
    && chown -R app /var/lib/r-executor
WORKDIR /app
COPY --from=build /src/r-executor/target/app.jar app.jar
COPY r-scripts /opt/r-scripts
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-jar", "app.jar"]
