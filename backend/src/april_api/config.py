"""Validated runtime configuration for the April API."""

from functools import lru_cache

from pydantic import AnyHttpUrl
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore", env_ignore_empty=True)

    app_env: str = "development"
    database_url: str | None = None
    auth_jwks_url: AnyHttpUrl | None = None
    # Explicit issuer/audience avoid accepting tokens for a different service.
    auth_issuer: str | None = None
    auth_audience: str | None = None
    # Only this identity may use April's private API.
    owner_email: str = "nastynate2683@gmail.com"
    object_storage_endpoint: AnyHttpUrl | None = None
    object_storage_bucket: str | None = None
    object_storage_access_key: str | None = None
    object_storage_secret_key: str | None = None
    object_storage_region: str = "us-east-2"


@lru_cache
def get_settings() -> Settings:
    return Settings()
