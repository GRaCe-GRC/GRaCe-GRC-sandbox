#!/bin/bash
set -euo pipefail

bucket=grace-grc-regulatory-files
topic=regulation-ingested
queue=regulatory-engine-regulation-ingested
dlq=regulatory-engine-regulation-ingested-dlq

awslocal s3api create-bucket --bucket "$bucket"
awslocal s3api put-bucket-versioning --bucket "$bucket" --versioning-configuration Status=Enabled

topic_arn=$(awslocal sns create-topic --name "$topic" --query TopicArn --output text)

dlq_url=$(awslocal sqs create-queue --queue-name "$dlq" --query QueueUrl --output text)
dlq_arn=$(awslocal sqs get-queue-attributes --queue-url "$dlq_url" --attribute-names QueueArn --query Attributes.QueueArn --output text)

queue_attributes=$(python3 -c 'import json, sys; print(json.dumps({"RedrivePolicy": json.dumps({"deadLetterTargetArn": sys.argv[1], "maxReceiveCount": "5"})}))' "$dlq_arn")
queue_url=$(awslocal sqs create-queue --queue-name "$queue" --attributes "$queue_attributes" --query QueueUrl --output text)
queue_arn=$(awslocal sqs get-queue-attributes --queue-url "$queue_url" --attribute-names QueueArn --query Attributes.QueueArn --output text)

awslocal sns subscribe --topic-arn "$topic_arn" --protocol sqs --notification-endpoint "$queue_arn" --attributes RawMessageDelivery=true
