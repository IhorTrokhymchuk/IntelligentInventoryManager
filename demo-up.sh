#!/usr/bin/env bash
# Starts MySQL + backend + web UI in Docker and fills the database with the thesis demo data
# (seed 42, 50 products, 24 months). Open http://localhost:3000 afterwards.
set -euo pipefail
cd "$(dirname "$0")"
ENV_FILE=.env.demo
COMPOSE=(docker compose -f docker-compose.demo.yml --env-file "$ENV_FILE")

if [ ! -f "$ENV_FILE" ]; then
  umask 077
  {
    echo "DEMO_DB_PASSWORD=$(openssl rand -hex 16)"
    echo "DEMO_JWT_SECRET=$(openssl rand -hex 48)"
    echo "DEMO_USER_EMAIL=demo.admin@example.com"
    echo "DEMO_USER_PASSWORD=Demo@$(openssl rand -hex 6)A1"
  } > "$ENV_FILE"
  echo "==> Created $ENV_FILE (local demo values)"
fi
set -a; . "./$ENV_FILE"; set +a

if [ -x /usr/libexec/java_home ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home -v 17 2>/dev/null || true)"
  [ -n "$JAVA_HOME" ] && export JAVA_HOME
fi
echo "==> Building backend jar"
./mvnw -q -DskipTests package

echo "==> Starting containers (first run downloads images, ~3-5 min)"
"${COMPOSE[@]}" up -d --build

echo "==> Waiting for backend"
for i in $(seq 1 120); do
  code="$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/swagger-ui/index.html || true)"
  [ "$code" = "200" ] && break
  sleep 2
done
[ "$code" = "200" ] || { echo "Backend did not start, see: docker compose -f docker-compose.demo.yml logs app"; exit 1; }

echo "==> Creating demo administrator"
curl -s -o /dev/null -X POST http://localhost:8080/auth/registration -H 'Content-Type: application/json' \
  -d "{\"email\":\"$DEMO_USER_EMAIL\",\"password\":\"$DEMO_USER_PASSWORD\",\"repeatPassword\":\"$DEMO_USER_PASSWORD\",\"firstName\":\"Demo\",\"lastName\":\"Admin\"}" || true
"${COMPOSE[@]}" exec -T -e MYSQL_PWD="$DEMO_DB_PASSWORD" db mysql -uroot inventory_demo -e "
  INSERT INTO users_role_types (user_id, role_type_id)
  SELECT u.id, r.id FROM users u JOIN role_types r ON r.name IN ('EMPLOYEE', 'ADMIN')
  WHERE u.email = '$DEMO_USER_EMAIL'
    AND NOT EXISTS (SELECT 1 FROM users_role_types x WHERE x.user_id = u.id AND x.role_type_id = r.id);"

TOKEN="$(curl -s -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"$DEMO_USER_EMAIL\",\"password\":\"$DEMO_USER_PASSWORD\"}" \
  | python3 -c 'import sys, json; print(json.load(sys.stdin)["token"])')"

echo "==> Generating demo data (seed 42, 50 products, 24 months)"
code="$(curl -s -o /tmp/demo-data.json -w '%{http_code}' -X POST \
  'http://localhost:8080/admin/demo-data?seed=42&products=50&months=24' -H "Authorization: Bearer $TOKEN")"
case "$code" in
  200) echo "    done: $(cat /tmp/demo-data.json)";;
  409) echo "    demo data already exists";;
  *) echo "    failed with HTTP $code: $(cat /tmp/demo-data.json)"; exit 1;;
esac

echo
echo "Ready:"
echo "  Web UI:   http://localhost:3000"
echo "  Swagger:  http://localhost:8080/swagger-ui/index.html"
echo "  Login:    $DEMO_USER_EMAIL (password: DEMO_USER_PASSWORD in $ENV_FILE)"
echo "  Stop:     docker compose -f docker-compose.demo.yml down   (add -v to wipe data)"
