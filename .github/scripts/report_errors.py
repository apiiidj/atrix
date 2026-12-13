#!/usr/bin/env python3
"""
Extrait les erreurs significatives d'un log Gradle et les publie en
annotations GitHub (::error::), lisibles via l'API des check runs.

Objectif : rendre les échecs de compilation diagnostiquables même quand les
logs bruts du job ne sont pas accessibles.
"""
import re
import sys

PATTERNS = re.compile(
    r"("
    r"^e: "                         # erreur javac (mappings Mojang)
    r"|error: "
    r"|^FAILURE:"
    r"|^BUILD FAILED"
    r"|^What went wrong"
    r"|^Execution failed"
    r"|^A problem occurred"
    r"|^> Could not"
    r"|^> Failed"
    r"|^> Compilation"
    r"|^> Task .* FAILED"
    r"|^Caused by:"
    r"|Could not (resolve|find|create|download|GET|open)"
    r"|Cannot (find|resolve|invoke)"
    r"|Unresolved reference"
    r"|incompatible types"
    r"|no suitable (method|constructor)"
    r"|symbol:"
    r"|location:"
    r")"
)


def main() -> int:
    path = sys.argv[1] if len(sys.argv) > 1 else "build.log"
    try:
        with open(path, "r", errors="replace") as handle:
            lines = handle.read().splitlines()
    except OSError as exc:
        print(f"::error title=Log introuvable::{exc}")
        return 0

    picked = []
    seen = set()
    for line in lines:
        stripped = line.strip()
        if not stripped or not PATTERNS.search(stripped):
            continue
        # Raccourcit les chemins absolus pour rester lisible.
        stripped = re.sub(r"file:///\S*/src/", "src/", stripped)
        # Dédoublonne les répétitions (Gradle imprime souvent deux fois).
        key = stripped[:220]
        if key in seen:
            continue
        seen.add(key)
        picked.append(stripped[:400])
        if len(picked) >= 70:
            break

    if not picked:
        picked = [l.strip()[:300] for l in lines[-40:] if l.strip()]

    message = "\n".join(picked)[:6000]
    escaped = (message.replace("%", "%25")
                      .replace("\r", "")
                      .replace("\n", "%0A"))
    print(f"::error title=Erreurs de compilation::{escaped}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
