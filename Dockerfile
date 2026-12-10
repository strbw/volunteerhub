# Stage 1: Build & chạy Unit Test bằng Maven (JDK 21)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package

# Stage 2: Chạy ứng dụng trên Apache Tomcat 9 (Servlet 4.0 / javax.*)
FROM tomcat:9.0-jdk21-temurin

ENV TZ=Asia/Ho_Chi_Minh \
    UPLOAD_DIR=/var/lib/volunteerhub/uploads \
    PORT=8080 \
    CATALINA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -Djava.security.egd=file:/dev/./urandom"

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && rm -rf /usr/local/tomcat/webapps/* \
    && mkdir -p /var/lib/volunteerhub/uploads/avatars \
                /var/lib/volunteerhub/uploads/proofs \
                /var/lib/volunteerhub/uploads/finance-proofs \
    && cp /usr/local/tomcat/conf/server.xml /usr/local/tomcat/conf/server.xml.orig

COPY --from=build /app/target/volunteerhub.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -fsS "http://localhost:${PORT:-8080}/health" || exit 1

# Hỗ trợ biến PORT động (Render/Railway) và bật nén GZIP từ bản gốc server.xml.orig
CMD ["sh", "-c", "sed \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\" compression=\\\"on\\\"/\" /usr/local/tomcat/conf/server.xml.orig > /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
