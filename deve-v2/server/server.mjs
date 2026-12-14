import { createServer } from 'node:http';
import { timingSafeEqual } from 'node:crypto';

const PORT = Number(process.env.PORT || 8787);
const TOKEN = process.env.SERVER_API_TOKEN || '';
const PROTOCOL = '2025-03-26';
const LIMIT_BYTES = 160_000;
const WINDOW_MS = 60_000;
const RATE_LIMIT = 60;
const usage = new Map();

const providers = {
  openai:      { label: 'OpenAI', key: 'OPENAI_API_KEY', base: 'https://api.openai.com/v1', models: 'OPENAI_MODELS' },
  anthropic:   { label: 'Anthropic', key: 'ANTHROPIC_API_KEY', base: 'https://api.anthropic.com/v1', models: 'ANTHROPIC_MODELS', kind: 'anthropic' },
  gemini:      { label: 'Google Gemini', key: 'GEMINI_API_KEY', base: 'https://generativelanguage.googleapis.com/v1beta', models: 'GEMINI_MODELS', kind: 'gemini' },
  openrouter:  { label: 'OpenRouter', key: 'OPENROUTER_API_KEY', base: 'https://openrouter.ai/api/v1', models: 'OPENROUTER_MODELS' },
  deepseek:    { label: 'DeepSeek', key: 'DEEPSEEK_API_KEY', base: 'https://api.deepseek.com/v1', models: 'DEEPSEEK_MODELS' },
  groq:        { label: 'Groq', key: 'GROQ_API_KEY', base: 'https://api.groq.com/openai/v1', models: 'GROQ_MODELS' },
  mistral:     { label: 'Mistral', key: 'MISTRAL_API_KEY', base: 'https://api.mistral.ai/v1', models: 'MISTRAL_MODELS' },
  xai:         { label: 'xAI', key: 'XAI_API_KEY', base: 'https://api.x.ai/v1', models: 'XAI_MODELS' },
  qwen:        { label: 'Qwen / Alibaba Cloud', key: 'QWEN_API_KEY', base: 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1', models: 'QWEN_MODELS' },
  together:    { label: 'Together AI', key: 'TOGETHER_API_KEY', base: 'https://api.together.xyz/v1', models: 'TOGETHER_MODELS' },
  fireworks:   { label: 'Fireworks AI', key: 'FIREWORKS_API_KEY', base: 'https://api.fireworks.ai/inference/v1', models: 'FIREWORKS_MODELS' },
  cerebras:    { label: 'Cerebras', key: 'CEREBRAS_API_KEY', base: 'https://api.cerebras.ai/v1', models: 'CEREBRAS_MODELS' },
  deepinfra:   { label: 'DeepInfra', key: 'DEEPINFRA_API_KEY', base: 'https://api.deepinfra.com/v1/openai', models: 'DEEPINFRA_MODELS' },
  perplexity:  { label: 'Perplexity', key: 'PERPLEXITY_API_KEY', base: 'https://api.perplexity.ai', models: 'PERPLEXITY_MODELS' },
  custom:      { label: 'Custom OpenAI-compatible', key: 'CUSTOM_API_KEY', base: 'CUSTOM_API_BASE_URL', models: 'CUSTOM_MODELS', custom: true },
};

function providerConfig(id) {
  const def = providers[id];
  if (!def) throw new Error('Unsupported provider.');
  const key = process.env[def.key] || '';
  const base = def.custom ? process.env[def.base] : (process.env[`${id.toUpperCase()}_BASE_URL`] || def.base);
  if (!key || !base) throw new Error(`${def.label} is not configured on this server.`);
  let url;
  try { url = new URL(base); } catch { throw new Error(`${def.label} has an invalid server endpoint.`); }
  if (url.protocol !== 'https:' && !['localhost', '127.0.0.1', '[::1]'].includes(url.hostname)) throw new Error('Provider endpoints must use HTTPS.');
  return { id, ...def, key, base: url.href.replace(/\/+$/, '') };
}

function availableProviders() {
  return Object.entries(providers).flatMap(([id, def]) => {
    const key = process.env[def.key];
    const base = def.custom ? process.env[def.base] : (process.env[`${id.toUpperCase()}_BASE_URL`] || def.base);
    if (!key || !base) return [];
    return [{ id, name: def.label, models: (process.env[def.models] || '').split(',').map(x => x.trim()).filter(Boolean).slice(0, 30) }];
  });
}

function validateMessages(value) {
  if (!Array.isArray(value) || !value.length || value.length > 40) throw new Error('Send between 1 and 40 chat messages.');
  let total = 0;
  const messages = value.map((item) => {
    if (!item || !['system', 'user', 'assistant'].includes(item.role) || typeof item.content !== 'string' || item.content.length > 24_000) throw new Error('Invalid chat message.');
    total += item.content.length;
    return { role: item.role, content: item.content };
  });
  if (total > 120_000) throw new Error('Chat content is too large.');
  return messages;
}

function chatEndpoint(config, model) {
  if (config.kind === 'anthropic') return `${config.base}/messages`;
  if (config.kind === 'gemini') return `${config.base}/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(config.key)}`;
  return config.base.endsWith('/chat/completions') ? config.base : `${config.base}/chat/completions`;
}

function chatRequest(config, model, messages) {
  const url = chatEndpoint(config, model);
  const headers = { 'content-type': 'application/json' };
  let body;
  if (config.kind === 'anthropic') {
    headers['x-api-key'] = config.key;
    headers['anthropic-version'] = '2023-06-01';
    const system = messages.filter(m => m.role === 'system').map(m => m.content).join('\n\n');
    body = { model, max_tokens: 4096, ...(system ? { system } : {}), messages: messages.filter(m => m.role !== 'system') };
  } else if (config.kind === 'gemini') {
    body = { contents: messages.filter(m => m.role !== 'system').map(m => ({ role: m.role === 'assistant' ? 'model' : 'user', parts: [{ text: m.content }] })) };
    const system = messages.filter(m => m.role === 'system').map(m => m.content).join('\n\n');
    if (system) body.systemInstruction = { parts: [{ text: system }] };
  } else {
    headers.authorization = `Bearer ${config.key}`;
    if (config.id === 'openrouter') headers['http-referer'] = process.env.PUBLIC_APP_URL || 'https://github.com/j6-cell/Project';
    body = { model, messages, stream: false };
  }
  return { url, headers, body };
}

async function chat({ provider, model, messages }) {
  const config = providerConfig(String(provider || ''));
  model = String(model || '').trim();
  if (!model || model.length > 180) throw new Error('Choose a model ID.');
  messages = validateMessages(messages);
  const { url, headers, body } = chatRequest(config, model, messages);
  const response = await fetch(url, { method: 'POST', headers, body: JSON.stringify(body), signal: AbortSignal.timeout(120_000) });
  const text = await response.text();
  if (!response.ok) throw new Error(`${config.label} returned HTTP ${response.status}: ${text.slice(0, 400)}`);
  let data; try { data = JSON.parse(text); } catch { throw new Error('Provider returned invalid JSON.'); }
  const content = config.kind === 'anthropic'
    ? data.content?.map(part => part.text || '').join('')
    : config.kind === 'gemini'
      ? data.candidates?.[0]?.content?.parts?.map(part => part.text || '').join('')
      : data.choices?.[0]?.message?.content;
  if (typeof content !== 'string' || !content.trim()) throw new Error('Provider returned no text response.');
  return content.slice(0, 80_000);
}

function councilMembers() {
  let members;
  try { members = JSON.parse(process.env.COUNCIL_MODELS_JSON || '[]'); } catch { throw new Error('COUNCIL_MODELS_JSON must be valid JSON.'); }
  if (!Array.isArray(members) || members.length < 2 || members.length > 5) throw new Error('Configure 2 to 5 members in COUNCIL_MODELS_JSON.');
  return members.map(member => {
    if (!member || typeof member.provider !== 'string' || typeof member.model !== 'string') throw new Error('Each council member needs provider and model fields.');
    providerConfig(member.provider);
    return { provider: member.provider, model: member.model };
  });
}

async function council(messages) {
  messages = validateMessages(messages);
  const members = councilMembers();
  const results = await Promise.all(members.map(async member => {
    try { return { ...member, response: await chat({ ...member, messages }) }; }
    catch (error) { return { ...member, error: error.message }; }
  }));
  if (results.every(item => item.error)) throw new Error(`All council models failed: ${results.map(item => `${item.provider}: ${item.error}`).join(' | ')}`);
  return results;
}

function tokenMatches(header) {
  if (!TOKEN) return false;
  const supplied = String(header || '').replace(/^Bearer\s+/i, '');
  const a = Buffer.from(supplied), b = Buffer.from(TOKEN);
  return a.length === b.length && timingSafeEqual(a, b);
}

function cors(req, res) {
  const origin = req.headers.origin;
  if (!origin) return true;
  const allow = new Set((process.env.APP_ORIGINS || 'capacitor://localhost,https://localhost,http://localhost:5173').split(',').map(x => x.trim()).filter(Boolean));
  if (!allow.has(origin)) return false;
  res.setHeader('access-control-allow-origin', origin);
  res.setHeader('vary', 'Origin');
  res.setHeader('access-control-allow-headers', 'authorization, content-type, mcp-protocol-version, accept');
  res.setHeader('access-control-allow-methods', 'GET, POST, OPTIONS');
  res.setHeader('access-control-max-age', '600');
  return true;
}

function rateLimit(req) {
  const now = Date.now();
  const key = req.socket.remoteAddress || 'unknown';
  let state = usage.get(key);
  if (!state || now - state.start > WINDOW_MS) state = { start: now, count: 0 };
  state.count += 1; usage.set(key, state);
  if (usage.size > 10_000) for (const [address, value] of usage) if (now - value.start > WINDOW_MS) usage.delete(address);
  return state.count <= RATE_LIMIT;
}

async function readJson(req) {
  const pieces = []; let size = 0;
  for await (const piece of req) {
    size += piece.length;
    if (size > LIMIT_BYTES) throw new Error('Request is too large.');
    pieces.push(piece);
  }
  try { return JSON.parse(Buffer.concat(pieces).toString('utf8')); } catch { throw new Error('Send a valid JSON request.'); }
}

function json(res, status, value) {
  const text = JSON.stringify(value);
  res.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'content-length': Buffer.byteLength(text), 'cache-control': 'no-store', 'x-content-type-options': 'nosniff' });
  res.end(text);
}

