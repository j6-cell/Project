const categories = [
  ['Large Language Models & AI Assistants', ['ChatGPT (OpenAI)', 'Claude (Anthropic)', 'Gemini (Google)', 'Grok (xAI)', 'DeepSeek (DeepSeek AI)', 'Qwen / Qwen-Coder (Alibaba Cloud)', 'Llama (Meta)', 'Mistral AI / Le Chat (Mistral)', 'Cohere Command R+ (Cohere)', 'Yi (01.AI)', 'GLM / Zhipu AI (Zhipu)', 'Baidu ERNIE Bot (Baidu)', 'Hunyuan (Tencent)', 'Kimi AI (Moonshot AI)', 'MiniMax (MiniMax AI)', 'StepFun (StepFun)', 'Inflection Pi (Inflection AI)', 'Phi (Microsoft)', 'Gemma (Google DeepMind)', 'Falcon (Technology Innovation Institute)']],
  ['AI Search Engines & Research Tools', ['Perplexity AI', 'You.com', 'Consensus', 'Elicit', 'Scite.ai', 'ResearchRabbit', 'Scholarcy', 'Komo AI', 'Brave Leo', 'Genspark', 'Liner AI', 'Phind', 'Andi Search', 'Metaphor / Exa AI', 'WolframAlpha (Computational AI)']],
  ['AI Coding & Developer Assistants', ['Cursor', 'GitHub Copilot', 'Replit Agent', 'Bolt.new', 'Lovable.dev', 'v0 (Vercel)', 'Tabnine', 'Codeium / Windsurf', 'Amazon Q Developer', 'Sourcegraph Cody', 'CodeLlama', 'Devv AI', 'Aider', 'Augment Code', 'Magic.dev']],
  ['Image Generation & Visual AI', ['Midjourney', 'Stable Diffusion (Stability AI)', 'DALL-E (OpenAI)', 'FLUX.1 (Black Forest Labs)', 'Ideogram', 'Leonardo.ai', 'Adobe Firefly', 'Imagen (Google)', 'Playground AI', 'Recraft', 'Magnific AI', 'SeaArt AI', 'Krea AI', 'Canva Magic Media', 'Clipdrop (Stability AI)']],
  ['Video Generation & Editing AI', ['Sora (OpenAI)', 'Runway Gen-2 / Gen-3 / Gen-4', 'Pika Labs (Pika.art)', 'Luma Dream Machine', 'Haiper AI', 'Kling AI (Kuaishou)', 'Google Veo', 'Viggle AI', 'PixVerse', 'HeyGen', 'Synthesia', 'Colossyan', 'Opus Clip', 'Descript', 'Captions.ai', 'InVideo AI']],
  ['Voice, Speech & Audio AI', ['ElevenLabs', 'Suno AI', 'Udio', 'Murf.ai', 'Speechify', 'Play.ht', 'Resemble AI', 'WellSaid Labs', 'OpenAI Whisper', 'Rask AI', 'Lovo.ai', 'Soundraw', 'Boomy', 'AIVA', 'Voicemod AI', 'ElevenLabs Reader']],
  ['Productivity, Workspace & Note-Taking AI', ['Microsoft Copilot (Office 365)', 'Notion AI', 'Zapier Central / Zapier AI', 'Gamma App', 'Beautiful.ai', 'Taskade AI', 'Granola AI', 'Otter.ai', 'Fireflies.ai', 'Fathom AI', 'Mem.ai', 'Craftsman / Craft AI', 'Shortwave AI', 'Superhuman AI', 'ClickUp Brain', 'Asana Intelligence', 'Coda AI', 'Motion AI']],
  ['Design, UX & Web Automation AI', ['Framer AI', 'Webflow Apps AI', 'Uizard', 'Galileo AI', 'Relume AI', 'Khroma AI', 'Looka', 'Brandmark AI']],
  ['Marketing, Writing & Copywriting AI', ['Jasper AI', 'Copy.ai', 'Writesonic', 'Grammarly Business / GrammarlyGO', 'Writer.com', 'Wordtune', 'Anyword', 'Rytr', 'QuillBot', 'Sudowrite']],
  ['Autonomous Agents, Automation & Infrastructure', ['AutoGPT', 'BabyAGI', 'Devin (Cognition)', 'AgentGPT', 'Lindy AI', 'Botpress', 'Voiceflow', 'CrewAI', 'LangChain / LangGraph Ecosystem', 'Dify.ai', 'Flowise AI', 'n8n AI Nodes', 'Gumloop', 'Relevance AI', 'MindStudio', 'Tavus', 'Fixie AI']],
];

const adapters = new Set(['ChatGPT (OpenAI)', 'Claude (Anthropic)', 'Gemini (Google)', 'Llama (Meta)', 'CodeLlama', 'Gemma (Google DeepMind)', 'Phi (Microsoft)']);

export const AI_CATALOG = categories.flatMap(([category, names], categoryId) => names.map((name) => ({
  id: `${categoryId}-${name.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`,
  name,
  category,
  adapter: adapters.has(name),
})));
export const AI_CATEGORIES = categories.map(([title, names]) => ({ title, count: names.length }));

