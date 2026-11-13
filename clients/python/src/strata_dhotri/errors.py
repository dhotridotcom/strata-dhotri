"""Exceptions raised by the strata-dhotri client."""

from __future__ import annotations

from dataclasses import dataclass


class StrataError(Exception):
    """Base class of every error raised by this client."""


@dataclass(frozen=True)
class FieldError:
    """One request validation error reported by the service."""

    field: str
    code: str
    message: str


class ValidationError(StrataError):
    """The service rejected the request (HTTP 400)."""

    def __init__(self, message: str, errors: tuple[FieldError, ...] = ()) -> None:
        super().__init__(message)
        self.errors = errors


class ServiceUnavailable(StrataError):
    """The service could not be reached, timed out, or failed (5xx)."""


class UnexpectedResponse(StrataError):
    """The response did not match the v1 contract."""


class TradeError(StrataError):
    """A single trade failed; raised by ``TradeResult.unwrap()``."""

    def __init__(self, trade_id: str, code: str, message: str) -> None:
        super().__init__(f"trade {trade_id!r} failed: {code}: {message}")
        self.trade_id = trade_id
        self.code = code
        self.message = message
