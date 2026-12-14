"""DEVE v0.2 - fully local. Needs only: Termux, Termux:API app, llama.cpp server running locally.
No cloud, no API keys. Uses only the Python standard library.
Run:  python deve.py          (typing)
      python deve.py --voice  (speak / listen)
"""
import json, subprocess, sys, time, urllib.request
import deve_core as core
import sync

SERVER = "http://127.0.0.1:8080/v1/chat/completions"
VOICE = "--voice" in sys.argv


def think(system_prompt, history, user_text):
    return core.ask_local_model(system_prompt, user_text, history)


def speak(text):
    print("DEVE:", text)
    if VOICE:
        subprocess.run(["termux-tts-speak", text])


def listen():
    if not VOICE:
        return input("> ").strip()
    out = subprocess.run(["termux-speech-to-text"], capture_output=True, text=True).stdout
    text = out.strip()
    print("You:", text)
    return text


# ---- tools (each name must also exist in core.PERMISSIONS) ----
def t_read_time(args):
    return time.strftime("It is %H:%M on %A.")

def t_system_info(args):
    out = subprocess.run(["termux-battery-status"], capture_output=True, text=True).stdout
    try:
        b = json.loads(out)
        return f"Battery is {b['percentage']} percent."
    except Exception:
        return "I couldn't read the battery."

def t_take_note(args):
    with open("notes.txt", "a") as f:
        f.write(args.get("text", "") + "\n")
    return "Noted."

def t_open_app(args):
    url = args.get("url", "")
    subprocess.run(["termux-open-url", url])
    return "Opening it."

TOOLS = {"read_time": t_read_time, "system_info": t_system_info,
         "take_note": t_take_note, "open_app": t_open_app}


def run_tool(reply):
    """Understand -> authorize -> execute -> verify -> report."""
    try:
        call = json.loads(reply)
        name, args = call["tool"], call.get("args", {})
    except Exception:
        return None  # not a tool call, just speech
    if name not in TOOLS or not core.authorize(name):
        return "I can't do that."
    return TOOLS[name](args)


def main():
    mem = core.load_memory()
    mode, history = "default", []
    speak(f"DEVE online. Hello, {mem['user_name']}.")
    while True:
        text = listen()
        if not text:
            continue
        low = text.lower()
        if low in ("quit", "goodbye deve", "shut down"):
            speak("Goodbye.")
            break
        if low.startswith("mode "):
            mode = low.split(" ", 1)[1].strip()
            speak(f"{mode} mode.")
            continue
        if low in ("backup", "back up memory"):
            speak(sync.backup()); continue
        if low in ("restore", "restore memory"):
            speak(sync.restore()); continue
        if low.startswith("remember "):
            core.remember(mem, text[9:])
            speak("I'll remember that.")
            continue
        reply = think(core.build_prompt(mem, mode), history, text)
        result = run_tool(reply)
        final = result if result is not None else reply
        history += [{"role": "user", "content": text}, {"role": "assistant", "content": final}]
        speak(final)


if __name__ == "__main__":
    main()
