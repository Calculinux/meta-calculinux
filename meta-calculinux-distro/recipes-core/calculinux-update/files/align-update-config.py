#!/usr/bin/env python3
"""Point the installed cup config at the feed this image was built for.

The upstream file is a template: one machine, one codename, and Release
enabled. An image built for another machine, codename or feed must not keep
those values, or cup looks for bundles that do not exist (wrong machine),
under a codename that may change (wrynose), on a channel that disagrees with
the package feed (a continuous image shipping Release enabled).

Called from the recipe's do_install:

    align-update-config.py <toml> <codename> <channel> <machine> <mirror>

<channel> is the last path component of the channel to enable ("release",
"continuous", "pr"); an empty value keeps whatever the template enables.
"""

import sys


def rewrite(path, codename, want, machine, mirror):
    with open(path, encoding="utf-8") as handle:
        lines = handle.readlines()

    saw_machine = False
    enabled = 0
    in_block = False
    block_start = 0
    subdir = None
    block_enabled = False

    def flush(end):
        nonlocal enabled
        if subdir is None:
            return
        enable = block_enabled
        if want:
            enable = subdir == want
        for i in range(block_start, end):
            stripped = lines[i].lstrip()
            if stripped.startswith("path"):
                lines[i] = f'path = "/update/{codename}/{subdir}"\n'
            elif stripped.startswith("enable"):
                lines[i] = f"enable = {'true' if enable else 'false'}\n"
        if enable:
            enabled += 1

    for i, line in enumerate(lines):
        stripped = line.lstrip()
        if stripped.startswith("[[channels]]"):
            if in_block:
                flush(i)
            in_block = True
            block_start = i
            subdir = None
            block_enabled = False
            continue

        if not in_block:
            if stripped.startswith("machine") and "=" in stripped:
                lines[i] = f'machine = "{machine}"\n'
                saw_machine = True
            elif stripped.startswith("mirror_base_url") and "=" in stripped:
                lines[i] = f'mirror_base_url = "{mirror.rstrip("/")}"\n'
            continue

        if stripped.startswith("path") and "=" in stripped:
            value = stripped.split("=", 1)[1].strip().strip('"').strip("'")
            subdir = value.rstrip("/").rsplit("/", 1)[-1]
        elif stripped.startswith("enable") and "=" in stripped:
            block_enabled = stripped.split("=", 1)[1].strip().startswith("true")

    if in_block:
        flush(len(lines))

    if not saw_machine:
        raise SystemExit("align-update-config: no machine= line in the template")
    if want and enabled != 1:
        raise SystemExit(
            f"align-update-config: expected exactly one channel for '{want}', "
            f"got {enabled}"
        )

    with open(path, "w", encoding="utf-8") as handle:
        handle.writelines(lines)


def main():
    if len(sys.argv) != 6:
        print(__doc__.strip(), file=sys.stderr)
        return 2
    path, codename, want, machine, mirror = sys.argv[1:6]
    try:
        rewrite(path, codename, want.strip(), machine, mirror)
    except OSError as exc:
        print(f"align-update-config: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
