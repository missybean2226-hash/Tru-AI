"""Neon Managed Auth JWT verification for API requests."""

from functools import lru_cache
from uuid import UUID

import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from jwt import PyJWKClient
from jwt.exceptions import PyJWKClientError, PyJWTError

from april_api.config import Settings, get_settings

bearer_scheme = HTTPBearer(auto_error=False)
ALLOWED_ALGORITHMS = ["EdDSA", "ES256", "RS256", "PS256"]


@lru_cache(maxsize=4)
def _jwks_client(url: str) -> PyJWKClient:
    # PyJWKClient caches the key set and refreshes it when an unknown kid appears.
    return PyJWKClient(url, cache_jwk_set=True, lifespan=3600, timeout=5)


def current_user_id(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    settings: Settings = Depends(get_settings),
) -> UUID:
    """Verify a Neon Auth JWT, enforce the owner allowlist, and return its UUID subject."""
    if credentials is None or credentials.scheme.lower() != "bearer":
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Bearer access token required",
            headers={"WWW-Authenticate": "Bearer"},
        )

    if not settings.auth_jwks_url or not settings.auth_issuer:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Authentication is not configured on this deployment",
        )

    try:
        token = credentials.credentials
        signing_key = _jwks_client(str(settings.auth_jwks_url)).get_signing_key_from_jwt(token)
        payload = jwt.decode(
            token,
            signing_key.key,
            algorithms=ALLOWED_ALGORITHMS,
            issuer=settings.auth_issuer,
            audience=settings.auth_audience,
            options={
                "require": ["exp", "iat", "sub", "iss"],
                "verify_aud": settings.auth_audience is not None,
            },
            leeway=30,
        )
        token_email = str(payload.get("email", "")).strip().lower()
        if token_email != settings.owner_email.strip().lower():
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="This April build is restricted to its authorized owner.",
            )
        return UUID(payload["sub"])
    except (PyJWTError, PyJWKClientError, KeyError, ValueError):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired access token",
            headers={"WWW-Authenticate": "Bearer"},
        ) from None
