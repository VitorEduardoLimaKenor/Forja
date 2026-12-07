#!/usr/bin/env bash
# Salva o contrato gerado pelo springdoc de uma API que já esteja em execução.
set -euo pipefail

if [[ $# -gt 1 ]]; then
  echo "Uso: bash swagger/exportar.sh [http://localhost:8080]" >&2
  exit 1
fi

base_url="${1:-http://localhost:8080}"
base_url="${base_url%/}"
case "$base_url" in
  http://*|https://*) ;;
  *) echo "Informe a URL base da API começando com http:// ou https://." >&2; exit 1 ;;
esac

if ! command -v curl >/dev/null 2>&1; then
  echo "Instale o curl para exportar o OpenAPI." >&2
  exit 1
fi

swagger_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
temporario="$(mktemp -d "$swagger_dir/.exportacao.XXXXXX")"
trap 'rm -rf -- "$temporario"' EXIT

# Baixa os dois formatos antes de substituir os arquivos da última exportação.
for formato in json yaml; do
  endpoint="/v3/api-docs"
  if [[ "$formato" == yaml ]]; then
    endpoint="/v3/api-docs.yaml"
  fi
  if ! curl --fail --silent --show-error --connect-timeout 10 --max-time 60 \
    "$base_url$endpoint" --output "$temporario/openapi.$formato"; then
    echo "Não foi possível exportar. Verifique se a API e o MySQL estão rodando em $base_url." >&2
    echo "Os arquivos da última exportação foram preservados." >&2
    exit 1
  fi
done

mkdir -p -- "$swagger_dir/gerado"
mv -- "$temporario/openapi.json" "$swagger_dir/gerado/openapi.json"
mv -- "$temporario/openapi.yaml" "$swagger_dir/gerado/openapi.yaml"
printf 'OpenAPI exportado para:\n  %s/gerado/openapi.json\n  %s/gerado/openapi.yaml\n' "$swagger_dir" "$swagger_dir"
