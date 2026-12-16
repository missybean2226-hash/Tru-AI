from uuid import uuid4

import pytest
from pydantic import ValidationError

from april_api.execution_api import RunCreate


def test_run_request_accepts_python_with_bounded_timeout():
    request = RunCreate(file_id=uuid4(), language="python", timeout_seconds=10)
    assert request.language == "python"
    assert request.timeout_seconds == 10


@pytest.mark.parametrize("language", ["bash", "shell", "javascript", ""])
def test_run_request_rejects_unapproved_languages(language):
    with pytest.raises(ValidationError):
        RunCreate(file_id=uuid4(), language=language)


@pytest.mark.parametrize("timeout", [0, 21, -1])
def test_run_request_rejects_unbounded_timeouts(timeout):
    with pytest.raises(ValidationError):
        RunCreate(file_id=uuid4(), timeout_seconds=timeout)
