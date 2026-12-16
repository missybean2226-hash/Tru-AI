import pytest
from fastapi import HTTPException

from april_api.files_api import _validate_path


@pytest.mark.parametrize("path", ["src/main.py", "README.md", "assets/images/logo.svg"])
def test_safe_relative_paths_are_accepted(path: str) -> None:
    assert _validate_path(path) == path


@pytest.mark.parametrize("path", ["/etc/passwd", "../secret", "src/../../secret", "src\\\\secret.py", "a//b", "a/./b"])
def test_unsafe_paths_are_rejected(path: str) -> None:
    with pytest.raises(HTTPException) as exc:
        _validate_path(path)
    assert exc.value.status_code == 422
