#!/bin/sh
set -e

for bucket in learnhub-user-assets learnhub-chat-assets learnhub-course-assets; do
  awslocal s3 mb "s3://$bucket" 2>/dev/null || true
done

awslocal ses verify-email-identity --email-address "${SES_FROM_ADDRESS:-no-reply@learnhub.example.com}" 2>/dev/null || true
