resource "confluent_kafka_topic" "user-profile-avro" {

  kafka_cluster {
    id = confluent_kafka_cluster.kafka_cluster.id
  }
  rest_endpoint = confluent_kafka_cluster.kafka_cluster.rest_endpoint

  topic_name = "user-profile-avro"
  partitions_count = 3
  config = {
    "cleanup.policy" = "delete"
    "retention.ms" = 604800000
  }

  credentials {
    key    = confluent_api_key.app-manager-kafka-api-key.id
    secret = confluent_api_key.app-manager-kafka-api-key.secret
  }

  lifecycle {
    prevent_destroy = false
  }
}

resource "confluent_schema" "user-profile-avro-schema" {

  schema_registry_cluster {
    id = data.confluent_schema_registry_cluster.advanced.id
  }

  rest_endpoint = data.confluent_schema_registry_cluster.advanced.rest_endpoint
  subject_name = "${confluent_kafka_topic.user-profile-avro.topic_name}-value"
  format = "AVRO"
  schema = file("../src/main/avro/UserProfile.avsc")

  credentials {
    key    = confluent_api_key.env-manager-schema-registry-api-key.id
    secret = confluent_api_key.env-manager-schema-registry-api-key.secret
  }

  lifecycle {
    prevent_destroy = false
  }
}