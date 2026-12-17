# Common tasks. Run `make help` to list them.

PKG := com.cubeapm.cubeshop.android.kotlin
GRADLE := ./gradlew

.PHONY: help backend backend-stop build install run stop scenario anr background logcat

help: ## List the available targets
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F ':.*## ' '{printf "  %-14s %s\n", $$1, $$2}'

backend: ## Start the sample backend on port 8000
	docker compose up -d --build

backend-stop: ## Stop the sample backend
	docker compose down

build: ## Build the debug APK
	$(GRADLE) assembleDebug

install: ## Build and install the app on the running emulator or device
	$(GRADLE) installDebug

run: install ## Install and launch the app
	adb reverse tcp:8000 tcp:8000
	adb shell am start -n $(PKG)/.MainActivity

stop: ## Force-stop the app (send it to the background first, see README)
	adb shell am force-stop $(PKG)

scenario: ## Run a scenario by id, e.g. make scenario S=http-server-error
	@test -n "$(S)" || (echo "usage: make scenario S=<id>  (ids are listed in README)"; exit 1)
	adb shell am start -a android.intent.action.VIEW -d "cubeshop-android-kotlin://scenario/$(S)" $(PKG)

anr: ## Produce a real ANR and close the app from the ANR dialog
	./scripts/anr.sh

background: ## Send the app to the background (ends the session, sends buffered data)
	adb shell input keyevent KEYCODE_HOME

logcat: ## Show the app's own logs
	adb logcat -s CubeShop
