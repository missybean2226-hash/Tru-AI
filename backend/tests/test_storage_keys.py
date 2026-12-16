from uuid import UUID

from fastapi import HTTPException
import pytest

from april_api.storage_api import _is_owned_key, _project_prefix, _validate_filename


USER_ID = UUID("dc42fa70-09a7-4038-a3bb-f61dda854910")
PROJECT_ID = UUID("8f42fa70-09a7-4038-a3bb-f61dda854911")


def test_object_prefix_is_user_and_project_scoped() -> None:
    assert _project_prefix(USER_ID, PROJECT_ID) == f"users/{USER_ID}/projects/{PROJECT_ID}/"


def test_only_current_users_project_prefix_is_accepted() -> None:
    key = f"users/{USER_ID}/projects/{PROJECT_ID}/object/file.zip"
    assert _is_owned_key(key, USER_ID, PROJECT_ID)
    assert not _is_owned_key(key, UUID("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"), PROJECT_ID)
    assert not _is_owned_key(key, USER_ID, UUID("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"))
    assert not _is_owned_key(key.rsplit("/", 1)[0] + "/../other", USER_ID, PROJECT_ID)


@pytest.mark.parametrize("filename", ["../secret", "a/b", "a\\\\b", ".", "..", "has space.txt"])
def test_invalid_filenames_are_rejected(filename: str) -> None:
    with pytest.raises(HTTPException):
        _validate_filename(filename)
