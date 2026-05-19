FROM gradle:jdk21-alpine AS build
WORKDIR /workspace
COPY . .
RUN gradle :server:installDist --no-daemon

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /workspace/server/build/install/server /app
USER app
EXPOSE 8080
CMD ["./bin/server"]