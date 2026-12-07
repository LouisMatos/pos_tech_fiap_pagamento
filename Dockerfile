FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

RUN chmod +x mvnw && \
    sed -i 's/\r$//' mvnw && \
    ./mvnw -q dependency:go-offline

COPY src src

RUN ./mvnw -q package -DskipTests

FROM eclipse-temurin:21-jre

RUN groupadd --system app && useradd --system --gid app app

# DocumentDB (hom/prod) exige TLS com certificado da CA da AWS para RDS/DocumentDB, que não
# está no cacerts padrão da JVM (sem isso: PKIX path building failed). O keytool só importa o
# 1o certificado de um PEM, então o bundle é separado em um arquivo por certificado.
ADD https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem /tmp/rds-global-bundle.pem
RUN cd /tmp \
    && awk '/-----BEGIN CERTIFICATE-----/{n++} {print > ("rds-ca-" n ".pem")}' rds-global-bundle.pem \
    && for f in rds-ca-*.pem; do \
         keytool -importcert -noprompt -cacerts -storepass changeit -alias "aws-${f%.pem}" -file "$f" >/dev/null; \
       done \
    && rm -f /tmp/rds-*.pem /tmp/rds-global-bundle.pem

WORKDIR /app

COPY --from=build /app/target/jlapp-pagamento-0.0.1-SNAPSHOT.jar app.jar

USER app

ENTRYPOINT ["java", "-jar", "app.jar"]
