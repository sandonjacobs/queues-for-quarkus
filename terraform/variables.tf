variable "cc_org_id" {
    type = string
    description = "The Confluent Cloud  organization ID to use for this deployment."
}

variable "cc_project_name" {
    type = string
    description = "The Confluent Cloud project name to use for this deployment."
    default = "queues-for-quarkus"
}

variable "cloud_provider" {
    type = string
    description = "The cloud provider to use for this deployment. Valid values are: AWC, GCP, AZURE."
    default = "AWS"
}

variable "cloud_region" {
  type = string
  description = "Cloud provider region to use for this deployment. See cloud provider docs for valid values. (us-east-2 for AWS, us-central1 for GCP, eastus for Azure)."
  default = "us-east-2"
}

variable "environment_name" {
    type = string
    description = "The Confluent Cloud environment name to use for this deployment."
    default = "quarkus-starter-env"
}

variable "kafka_cluster_name" {
    type = string
    description = "The Confluent Cloud Kafka cluster name to use for this deployment."
    default = "queues-for-quarkus"
}