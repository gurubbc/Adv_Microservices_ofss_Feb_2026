# Kubernetes Manifests

This directory contains Kubernetes manifest files for deploying the course microservices to a K8s cluster.

---

## Prerequisites

- A running Kubernetes cluster:
  - **Local**: minikube (`minikube start`) or Docker Desktop K8s
  - **Cloud**: GKE, AKS, EKS, or OKE (Oracle Container Engine)
- `kubectl` configured to point at your cluster (`kubectl cluster-info`)
- The Docker image `product-service:1.0.0` built and available

---

## Files

| File | Description |
|------|-------------|
| `product-service-deployment.yaml` | Deployment with 2 replicas, health probes, resource limits |
| `product-service-service.yaml` | ClusterIP Service + HorizontalPodAutoscaler |

---

## Quick Start

### 1. Build and load the Docker image

**minikube:**
```bash
# Build the image inside minikube's Docker daemon
eval $(minikube docker-env)
cd ../labs/lab01-simple-microservice
docker build -t product-service:1.0.0 .
```

**Docker Desktop:**
```bash
cd ../labs/lab01-simple-microservice
docker build -t product-service:1.0.0 .
```

### 2. Deploy to Kubernetes

```bash
cd kubernetes

# Apply Deployment
kubectl apply -f product-service-deployment.yaml

# Apply Service and HPA
kubectl apply -f product-service-service.yaml
```

### 3. Verify the deployment

```bash
# Check pods are running
kubectl get pods -l app=product-service

# Check the service
kubectl get service product-service

# Check HPA
kubectl get hpa product-service-hpa

# View logs from a pod
kubectl logs -l app=product-service --tail=50

# Describe the deployment for events/errors
kubectl describe deployment product-service
```

### 4. Access the service

```bash
# Port-forward to access the service from your laptop
kubectl port-forward service/product-service 8081:8081

# In another terminal:
curl http://localhost:8081/api/products
curl http://localhost:8081/actuator/health
```

---

## Rolling Update (Zero Downtime Deployment)

```bash
# Update the image version
kubectl set image deployment/product-service \
  product-service=product-service:2.0.0

# Watch the rolling update progress
kubectl rollout status deployment/product-service

# Rollback if something goes wrong
kubectl rollout undo deployment/product-service
```

---

## Key Kubernetes Concepts Used

### Deployment
- Manages a set of identical pods
- Handles rolling updates and rollbacks
- Ensures the desired number of replicas are always running

### Service (ClusterIP)
- Stable internal DNS name and IP for the pods
- Load balances across all healthy pod replicas
- Decouples consumers from pod IP changes

### Health Probes
| Probe | Purpose |
|-------|---------|
| **livenessProbe** | Restart the pod if the app is stuck/crashed |
| **readinessProbe** | Remove from load balancer if app isn't ready |

### Resource Limits
- **requests**: Guaranteed CPU/memory for scheduling
- **limits**: Maximum CPU/memory (pod is killed if exceeded)

### HorizontalPodAutoscaler (HPA)
- Automatically scales pods based on CPU/memory usage
- Scales between `minReplicas` and `maxReplicas`

---

## Exercises

1. Scale the deployment manually and observe pods:
   ```bash
   kubectl scale deployment product-service --replicas=5
   kubectl get pods -w
   ```

2. Simulate a pod failure and watch K8s self-heal:
   ```bash
   kubectl delete pod <one-of-the-product-service-pods>
   kubectl get pods -w  # watch K8s recreate it
   ```

3. Create a ConfigMap for application properties and mount it:
   ```yaml
   apiVersion: v1
   kind: ConfigMap
   metadata:
     name: product-service-config
   data:
     SERVER_PORT: "8081"
   ```

4. Add a Kubernetes Ingress to expose the service externally with a domain name.
