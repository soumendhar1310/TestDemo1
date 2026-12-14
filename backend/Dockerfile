FROM eclipse-temurin:21-jdk AS build
ARG MAVEN_MIRROR_URL=
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN chmod +x mvnw \
 && mkdir -p /root/.m2 \
 && if [ -n "$MAVEN_MIRROR_URL" ]; then \
      printf '<settings><mirrors><mirror><id>central</id><mirrorOf>*</mirrorOf><url>%s</url></mirror></mirrors></settings>\n' "$MAVEN_MIRROR_URL" > /root/.m2/settings.xml; \
    fi
RUN if [ -n "$MAVEN_MIRROR_URL" ]; then export MVNW_REPOURL="$MAVEN_MIRROR_URL"; fi; ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN if [ -n "$MAVEN_MIRROR_URL" ]; then export MVNW_REPOURL="$MAVEN_MIRROR_URL"; fi; ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system --create-home app && mkdir -p /data && chown app /data
WORKDIR /app
COPY --from=build /app/target/onboarding-backend.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
