# April API

The API is a Python/FastAPI service. It is intentionally separate from project execution: user code must run in isolated workers, never inside this web process.

## Run locally

Requires Python 3.12 or newer.

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
uvicorn april_api.main:app --reload
```

Health endpoint: `GET /health`

Readiness endpoint: `GET /ready`

## Configuration

Copy `.env.example` to `.env` for local development and fill in values. Never commit real credentials. Production secrets belong in the hosting platform's secret manager.

## Tests

```bash
pytest
```

## Security boundary

This initial service exposes only health and readiness routes. Authentication, project APIs, storage access, and job execution will be added behind explicit authorization and tests.
