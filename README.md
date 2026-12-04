# Calculator API

A Java calculator REST API packaged by Gradle as a WAR for **Tomcat 11**.
The Python/FastAPI implementation has been replaced. This application uses
Jakarta Servlet 6.1 and is not compatible with Tomcat 9 or 10.

## Requirements

- Java 17 or newer (Java 21 recommended for the included Gradle wrapper)
- Tomcat 11 for local deployment, or Docker

## Build and test

```sh
./gradlew clean build
```

This runs the API tests against embedded Tomcat 11 and produces
`build/libs/calculator-api.war`. Run only the tests with `./gradlew test`.

## Deploy to local Tomcat 11

With `CATALINA_HOME` pointing to your Tomcat installation:

```sh
cp build/libs/calculator-api.war "$CATALINA_HOME/webapps/"
"$CATALINA_HOME/bin/catalina.sh" run
```

The endpoints are `http://localhost:8080/calculator-api/health` and
`http://localhost:8080/calculator-api/calculate`.
If you use a separate `CATALINA_BASE`, copy the WAR into its `webapps/` instead.

## Docker

From the project directory:

```sh
docker build -t calculator-api .
docker run --rm -p 127.0.0.1:8080:8080 calculator-api
```

The image builds and tests the WAR, then deploys it as `ROOT.war` on Tomcat 11.
It runs as a non-root user. Its endpoints are `http://127.0.0.1:8080/health`
and `http://127.0.0.1:8080/calculate` (no `/calculator-api` prefix).
The image includes `curl` and a Docker health check that probes `/health`
every 30 seconds, with a 30-second startup grace period.

## API

`GET /health` returns `{"status":"ok"}`.

`POST /calculate` accepts `add`, `subtract`, `multiply`, or `divide`:

```sh
curl -X POST http://127.0.0.1:8080/calculate \
  -H 'Content-Type: application/json' \
  -d '{"operation":"add","left":7,"right":5}'
```

The response is `{"result":12.0}`. Division by zero or a non-finite result
returns HTTP 400. Malformed requests, missing/non-finite operands, and
unsupported operations return HTTP 422. Errors use `{"detail":"message"}`.

Unlike the former FastAPI app, this servlet app has no generated `/docs` page.
