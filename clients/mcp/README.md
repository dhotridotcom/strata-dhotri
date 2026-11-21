# strata-dhotri-mcp

A stdio [MCP](https://modelcontextprotocol.io) server that exposes the strata-dhotri FX valuation service
as one read-only tool, `value_fx_trades`. It wraps the Python client in `../python` (design: ADR 0004).

## Tool

`value_fx_trades(trades, valuation_date)` values FX forwards (`FX_SINGLE`) and FX swaps (`FX_SWAP`).

- Amounts are decimal **strings** (`"16200.00"`); a JSON number is rejected. Dates are ISO `yyyy-mm-dd`.
- Result: per trade `ok`, `present_value {currency, amount}` or `error {code, message}`, plus a
  `market_data` block (`quality`, `source`, `as_of`, `warning`) on every call.
- `quality` is `REAL`, `PROXY`, `SYNTHETIC` or `UNKNOWN` (the service sent no label). Anything other than
  `REAL` carries a warning: **those values are not market quotes.** Today all data is `SYNTHETIC`
  (2014 example curves re-dated by tenor, GBP/USD fixed at 1.61).
- The service supports only the valuation date of its current snapshot. Any other date comes back as a
  tool error that names the supported date.
- A trade the engine cannot value is returned as a result with an error; the other trades are unaffected.
  A rejected request, an unreachable service or an unexpected reply is a tool error (`isError`).

## Run

Needs a running service (`mvn -pl modules/service spring-boot:run`, port 8080) and `uv`.

```bash
cd clients/mcp
STRATA_SERVICE_URL=http://localhost:8080 uv run strata-dhotri-mcp
```

`STRATA_SERVICE_URL` is required; without it the server exits with a message on stderr. stdout is the MCP
protocol channel and is never written to by the server; logs go to stderr.

### Launch configuration (for an MCP client)

Not registered anywhere automatically. Example entry for a client that uses `mcpServers` JSON:

```json
{
  "mcpServers": {
    "strata-dhotri": {
      "command": "uv",
      "args": ["run", "--directory", "/absolute/path/to/strata-dhotri/clients/mcp", "strata-dhotri-mcp"],
      "env": { "STRATA_SERVICE_URL": "http://localhost:8080" }
    }
  }
}
```

## Tests

```bash
cd clients/mcp
uv run pytest                                                         # unit tests, no service needed
STRATA_SERVICE_URL=http://localhost:8080 uv run pytest tests/test_stdio_integration.py   # real service + stdio subprocess
```

Dependencies: `mcp==2.3.0` (pinned; the 2.x SDK renamed `FastMCP` to `MCPServer`) and the local
`strata-dhotri-client`.
