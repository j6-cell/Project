# D.E.V.E AI + MCP server

Small, dependency-free Node.js service for the Android client and remote MCP-capable apps.

## Routes

- `GET /health` — liveness check.
- `GET /v1/providers` — list only providers configured on this server and their model IDs.
- `POST /v1/chat` — OpenAI, Anthropic, Gemini, OpenRouter, DeepSeek, Groq, Mistral, xAI, Qwen, Together, Fireworks, Cerebras, DeepInfra, Perplexity, and custom OpenAI-compatible chat.
- `POST /v1/council` — query 2–5 configured models in parallel.
- `POST /mcp` — Streamable HTTP MCP with `ai_list_providers`, `ai_chat`, and `ai_council` tools.

Every route except `/health` requires `Authorization: Bearer <SERVER_API_TOKEN>`. Chat data and provider keys are not written to disk. The server never accepts a provider URL or API key from request bodies, which prevents client-supplied SSRF destinations and keeps provider credentials server-side.

## Local run

Copy `.env.example` to `.env`, set a random `SERVER_API_TOKEN`, then add provider API keys and comma-separated model IDs. Start with `node --env-file=.env server.mjs`. Set `APP_ORIGINS` to the exact browser origins allowed to call the API.

Example council configuration:

```json
[
  { "provider": "openai", "model": "your-openai-model-id" },
  { "provider": "anthropic", "model": "your-anthropic-model-id" }
]
```

Put that JSON in `COUNCIL_MODELS_JSON`. Each member must also have a server API key configured.

## Deploy

The repository-root `render.yaml` defines a Render web service and generates `SERVER_API_TOKEN`. Provider keys use Render's secret-entry flow; never put API keys in Git. After deploy, supply the service's HTTPS URL and token to the Android app. The free service may pause when idle, so its first request after inactivity can take longer.

