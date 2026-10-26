#!/usr/bin/env bash
# Publica esta API en ECR y actualiza la función Lambda.
# No guarda credenciales: usa la sesión actual configurada en AWS CLI.

set -euo pipefail

# Permite ejecutar el script desde cualquier carpeta; el contexto de Docker
# siempre será la carpeta que contiene este archivo.
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

AWS_REGION="${AWS_REGION:-us-east-1}"
ECR_REPOSITORY="${ECR_REPOSITORY:-rieti-api}"
LAMBDA_FUNCTION_NAME="${LAMBDA_FUNCTION_NAME:-rieti-api}"

require_command() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Error: falta '$1'. Instálalo e inténtalo de nuevo." >&2
    exit 1
  fi
}

require_command aws
require_command docker

if ! docker info >/dev/null 2>&1; then
  echo "Error: Docker Desktop no está listo. Ábrelo y espera a que inicie." >&2
  exit 1
fi

echo "Verificando tu sesión de AWS..."
ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"

if [[ -z "$ACCOUNT_ID" || "$ACCOUNT_ID" == "None" ]]; then
  echo "Error: no se pudo identificar la cuenta de AWS." >&2
  exit 1
fi

ECR_REGISTRY="${ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"
IMAGE_TAG="$(git rev-parse --short HEAD 2>/dev/null || date +%Y%m%d%H%M%S)-$(date +%Y%m%d%H%M%S)"
IMAGE_URI="${ECR_REGISTRY}/${ECR_REPOSITORY}:${IMAGE_TAG}"

echo "Iniciando sesión en ECR..."
aws ecr get-login-password --region "$AWS_REGION" |
  docker login --username AWS --password-stdin "$ECR_REGISTRY"

echo "Construyendo imagen Linux compatible con Lambda..."
# --provenance=false evita el manifiesto OCI que Lambda rechaza.
docker buildx build \
  --platform linux/amd64 \
  --provenance=false \
  --load \
  --tag "$IMAGE_URI" \
  .

echo "Subiendo imagen a ECR: ${ECR_REPOSITORY}:${IMAGE_TAG}"
docker push "$IMAGE_URI"

echo "Actualizando Lambda '${LAMBDA_FUNCTION_NAME}'..."
aws lambda update-function-code \
  --function-name "$LAMBDA_FUNCTION_NAME" \
  --image-uri "$IMAGE_URI" \
  --region "$AWS_REGION" \
  --no-cli-pager \
  --query 'LastUpdateStatus' \
  --output text

echo "Esperando a que Lambda termine de aplicar la imagen..."
aws lambda wait function-updated \
  --function-name "$LAMBDA_FUNCTION_NAME" \
  --region "$AWS_REGION"

echo
echo "Deploy terminado. Lambda ya usa: $IMAGE_URI"
