import pytest
from fastapi import HTTPException

from april_api.schemas import ProjectCreate, WorkspaceCreate
from april_api.workspaces import _validate_slug


def test_workspace_request_accepts_valid_fields() -> None:
    request = WorkspaceCreate(name="My workspace", slug="my-workspace")
    assert request.name == "My workspace"
    assert _validate_slug(request.slug) == "my-workspace"


def test_project_defaults_to_general_type() -> None:
    request = ProjectCreate(name="Website", slug="website")
    assert request.project_type == "general"


@pytest.mark.parametrize("slug", ["Upper", "two words", "-start", "end-", "two--hyphens", "a_b"])
def test_slug_rejects_unsafe_or_noncanonical_values(slug: str) -> None:
    with pytest.raises(HTTPException) as exc:
        _validate_slug(slug)
    assert exc.value.status_code == 422
