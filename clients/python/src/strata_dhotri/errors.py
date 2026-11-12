"""Exceptions raised by the strata-dhotri client."""

from __future__ import annotations

from dataclasses import dataclass


class StrataError(Exception):
    """Base class for all client errors."""


@dataclass(frozen=True)
class FieldError:
    """One request validation error reported by the service."""

    field: str
    code: str
    message: str


class ValidationError(StrataError):
    """The service rejected the request (HTTP 400)."""

    def __init__(self, detail: str, errors: tuple[FieldError, ...]) -> None:
        super().__init__(detail)
        self.detail = detail
        self.errors = errors

    def __str__(self) -> str:
        lines = [self.detail] + [f"  {e.field}: {e.code} - {e.message}" for e in self.errors]
        return "\n".join(lines)


class ServiceUnavailable(StrataError):
    """The service could not be reached, timed out, or failed (connection error, timeout, HTTP 5xx)."""


class UnexpectedResponse(StrataError):
    """The service replied in a way that does not match the v1 contract."""


class TradeError(StrataError):
    """Raised by ``TradeResult.unwrap()`` when a trade failed."""

    def __init__(self, trade_id: str, code: str, message: str) -> None:
        super().__init__(f"trade {trade_id!r} failed: {code}: {message}")
        self.trade_id = trade_id
        self.code = code
        self.message = message
