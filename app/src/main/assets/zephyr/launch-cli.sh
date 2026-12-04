#!/bin/sh
# User-triggered only. Check the active shell's inherited environment and install only if missing.
case "${1:-}" in
    codex) cli=codex; package=@openai/codex ;;
    claude) cli=claude; package=@anthropic-ai/claude-code ;;
    *) echo "Unknown CLI" >&2; exit 2 ;;
esac

# Preserve the existing PATH; also recognize common existing native or global installs.
export PATH="$PATH:/usr/local/bin:$HOME/.local/bin"
if command -v "$cli" >/dev/null 2>&1; then
    exec "$cli"
fi

ensure_dependencies() {
    if command -v npm >/dev/null 2>&1 &&
       command -v node >/dev/null 2>&1 &&
       command -v git >/dev/null 2>&1 &&
       command -v bash >/dev/null 2>&1; then
        return 0
    fi
    echo "Installing CLI prerequisites..."
    if command -v apk >/dev/null 2>&1; then
        apk add --no-cache nodejs npm git bash ca-certificates
    elif command -v apt-get >/dev/null 2>&1; then
        apt-get update && apt-get install -y nodejs npm git bash ca-certificates
    elif command -v dnf >/dev/null 2>&1; then
        dnf install -y nodejs npm git bash ca-certificates
    elif command -v yum >/dev/null 2>&1; then
        yum install -y nodejs npm git bash ca-certificates
    elif command -v pacman >/dev/null 2>&1; then
        pacman -S --needed --noconfirm nodejs npm git bash ca-certificates
    else
        echo "Please install Node.js, npm, Git and Bash with your package manager." >&2
        return 1
    fi
}

ensure_dependencies || exit 1
echo "Installing $cli..."
npm install --global --prefix "$HOME/.local" "$package@latest" || {
    echo "Installation failed. Check the output and network; retry when ready." >&2
    exit 1
}
if command -v "$cli" >/dev/null 2>&1; then
    exec "$cli"
fi
echo "Installation finished, but $cli could not be found on PATH." >&2
exit 1