async function mcp(req, res) {
  const message = await readJson(req);
  if (!message || message.jsonrpc !== '2.0' || typeof message.method !== 'string') return json(res, 400, { jsonrpc: '2.0', id: message?.id ?? null, error: { code: -32600, message: 'Invalid JSON-RPC request.' } });
  const id = message.id;
  if (id === undefined && message.method.startsWith('notifications/')) { res.writeHead(202, { 'cache-control': 'no-store' }); return res.end(); }
  try {
    let result;
    if (message.method === 'initialize') result = { protocolVersion: PROTOCOL, capabilities: { tools: { listChanged: false } }, serverInfo: { name: 'deve-ai-server', version: '1.0.0' } };
    else if (message.method === 'ping') result = {};
    else if (message.method === 'tools/list') result = { tools: [
      { name: 'ai_list_providers', description: 'List AI providers and models configured on this D.E.V.E server.', inputSchema: { type: 'object', properties: {} } },
      { name: 'ai_chat', description: 'Send a prompt to one configured model provider.', inputSchema: { type: 'object', properties: { provider: { type: 'string' }, model: { type: 'string' }, prompt: { type: 'string' } }, required: ['provider', 'model', 'prompt'] } },
      { name: 'ai_council', description: 'Ask 2–5 configured model providers in parallel and return each answer.', inputSchema: { type: 'object', properties: { prompt: { type: 'string' } }, required: ['prompt'] } },
    ] };
    else if (message.method === 'tools/call') {
      const name = message.params?.name, args = message.params?.arguments || {};
      let value;
      if (name === 'ai_list_providers') value = availableProviders();
      else if (name === 'ai_chat') value = await chat({ provider: args.provider, model: args.model, messages: [{ role: 'user', content: String(args.prompt || '') }] });
      else if (name === 'ai_council') value = await council([{ role: 'user', content: String(args.prompt || '') }]);
      else throw new Error('Unknown tool.');
      result = { content: [{ type: 'text', text: typeof value === 'string' ? value : JSON.stringify(value, null, 2) }] };
    } else throw Object.assign(new Error(`Method not found: ${message.method}`), { code: -32601 });
    if (id === undefined) { res.writeHead(202); return res.end(); }
    return json(res, 200, { jsonrpc: '2.0', id, result });
  } catch (error) {
    if (id === undefined) { res.writeHead(202); return res.end(); }
    return json(res, 200, { jsonrpc: '2.0', id, error: { code: error.code || -32000, message: String(error.message || 'Request failed.').slice(0, 1000) } });
  }
}

