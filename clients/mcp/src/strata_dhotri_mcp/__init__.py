"""MCP server exposing the strata-dhotri FX valuation service."""

from strata_dhotri_mcp.server import create_server, main

__all__ = ["create_server", "main"]
