from uuid import UUID

from fastapi import HTTPException
from fastapi.security import HTTPAuthorizationCredentials
import jwt
import pytest

from april_api import auth
from april_api.config import Settings


USER_ID = UUID("dc42fa70-09a7-4038-a3bb-f61dda854910")


def configured_settings() -> Settings:
    return Settings(
        auth_jwks_url="https://auth.example.test/jwks",
        auth_issuer="https://auth.example.test",
        auth_audience="https://auth.example.test",
    )


def test_missing_bearer_token_is_rejected() -> None:
    with pytest.raises(HTTPException) as exc:
        auth.current_user_id(None, configured_settings())
    assert exc.value.status_code == 401


def test_auth_not_configured_fails_closed() -> None:
    credentials = HTTPAuthorizationCredentials(scheme="Bearer", credentials="token")
    with pytest.raises(HTTPException) as exc:
        auth.current_user_id(credentials, Settings())
    assert exc.value.status_code == 503


def test_valid_verified_token_returns_uuid(monkeypatch: pytest.MonkeyPatch) -> None:
    class SigningKey:
        key = "public-key-placeholder"

    class Client:
        def get_signing_key_from_jwt(self, token: str) -> SigningKey:
            assert token == "signed-token"
            return SigningKey()

    def fake_decode(*args: object, **kwargs: object) -> dict[str, str]:
        assert kwargs["issuer"] == "https://auth.example.test"
        assert kwargs["audience"] == "https://auth.example.test"
        assert kwargs["algorithms"] == auth.ALLOWED_ALGORITHMS
        return {"sub": str(USER_ID), "email": "nastynate2683@gmail.com"}

    monkeypatch.setattr(auth, "_jwks_client", lambda url: Client())
    monkeypatch.setattr(jwt, "decode", fake_decode)
    credentials = HTTPAuthorizationCredentials(scheme="Bearer", credentials="signed-token")
    assert auth.current_user_id(credentials, configured_settings()) == USER_ID


def test_non_owner_email_is_rejected(monkeypatch: pytest.MonkeyPatch) -> None:
    class SigningKey:
        key = "public-key-placeholder"

    class Client:
        def get_signing_key_from_jwt(self, token: str) -> SigningKey:
            return SigningKey()

    def fake_decode(*args: object, **kwargs: object) -> dict[str, str]:
        return {"sub": str(USER_ID), "email": "someone-else@example.com"}

    monkeypatch.setattr(auth, "_jwks_client", lambda url: Client())
    monkeypatch.setattr(jwt, "decode", fake_decode)
    credentials = HTTPAuthorizationCredentials(scheme="Bearer", credentials="signed-token")
    with pytest.raises(HTTPException) as exc:
        auth.current_user_id(credentials, configured_settings())
    assert exc.value.status_code == 403


def test_invalid_token_is_rejected(monkeypatch: pytest.MonkeyPatch) -> None:
    class SigningKey:
        key = "public-key-placeholder"

    class Client:
        def get_signing_key_from_jwt(self, token: str) -> SigningKey:
            return SigningKey()

    def fake_decode(*args: object, **kwargs: object) -> dict[str, str]:
        raise jwt.InvalidTokenError("bad signature")

    monkeypatch.setattr(auth, "_jwks_client", lambda url: Client())
    monkeypatch.setattr(jwt, "decode", fake_decode)
    credentials = HTTPAuthorizationCredentials(scheme="Bearer", credentials="bad-token")
    with pytest.raises(HTTPException) as exc:
        auth.current_user_id(credentials, configured_settings())
    assert exc.value.status_code == 401



def test_neon_managed_auth_without_audience_is_supported(monkeypatch: pytest.MonkeyPatch) -> None:
    class SigningKey:
        key = "public-key-placeholder"

    class Client:
        def get_signing_key_from_jwt(self, token: str) -> SigningKey:
            return SigningKey()

    def fake_decode(*args: object, **kwargs: object) -> dict[str, str]:
        assert kwargs["audience"] is None
        assert kwargs["options"]["verify_aud"] is False
        return {"sub": str(USER_ID), "email": "nastynate2683@gmail.com"}

    monkeypatch.setattr(auth, "_jwks_client", lambda url: Client())
    monkeypatch.setattr(jwt, "decode", fake_decode)
    settings = configured_settings().model_copy(update={"auth_audience": None})
    credentials = HTTPAuthorizationCredentials(scheme="Bearer", credentials="signed-token")
    assert auth.current_user_id(credentials, settings) == USER_ID
