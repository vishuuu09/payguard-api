# Deploying to AWS (optional)

1. Create an ECR repository (e.g. `payguard-api`) and an RDS PostgreSQL instance.
2. Add repo secrets: `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `ECR_REPOSITORY`.
3. Run the **Deploy to AWS (ECR)** workflow from the Actions tab. It pushes the image to ECR.
4. Create an AWS App Runner (or ECS Fargate) service from that image with these environment variables:
   `DB_URL`, `DB_USER`, `DB_PASSWORD`, `API_KEY`, and optionally `AI_PROVIDER=bedrock`.
5. For Bedrock, give the service role `bedrock:InvokeModel` permission and enable access to the model in the Bedrock console.
