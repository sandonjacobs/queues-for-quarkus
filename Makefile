JQ := docker run -i --rm ghcr.io/jqlang/jq

.PHONY: help dev-local dev-cc send generate cc-provision cc-destroy _check-app _check-app-stopped _check-confluent _check-terraform _check-env

help:
	@echo ""
	@echo "  🚀 queues-for-quarkus — Kafka Share Groups demo"
	@echo ""
	@echo "  App"
	@echo "  ───────────────────────────────────────────────"
	@echo "  make dev-local      🛠️  Start app with Quarkus Dev Services (local Kafka + Schema Registry)"
	@echo "  make dev-cc         ☁️  Start app connected to Confluent Cloud"
	@echo ""
	@echo "  Data"
	@echo "  ───────────────────────────────────────────────"
	@echo "  make send           📨  Publish 100 UserProfile events to Kafka"
	@echo "  make generate       👀  Preview 10 UserProfile events as JSON (no publishing)"
	@echo ""
	@echo "  Infrastructure"
	@echo "  ───────────────────────────────────────────────"
	@echo "  make cc-provision   🌩️  Provision Confluent Cloud environment via Terraform"
	@echo "  make cc-destroy     💣  Destroy the Confluent Cloud environment (with confirmation)"
	@echo ""

dev-local:
	./gradlew quarkusDev

dev-cc: _check-env
	./gradlew quarkusDev -Dquarkus.profile=confluent-cloud

_check-env:
	@test -f .env || \
		(echo "❌ .env file not found. Run 'make cc-provision' then populate .env with the outputs."; exit 1)
	@for var in CC_BROKER KAFKA_KEY_ID KAFKA_KEY_SECRET CC_SCHEMA_REGISTRY_URL SCHEMA_REGISTRY_KEY_ID SCHEMA_REGISTRY_KEY_SECRET; do \
		val=$$(grep "^$$var=" .env 2>/dev/null | cut -d= -f2- | tr -d '"'); \
		if [ -z "$$val" ] || echo "$$val" | grep -q "^<"; then \
			echo "❌ $$var is missing or unpopulated in .env"; \
			exit 1; \
		fi; \
	done
	@echo "✅ .env looks good"

_check-app:
	@curl -s --connect-timeout 2 http://localhost:8080 > /dev/null 2>&1 || \
		(echo "Quarkus app is not running on port 8080. Start it with 'make dev-local' or 'make dev-cc'."; exit 1)

send: _check-app
	curl -s http://localhost:8080/user-profile/send

generate: _check-app
	curl -s http://localhost:8080/user-profile/generate | $(JQ) .

cc-provision: _check-confluent _check-terraform
	@echo "Make sure you are authenticated: confluent login"

	terraform -chdir=terraform init
	terraform -chdir=terraform apply -auto-approve

	@echo "✅ Terraform provisioning complete. Now updating .env file with outputs..."
	@echo "   (If you already have a .env file, it will be overwritten.)"

	@echo "\n\n"
	terraform -chdir=terraform output -json | \
		$(JQ) -r 'to_entries[] | .key + "=" + (.value.value | tostring)' | while read -r line ; do echo "$$line"; done > .env

	@echo "\n\n"
	@echo "✅ .env file updated"

cc-destroy: _check-confluent _check-terraform _check-app-stopped
	@echo "⚠️  This will permanently destroy your Confluent Cloud environment."
	@printf "   Are you sure? [y/N] "; \
	read confirm; \
	[ "$$confirm" = "y" ] || [ "$$confirm" = "Y" ] || (echo "Aborted."; exit 1)
	terraform -chdir=terraform destroy -auto-approve
	@echo "🧹 Cleaning up Terraform state and local artifacts..."
	rm -f .env
	rm -rf terraform/.terraform terraform/.terraform.lock.hcl
	rm -f terraform/terraform.tfstate terraform/terraform.tfstate.backup
	rm -f terraform/tfplan terraform/terraform.tfvars terraform/terraform.tfvars.json
	@echo "✅ Cleanup complete"

_check-app-stopped:
	@curl -s --connect-timeout 2 http://localhost:8080 > /dev/null 2>&1 && \
		(echo "❌ Quarkus app is still running on port 8080. Stop it before destroying the environment."; exit 1) || true

_check-confluent:
	@which confluent > /dev/null 2>&1 || \
		(echo "Confluent CLI is not installed. Visit https://docs.confluent.io/confluent-cli/current/install.html"; exit 1)

_check-terraform:
	@which terraform > /dev/null 2>&1 || \
		(echo "Terraform is not installed. Visit https://developer.hashicorp.com/terraform/install"; exit 1)
