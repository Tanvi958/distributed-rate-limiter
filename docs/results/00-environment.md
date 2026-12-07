# 00 – Test Environment

- OS: Windows, tests driven by Windows PowerShell 5.1
- Application: Spring Boot service on port 8081
- Java: 25.0.1 
- Redis: 7.4.11, Docker image `redis:7`, started with `docker compose up -d`

## Note on earlier runs

Naive runs 1 to 6 in `01-race-condition.md`, and the first sliding-window memory numbers, were made against a local Windows Redis 5.0.14 that occupied port 6379 before the Docker container could start. Everything was re-run on Docker Redis 7.4.11 and noted in each document.