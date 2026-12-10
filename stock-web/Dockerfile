# 第一階段：用 Maven 編譯出 jar 檔
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY settings.xml .
COPY pom.xml .
COPY src ./src
# -s settings.xml：改用 Google 鏡像下載套件（官方站常回 429 Too Many Requests）
RUN mvn -s settings.xml -B -ntp package -DskipTests

# 第二階段：只放執行需要的 Java 環境與 jar 檔
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
# Render 免費方案記憶體 512 MB，限制 Java 只用其中一部分
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