const server = createServer(async (req, res) => {
  try {
    if (!cors(req, res)) return json(res, 403, { error: 'Origin not allowed.' });
    const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
    if (req.method === 'OPTIONS') { res.writeHead(204); return res.end(); }
    if (url.pathname === '/health' && req.method === 'GET') return json(res, 200, { ok: true, service: 'D.E.V.E AI + MCP', configuredProviders: availableProviders().length });
    if (!['/v1/providers', '/v1/chat', '/v1/council', '/mcp'].includes(url.pathname)) return json(res, 404, { error: 'Route not found.' });
    if (req.method !== (url.pathname === '/v1/providers' ? 'GET' : 'POST')) return json(res, 405, { error: 'Method not allowed.' });
    if (!tokenMatches(req.headers.authorization)) return json(res, 401, { error: 'Invalid server access token.' });
    if (!rateLimit(req)) return json(res, 429, { error: 'Rate limit exceeded. Try again in a minute.' });
    if (url.pathname === '/v1/providers') return json(res, 200, { providers: availableProviders(), councilReady: (() => { try { return councilMembers().length >= 2; } catch { return false; } })() });
    if (url.pathname === '/mcp') return await mcp(req, res);
    const input = await readJson(req);
    if (url.pathname === '/v1/chat') return json(res, 200, { content: await chat(input) });
    return json(res, 200, { responses: await council(input.messages) });
  } catch (error) {
    return json(res, 400, { error: String(error.message || 'Request failed.').slice(0, 1000) });
  }
});

server.requestTimeout = 130_000;
server.headersTimeout = 135_000;
server.listen(PORT, '0.0.0.0', () => console.log(`D.E.V.E AI server listening on ${PORT}`));

