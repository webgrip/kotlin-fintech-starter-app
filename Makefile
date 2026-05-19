.PHONY: help clean build test lint format validate up down logs shell
.PHONY: android-build-debug android-install-debug android-run android-logcat
.PHONY: phone-api phone-web-build phone-web

PHONE_APP_ID ?= com.webgrip.kotlin.demo
PHONE_WEB_PORT ?= 8081
HOST_IP ?= $(shell hostname -I | awk '{print $$1}')

# Default target
help:
	@echo "kotlin-demo Makefile targets:"
	@echo ""
	@echo "Development:"
	@echo "  make build          - Build all modules"
	@echo "  make clean          - Clean build artifacts"
	@echo "  make test           - Run all tests (unit + integration)"
	@echo "  make test-unit      - Run unit tests only"
	@echo "  make test-integration - Run integration tests (requires Docker)"
	@echo "  make lint           - Run ktlint and detekt checks"
	@echo "  make format         - Auto-format Kotlin code with ktlint"
	@echo ""
	@echo "Quality:"
	@echo "  make validate       - Full validation (clean build, lint, tests, coverage)"
	@echo "  make coverage       - Generate code coverage report"
	@echo "  make sbom           - Generate SBOM (Software Bill of Materials)"
	@echo ""
	@echo "Local Stack:"
	@echo "  make up             - Start Docker Compose stack (Postgres + app)"
	@echo "  make down           - Stop Docker Compose stack"
	@echo "  make logs           - Follow app logs (docker-compose)"
	@echo "  make shell          - Open database shell (psql)"
	@echo ""
	@echo "Server & UI:"
	@echo "  make server-run     - Run Ktor server locally"
	@echo "  make ui-run         - Run Compose workbench (Desktop)"
	@echo ""
	@echo "Phone (Android/Web):"
	@echo "  make android-build-debug   - Build Android debug APK"
	@echo "  make android-install-debug - Install debug APK to connected Android device"
	@echo "  make android-run           - Launch app on connected Android device"
	@echo "  make android-logcat        - Tail logs for the Android app"
	@echo "  make phone-api             - Show LAN API URL to use from phone"
	@echo "  make phone-web-build       - Build web app distribution for phone browser"
	@echo "  make phone-web             - Serve web distribution on LAN for phone browser"
	@echo ""
	@echo "Helm:"
	@echo "  make helm-lint      - Validate Helm chart"
	@echo "  make helm-template  - Generate Helm manifests (dry-run)"
	@echo ""

# Clean
clean:
	./gradlew clean

# Build
build:
	./gradlew build -x test

# Tests
test:
	./gradlew :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon

test-unit:
	./gradlew :shared:jvmTest --no-daemon

test-integration:
	./gradlew :server:test --no-daemon

# Linting & Formatting
lint:
	./gradlew ktlintCheckAll detektAll --no-daemon

format:
	./gradlew ktlintFormat --no-daemon

# Validation
validate: clean lint
	./gradlew :shared:jvmTest :server:test :composeApp:compileKotlinJvm koverXmlReport --no-daemon

coverage:
	./gradlew koverXmlReport --no-daemon
	@echo "Coverage report: build/reports/kover/report.xml"

sbom:
	./gradlew cyclonedxBom --no-daemon
	@echo "SBOM: build/reports/bom.json"

# Docker Compose Stack
up:
	docker-compose up -d
	@echo "Waiting for services to be ready..."
	@sleep 5
	@echo "Stack is up. Check health: curl http://localhost:8080/health"

down:
	docker-compose down

logs:
	docker-compose logs -f app

shell:
	docker-compose exec postgres psql -U fintech -d fintech

# Server & UI
server-run:
	./gradlew :server:run

ui-run:
	./gradlew :composeApp:run

# Android device targets (requires Android SDK platform-tools / adb)
android-build-debug:
	./gradlew :composeApp:assembleDebug --no-daemon

android-install-debug: android-build-debug
	@if ! command -v adb >/dev/null 2>&1; then \
		echo "adb not found. Install Android platform-tools first."; \
		exit 1; \
	fi
	adb install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk

android-run:
	@if ! command -v adb >/dev/null 2>&1; then \
		echo "adb not found. Install Android platform-tools first."; \
		exit 1; \
	fi
	adb shell monkey -p $(PHONE_APP_ID) -c android.intent.category.LAUNCHER 1

android-logcat:
	@if ! command -v adb >/dev/null 2>&1; then \
		echo "adb not found. Install Android platform-tools first."; \
		exit 1; \
	fi
	adb logcat --pid=$$(adb shell pidof -s $(PHONE_APP_ID))

# Phone browser targets (LAN)
phone-api:
	@echo "Use this API base URL on your phone: http://$(HOST_IP):8080"

phone-web-build:
	./gradlew :composeApp:wasmJsBrowserDistribution --no-daemon

phone-web: phone-web-build
	@echo "Serving web app at http://$(HOST_IP):$(PHONE_WEB_PORT)"
	@echo "Open that URL from your phone (same Wi-Fi network)."
	python3 -m http.server $(PHONE_WEB_PORT) --bind 0.0.0.0 --directory composeApp/build/dist/wasmJs/productionExecutable

# Helm
helm-lint:
	helm lint deploy/helm/kotlin-fintech-starter/ || echo "Note: Helm chart not yet present; see docs/BEST_OF_BOTH_INTEGRATION_PLAN.md Phase 2"

helm-template:
	helm template kotlin-fintech-starter deploy/helm/kotlin-fintech-starter/ \
		--values deploy/helm/kotlin-fintech-starter/values.yaml \
		--debug || echo "Note: Helm chart not yet present; see docs/BEST_OF_BOTH_INTEGRATION_PLAN.md Phase 2"

# Convenience targets
ci: clean lint test sbom
	@echo "CI pipeline completed successfully"

dev-setup: up
	@echo "Dev environment ready!"
	@echo "Next steps:"
	@echo "  1. Run server: make server-run"
	@echo "  2. Run UI: make ui-run (in another terminal)"
	@echo "  3. Check health: curl http://localhost:8080/health"
	@echo "  4. Test payment: curl -X POST http://localhost:8080/payments ..."

# Watch mode (requires entr; install with: brew install entr)
watch-lint:
	find . -name "*.kt" -not -path "*/build/*" | entr make lint

watch-test:
	find . -name "*.kt" -not -path "*/build/*" | entr make test
