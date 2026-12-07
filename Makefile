.PHONY: build install clean stop prod prod-install emulator test coverage coverage-report detekt screenshots icon icons version

# Default task: Builds the debug APK
build:
	@echo "Building Debug APK..."
	./gradlew assembleDebug

prod:
	@echo "Building Production APK and copying it to desktop..."
	./gradlew assembleRelease
	cp app/build/outputs/apk/release/app-release.apk ~/Mutual/app-release.apk

# Launches the emulator if no device is connected and waits for boot
emulator:
	@if ! adb devices | grep -wq "device"; then \
		echo "No device detected. Starting emulator..."; \
		~/repos/scripts/emulator.sh; \
		echo "Waiting for emulator to initialize..."; \
		adb wait-for-device; \
		echo "Waiting for boot to complete..."; \
		until [ "$$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do \
			sleep 2; \
		done; \
		echo "Device ready."; \
	else \
		echo "Device/Emulator already running."; \
	fi

# Builds and installs the built APK to a connected device or emulator
dev-install: emulator
	@echo "Building and installing to device..."
	./gradlew installDebug

# Installs the production APK to a connected device or emulator
install: emulator
	@echo "Installing Production APK..."
	./gradlew installRelease

# Cleans the build directory to save disk space
clean:
	@echo "Cleaning build artifacts..."
	./gradlew clean

stop:
	@echo "Stopping gradle daemon..."
	./gradlew --stop

# Full verification suite: detekt + compose-rules + strict lint + unit/UI tests + coverage floor
test:
	@echo "Running full check (detekt, lint, unit/UI tests, coverage)..."
	./gradlew detekt lintDebug testDebugUnitTest koverVerifyDebug koverLogDebug

# Runs tests and prints coverage summary to terminal
coverage:
	@echo "Computing test coverage..."
	./gradlew koverLogDebug

# Generates HTML and XML coverage reports
coverage-report:
	@echo "Generating Kover HTML & XML coverage reports..."
	./gradlew koverHtmlReportDebug koverXmlReportDebug
	@echo "HTML report generated at: app/build/reports/kover/htmlDebug/index.html"

# Static analysis: complexity, naming, dead code. Zero-baseline enforced.
# See config/detekt.yml
detekt:
	@echo "Running detekt..."
	./gradlew detekt

# Captures Fastlane/README screenshots (1=timeline, 2=monthly, 3=graph, 4=settings)
# into fastlane/metadata/android/en-US/images/phoneScreenshots/ at 1080x2400 in dark mode
# with Material You colors. Needs one running Android 12+ emulator; set ANDROID_SERIAL
# when several devices are attached. Uses a temporary emulator user so app data stays untouched.
screenshots:
	@echo "Capturing screenshots..."
	./scripts/screenshots.sh

# Regenerates icon_round.png, fastlane store icons, and Android mipmaps from icon.svg
icon icons:
	@./scripts/generate_icons.py

# Syncs app/build.gradle.kts with VERSION, or updates to a new version (e.g. make version v=0.4.8)
version:
	@./scripts/sync_version.py $(v)
