output "alb_dns_name" {
  description = "Public URL for API Gateway"
  value       = aws_lb.api_alb.dns_name
}

output "rds_endpoint" {
  description = "PostgreSQL DB connection endpoint"
  value       = aws_db_instance.postgres.endpoint
}

output "ecs_cluster_name" {
  description = "ECS cluster name"
  value       = aws_ecs_cluster.main.name
}
