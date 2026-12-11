#!/usr/bin/env python3
"""Turns `docker export` output into the archive the app downloads, and describes it in a manifest.

Usage: docker export CONTAINER | python3 pack.py --version N --url-base URL --output DIR [--component name=version ...]
"""

import argparse
import hashlib
import json
import subprocess
import sys
import tarfile
from pathlib import Path

# Provided by Android or written by the app on the device; Docker leaves placeholders there.
EMPTY_DIRECTORIES = ("dev", "proc", "sys", "run", "tmp")
DROPPED = {".dockerenv", "etc/resolv.conf", "etc/hosts", "etc/hostname", "etc/mtab"}


def is_wanted(member: tarfile.TarInfo) -> bool:
    name = member.name.removeprefix("./").strip("/")
    if name in DROPPED or member.ischr() or member.isblk() or member.isfifo():
        return False
    return not any(name.startswith(f"{directory}/") for directory in EMPTY_DIRECTORIES)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", type=int, required=True)
    parser.add_argument("--url-base", required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--component", action="append", default=[])
    options = parser.parse_args()

    options.output.mkdir(parents=True, exist_ok=True)
    archive = options.output / f"environment-{options.version}-arm64.tar.gz"
    sizes: dict[str, int] = {}
    entries = unpacked = hard_links = 0

    with archive.open("wb") as output:
        gzip = subprocess.Popen(["pigz", "-9", "-n"], stdin=subprocess.PIPE, stdout=output)
        with (
            tarfile.open(fileobj=sys.stdin.buffer, mode="r|") as source,
            tarfile.open(fileobj=gzip.stdin, mode="w|", format=tarfile.PAX_FORMAT) as target,
        ):
            for member in source:
                if not is_wanted(member):
                    continue
                target.addfile(member, source.extractfile(member) if member.isreg() else None)
                entries += 1
                if member.isreg():
                    sizes[member.name] = member.size
                    unpacked += member.size
                elif member.islnk():
                    # App storage has no hard links, so the app stores a second copy.
                    size = sizes.get(member.linkname, 0)
                    sizes[member.name] = size
                    unpacked += size
                    hard_links += size
        gzip.stdin.close()
        if gzip.wait() != 0:
            raise SystemExit("pigz failed")

    with archive.open("rb") as data:
        sha256 = hashlib.file_digest(data, "sha256").hexdigest()
    manifest = {
        "version": options.version,
        "archive": {
            "url": f"{options.url_base}/{archive.name}",
            "size": archive.stat().st_size,
            "sha256": sha256,
            "unpackedSize": unpacked,
            "entries": entries,
        },
        "components": dict(component.split("=", 1) for component in options.component),
    }
    text = json.dumps(manifest, indent=2) + "\n"
    (options.output / "environment.json").write_text(text)
    print(text)
    print(f"Copies of hard links: {hard_links / 1e6:.0f} MB")
    print("Largest files:")
    for name, size in sorted(sizes.items(), key=lambda item: -item[1])[:15]:
        print(f"  {size / 1e6:7.1f} MB  {name}")


if __name__ == "__main__":
    main()
