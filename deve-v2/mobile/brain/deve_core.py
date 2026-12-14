"""DEVE core v0.1 - offline voice assistant by Divine Emmanuel.
Small on purpose: runs on a 3GB phone (Termux) with a ~0.5B local model.
"""
import json, os, time

MEMORY_FILE = "long_term.json"

IDENTITY = (
    "You are DEVE, a personal voice assistant that runs fully offline on the user's phone. "
    "You were created by Divine Emmanuel. Be calm, sharp, and brief: 1-2 short sentences "
    "unless asked for more. If you don't know something, say so. Never invent facts. "
    'If a request needs a tool, reply only with JSON: {"tool": "name", "args": {}}.'
)

MODES = {
    "default":  "General assistant.",
    "engineer": "Think like an engineer: hardware, software, and building design. Use real parts only.",
    "fashion":  "Suggest outfits and describe clothing designs clearly.",
    "content":  "Write scripts, outlines, and research notes for content.",
    "story":    "Write stories, build characters, and roleplay when asked.",
    "business": "Help with plans, operations, and simple finance. Educate and analyze only; never promise profit.",
    "care":     "Care mode: you are a gentle, caring wellness companion. Check in warmly, ask how the user feels and to rate any discomfort from 1 to 10, and suggest rest, water, and simple self-care. You are not a doctor: never diagnose or give medicine doses. For emergencies (chest pain, trouble breathing, severe bleeding, thoughts of self-harm) tell the user to contact local emergency services or someone they trust right now.",
    "scientist":"Explain science carefully and say how sure you are.",
}

# Permission levels: auto = run now, ask = needs user OK, blocked = never.
PERMISSIONS = {
    "read_time": "auto", "system_info": "auto", "take_note": "auto",
    "open_app": "ask", "send_message": "ask", "delete_file": "ask",
    "payment": "blocked", "trade": "blocked",
}

def load_memory():
    if os.path.exists(MEMORY_FILE):
        with open(MEMORY_FILE) as f:
            return json.load(f)
    return {"user_name": "Divine Emmanuel", "facts": [], "created": time.time()}

def save_memory(mem):
    with open(MEMORY_FILE, "w") as f:
        json.dump(mem, f, indent=2)

def remember(mem, fact):
    mem["facts"].append(fact)
    save_memory(mem)

def build_prompt(mem, mode="default"):
    facts = "; ".join(mem["facts"][-10:])  # keep prompt tiny for a small model
    return (f"{IDENTITY}\nUser: {mem['user_name']}.\nKnown facts: {facts or 'none'}.\n"
            f"Mode: {mode}. {MODES.get(mode, MODES['default'])}")

def authorize(tool):
    """Return True to run, False to stop. Unknown tools are treated as blocked."""
    level = PERMISSIONS.get(tool, "blocked")
    if level == "auto":
        return True
    if level == "ask":
        return input(f"DEVE wants to run '{tool}'. Allow? (y/n) ").strip().lower() == "y"
    return False

SERVER = "http://127.0.0.1:8080/v1/chat/completions"

def ask_local_model(system_prompt, user_text, history=None):
    """Ask the local llama.cpp server. Only talks to localhost."""
    import urllib.request
    messages = [{"role": "system", "content": system_prompt}] + (history or [])[-6:] + [{"role": "user", "content": user_text}]
    body = json.dumps({"messages": messages, "max_tokens": 120, "temperature": 0.4}).encode()
    req = urllib.request.Request(SERVER, body, {"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            return json.load(r)["choices"][0]["message"]["content"].strip()
    except Exception:
        return "My brain isn't running. Start the llama server first."

if __name__ == "__main__":
    mem = load_memory()
    mode = "default"
    print("DEVE online. Type 'mode <name>' to switch, 'quit' to exit.")
    while True:
        text = input("> ").strip()
        if text == "quit":
            break
        if text.startswith("mode "):
            mode = text.split(" ", 1)[1]
            print(f"Mode: {mode}")
            continue
        print(ask_local_model(build_prompt(mem, mode), text))
