#!/bin/sh
# Bootstraps a single-node Garage through its admin API (v2):
# layout, bucket, access key and bucket permissions. Idempotent.
set -eu

ADMIN="${GARAGE_ADMIN_URL:-http://garage:3903}"
S3="${GARAGE_S3_URL:-http://garage:3900}"
TOKEN="${GARAGE_ADMIN_TOKEN:-dev-admin-token}"
BUCKET="${S3_BUCKET:-app}"
KEY_ID="${S3_ACCESS_KEY:-GK000000000000000000000001}"
SECRET="${S3_SECRET_KEY:-0000000000000000000000000000000000000000000000000000000000000001}"

# Responses are pretty-printed JSON: strip whitespace before grepping.
json_field() { tr -d ' \n' | grep -o "\"$1\":\"\{0,1\}[0-9a-zA-Z]*" | head -1 | sed 's/.*://; s/"//g'; }

api() { # method path [json]
  if [ $# -ge 3 ]; then
    curl -fsS -X "$1" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d "$3" "$ADMIN$2"
  else
    curl -fsS -X "$1" -H "Authorization: Bearer $TOKEN" "$ADMIN$2"
  fi
}

echo "Waiting for Garage admin API..."
until api GET /v2/GetClusterStatus >/dev/null 2>&1; do sleep 1; done

NODE_ID=$(api GET /v2/GetClusterStatus | json_field id)
LAYOUT=$(api GET /v2/GetClusterLayout)
if echo "$LAYOUT" | tr -d ' \n' | grep -q "\"id\":\"$NODE_ID\""; then
  echo "Layout already applied"
else
  VERSION=$(echo "$LAYOUT" | json_field version)
  api POST /v2/UpdateClusterLayout "{\"roles\":[{\"id\":\"$NODE_ID\",\"zone\":\"dc1\",\"capacity\":1000000000,\"tags\":[]}]}" >/dev/null
  api POST /v2/ApplyClusterLayout "{\"version\":$((VERSION + 1))}" >/dev/null
  echo "Layout applied (node $NODE_ID)"
fi

if api GET "/v2/GetBucketInfo?globalAlias=$BUCKET" >/dev/null 2>&1; then
  echo "Bucket $BUCKET exists"
else
  api POST /v2/CreateBucket "{\"globalAlias\":\"$BUCKET\"}" >/dev/null
  echo "Bucket $BUCKET created"
fi
BUCKET_ID=$(api GET "/v2/GetBucketInfo?globalAlias=$BUCKET" | json_field id)

if api GET "/v2/GetKeyInfo?id=$KEY_ID" >/dev/null 2>&1; then
  echo "Key $KEY_ID exists"
else
  api POST /v2/ImportKey "{\"accessKeyId\":\"$KEY_ID\",\"secretAccessKey\":\"$SECRET\",\"name\":\"app\"}" >/dev/null
  echo "Key $KEY_ID imported"
fi

api POST /v2/AllowBucketKey "{\"bucketId\":\"$BUCKET_ID\",\"accessKeyId\":\"$KEY_ID\",\"permissions\":{\"read\":true,\"write\":true,\"owner\":true}}" >/dev/null

# Browsers PUT straight to the bucket (presigned URLs): CORS is required. Any origin in dev; in prod,
# configure the same rule on your S3 provider with the real web/admin origins.
curl -fsS -X PUT --aws-sigv4 "aws:amz:garage:s3" --user "$KEY_ID:$SECRET" \
  -H 'Content-Type: application/xml' "$S3/$BUCKET?cors" -d '<CORSConfiguration>
  <CORSRule>
    <AllowedOrigin>*</AllowedOrigin>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedMethod>PUT</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <ExposeHeader>ETag</ExposeHeader>
    <MaxAgeSeconds>3600</MaxAgeSeconds>
  </CORSRule>
</CORSConfiguration>' >/dev/null
echo "Garage ready: bucket=$BUCKET key=$KEY_ID (CORS enabled)"
