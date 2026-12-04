#!/bin/sh
# User-triggered only. Check the active shell's inherited environment and install only if missing.
case "${1:-}" in
    codex) cli=codex; package=@openai/codex; installer_url=https://chatgpt.com/codex/install.sh ;;
    claude) cli=claude; package=@anthropic-ai/claude-code; installer_url=https://claude.ai/install.sh ;;
    *) echo "Unknown CLI" >&2; exit 2 ;;
esac

export PATH="$PATH:/usr/local/bin:$HOME/.local/bin"
if command -v "$cli" >/dev/null 2>&1; then
    exec "$cli"
fi

install_packages() {
    if command -v apk >/dev/null 2>&1; then
        apk add --no-cache "$@"
    elif command -v apt-get >/dev/null 2>&1; then
        apt-get update && apt-get install -y --no-install-recommends "$@"
    elif command -v dnf >/dev/null 2>&1; then
        dnf install -y "$@"
    elif command -v yum >/dev/null 2>&1; then
        yum install -y "$@"
    elif command -v pacman >/dev/null 2>&1; then
        pacman -S --needed --noconfirm "$@"
    else
        echo "Please install prerequisites with your package manager: $*" >&2
        return 1
    fi
}

install_native() {
    if ! command -v curl >/dev/null 2>&1 ||
       ! command -v git >/dev/null 2>&1 ||
       ! command -v bash >/dev/null 2>&1; then
        echo "Installing CLI prerequisites..."
        install_packages curl git bash ca-certificates || return 1
    fi
    installer=$(mktemp) || return 1
    if curl -fsSL --connect-timeout 15 --max-time 120 "$installer_url" -o "$installer"; then
        case "$cli" in
            codex) CODEX_NON_INTERACTIVE=1 sh "$installer" ;;
            claude) bash "$installer" ;;
        esac
        result=$?
    else
        result=1
    fi
    rm -f "$installer"
    return "$result"
}

echo "Installing $cli..."
if install_native && command -v "$cli" >/dev/null 2>&1; then
    exec "$cli"
fi

# Official npm packages are an alternative when the native distribution is unreachable.
echo "Native installation unavailable; trying npm..."
if ! command -v npm >/dev/null 2>&1 || ! command -v node >/dev/null 2>&1; then
    install_packages nodejs npm git bash ca-certificates || exit 1
fi
npm install --global --prefix "$HOME/.local" "$package@latest" || {
    echo "Installation failed. Check the output and network; retry when ready." >&2
    exit 1
}
if command -v "$cli" >/dev/null 2>&1; then
    exec "$cli"
fi
echo "Installation finished, but $cli could not be found on PATH." >&2
exit 1
