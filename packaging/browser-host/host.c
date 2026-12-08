#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>

#define EXTENSION_ORIGIN "chrome-extension://dcgbpfhbdppjcipkndekkconnhmfakkg/"
#define MAX_MESSAGE 128

/* The desktop app creates this per-user directory when registering the host.
   Separate files allow Chrome, Edge and different profiles to overlap. */
#ifdef _WIN32
#include <fcntl.h>
#include <io.h>
#include <process.h>
#include <wchar.h>

static wchar_t marker[32768];

static int prepare_path(void) {
    const wchar_t *base = _wgetenv(L"LOCALAPPDATA");
    if (base == NULL || *base == 0) return 0;
    int length = swprintf(marker, sizeof(marker) / sizeof(*marker),
        L"%ls\\Transcript Reminder\\BrowserSessions\\session-%d.active", base, _getpid());
    return length > 0 && (size_t)length < sizeof(marker) / sizeof(*marker);
}

static FILE *open_marker(void) { return _wfopen(marker, L"wb"); }
static int remove_marker(void) { return _wremove(marker); }

#else
#include <limits.h>
#include <unistd.h>
#include <sys/stat.h>
#ifndef PATH_MAX
#define PATH_MAX 4096
#endif

static char marker[PATH_MAX];

static int prepare_path(void) {
    const char *base = getenv("HOME");
    if (base == NULL || *base == 0) return 0;
    int length = snprintf(marker, sizeof(marker),
        "%s/Library/Application Support/Transcript Reminder/BrowserSessions/session-%ld.active",
        base, (long)getpid());
    return length > 0 && (size_t)length < sizeof(marker);
}

static FILE *open_marker(void) { return fopen(marker, "wb"); }
static int remove_marker(void) { return remove(marker); }
#endif

static const char *skip_space(const char *p) {
    while (*p == ' ' || *p == '\t' || *p == '\n' || *p == '\r') ++p;
    return p;
}

/* The extension sends one boolean. Reject unexpected fields, embedded NUL
   bytes and oversized frames without ever printing native protocol data. */
static int parse_active(const char *p, size_t length, int *active) {
    if (memchr(p, '\0', length) != NULL) return 0;
    p = skip_space(p);
    if (*p++ != '{') return 0;
    p = skip_space(p);
    if (strncmp(p, "\"active\"", 8) != 0) return 0;
    p = skip_space(p + 8);
    if (*p++ != ':') return 0;
    p = skip_space(p);
    if (strncmp(p, "true", 4) == 0) {
        *active = 1;
        p += 4;
    } else if (strncmp(p, "false", 5) == 0) {
        *active = 0;
        p += 5;
    } else return 0;
    p = skip_space(p);
    if (*p++ != '}') return 0;
    return *skip_space(p) == '\0';
}

static int clear_marker(void) {
    return remove_marker() == 0 || errno == ENOENT;
}

static int read_messages(void) {
    for (;;) {
        uint32_t length;
        /* Chrome's four-byte header uses the host's native byte order. */
        size_t got = fread(&length, 1, sizeof(length), stdin);
        if (got == 0 && feof(stdin)) return 0;
        if (got != sizeof(length) || length == 0 || length > MAX_MESSAGE) return 1;
        char payload[MAX_MESSAGE + 1];
        if (fread(payload, 1, length, stdin) != length) return 1;
        payload[length] = '\0';
        int active;
        if (!parse_active(payload, length, &active)) return 1;
        if (active) {
            FILE *file = open_marker();
            if (file == NULL) return 1;
            /* An actual write also refreshes LastWriteTime on Windows. */
            int wrote = fputc('1', file);
            if (fclose(file) != 0 || wrote == EOF) return 1;
        } else if (!clear_marker()) return 1;
    }
}

int main(int argc, char **argv) {
    if (argc < 2 || strcmp(argv[1], EXTENSION_ORIGIN) != 0 || !prepare_path()) return 1;
#ifdef _WIN32
    if (_setmode(_fileno(stdin), _O_BINARY) < 0) return 1;
#else
    umask(0077);
#endif
    if (!clear_marker()) return 1;
    int status = read_messages();
    if (!clear_marker()) return 1;
    return status;
}
