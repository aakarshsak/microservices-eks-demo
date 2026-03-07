# Microservices EKS Demo

This project demonstrates a 3-tier microservice architecture using Spring Boot (User Service, Product Service, Order Service) integrated with a PostgreSQL database.

This guide provides step-by-step instructions on how to:
1. Run the application locally using Docker Compose.
2. Deploy the application to AWS Elastic Kubernetes Service (EKS) with AWS Relational Database Service (RDS).

## 1. Prerequisites
Ensure you have the following installed on your local machine:
* [Docker](https://docs.docker.com/get-docker/) & Docker Compose
* [AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html) - Configure it using `aws configure`
* [eksctl](https://eksctl.io/introduction/#installation) - The official CLI for Amazon EKS
* [kubectl](https://kubernetes.io/docs/tasks/tools/) - The Kubernetes command-line tool

---

## 2. Running Locally

The easiest way to run the entire stack locally is utilizing the provided `docker-compose.yml` file, which includes all microservices and a local PostgreSQL container.

```bash
# To build and start the entire stack
docker-compose up -d --build

# To check logs of a specific service
docker logs order_service_container -f

# To stop the stack and remove containers
docker-compose down
```

---

## 3. Deploying to AWS (EKS & RDS)

### Step 3.1: Create Amazon RDS (PostgreSQL)
Instead of running a database inside Kubernetes, we will utilize a managed RDS instance.

1. Go to the AWS Management Console -> RDS -> Create database.
2. Select **PostgreSQL**.
3. Choose **Free tier** or **Dev/Test** template.
4. Set DB instance identifier: `demo-app-db`
5. Set Master username: `user`
6. Set Master password: `password` (or a secure password of your choice).
7. Ensure **Public access** is `Yes` initially if you want to connect to it from your local machine (for tables creation/verification), or set it to `No` and ensure your EKS cluster will be in the same VPC.
8. Set the Initial database name configuration under **Additional configuration** to: `demo_app`.
9. Click **Create database**.
10. Once available, note down the **Endpoint** (e.g., `demo-app-db.cluster-xxxx.region.rds.amazonaws.com`).

### Step 3.2: Create Amazon ECR Repositories & Push Images
We need to push our local Docker images to Amazon Elastic Container Registry (ECR).

1. Create 3 ECR repositories:
> [!NOTE]
> Ensure you use a **Region** (like `us-east-1` or `eu-west-1`) and NOT an Availability Zone (like `us-east-1a`) for the `--region` flag.

```bash
aws ecr create-repository --repository-name user-service --region <region>
aws ecr create-repository --repository-name product-service --region <region>
aws ecr create-repository --repository-name order-service --region <region>
```

2. Authenticate Docker to your Amazon ECR:
```bash
# Replace <aws_account_id> and <region>
aws ecr get-login-password --region <region> | sudo docker login --username AWS --password-stdin <aws_account_id>.dkr.ecr.<region>.amazonaws.com
```

3. Build and Tag your images for ECR:
```bash
sudo docker build -t user-service ./user-service
sudo docker tag user-service:latest <aws_account_id>.dkr.ecr.<region>.amazonaws.com/user-service:latest

sudo docker build -t product-service ./product-service
sudo docker tag product-service:latest <aws_account_id>.dkr.ecr.<region>.amazonaws.com/product-service:latest

sudo docker build -t order-service ./order-service
sudo docker tag order-service:latest <aws_account_id>.dkr.ecr.<region>.amazonaws.com/order-service:latest
```

4. Push images to ECR:
```bash
sudo docker push <aws_account_id>.dkr.ecr.<region>.amazonaws.com/user-service:latest
sudo docker push <aws_account_id>.dkr.ecr.<region>.amazonaws.com/product-service:latest
sudo docker push <aws_account_id>.dkr.ecr.<region>.amazonaws.com/order-service:latest
```

### Step 3.3: Create an EKS Cluster
Using `eksctl`, create a cluster in your desired region. This will take ~10-15 minutes.

```bash
eksctl create cluster \
  --name microservices-demo-cluster \
  --region us-east-1 \
  --nodegroup-name standard-workers \
  --node-type t3.medium \
  --nodes 2 \
  --nodes-min 1 \
  --nodes-max 3 \
  --managed
```
Once complete, `eksctl` will automatically update your `~/.kube/config`, so `kubectl` works.

### Step 3.4: Configure Kubernetes Secrets and ConfigMaps

1. Create a `k8s` directory in your project root to hold Kubernetes manifest files.
2. Create `k8s/db-secret.yaml`:
```yaml
apiVersion: v1
kind: Secret
metadata:
  name: db-secret
type: Opaque
stringData:
  SPRING_DATASOURCE_USERNAME: user
  SPRING_DATASOURCE_PASSWORD: password
```

3. Create `k8s/app-config.yaml`:
```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: app-config
data:
  # Replace <rds-endpoint> with your actual RDS Endpoint!
  SPRING_DATASOURCE_URL: jdbc:postgresql://<rds-endpoint>:5432/demo_app
  USER_SERVICE_URL: http://user-service:8081
  PRODUCT_SERVICE_URL: http://product-service:8083
```

### Step 3.5: Create Kubernetes Deployments & Services

Create deployments that reference your pushed images and the ConfigMap/Secrets you just made.

**Example `k8s/user-service.yaml`:**
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: user-service
spec:
  replicas: 2
  selector:
    matchLabels:
      app: user-service
  template:
    metadata:
      labels:
        app: user-service
    spec:
      containers:
      - name: user-service
        # Replace <aws_account_id> and <region>
        image: <aws_account_id>.dkr.ecr.<region>.amazonaws.com/user-service:latest
        ports:
        - containerPort: 8081
        envFrom:
        - configMapRef:
            name: app-config
        - secretRef:
            name: db-secret
---
apiVersion: v1
kind: Service
metadata:
  name: user-service
spec:
  type: LoadBalancer # Change to ClusterIP if not exposing publicly
  ports:
  - port: 8081
    targetPort: 8081
  selector:
    app: user-service
```
*(Similarly, create `product-service.yaml` and `order-service.yaml` with the correct image URIs and ports 8083 and 8082, respectively).*

### Step 3.6: Apply Kubernetes Manifests

```bash
kubectl apply -f k8s/db-secret.yaml
kubectl apply -f k8s/app-config.yaml
kubectl apply -f k8s/user-service.yaml
kubectl apply -f k8s/product-service.yaml
kubectl apply -f k8s/order-service.yaml
```

### Step 3.7: Verify the Deployment
Check if all your pods are running successfully connected to RDS:
```bash
kubectl get pods
```

Find the LoadBalancer URLs to access your services externally (if you exposed them as `LoadBalancer`):
```bash
kubectl get services
```
Wait for the `EXTERNAL-IP` to populate, and you can test your APIs making REST calls to `http://<EXTERNAL-IP>:<PORT>`.

---

## 4. Cleanup
To prevent ongoing AWS charges, delete the resources once you are done learning.

1. Delete Kubernetes resources:
   ```bash
   kubectl delete -f k8s/
   ```
2. Delete the EKS cluster:
   ```bash
   eksctl delete cluster --name microservices-demo-cluster --region us-east-1
   ```
3. Delete RDS Instance from AWS Console.
4. Delete ECR repositories from AWS Console.

---

## 5. Troubleshooting

### WSL / Docker Credential Error
If you are running this from Windows Subsystem for Linux (WSL) and encounter the following error when authenticating to ECR:
> `error saving credentials: error storing credentials - err: fork/exec /mnt/c/Program Files/Docker/Docker/resources/bin/docker-credential-desktop.exe: exec format error, out: `

**Fix:**
This happens because WSL gets confused trying to execute the Windows credential helper binary. To fix it:
1. Open your Docker config file in WSL:
   ```bash
   nano ~/.docker/config.json
   ```
2. Find the line that says `"credsStore": "desktop"` (or similar).
3. Change it to `"credential-helpers"` or simply delete that specific line.
4. Save the file and try the `aws ecr get-login-password ...` command again. Your command will now succeed and output `Login Succeeded`.
