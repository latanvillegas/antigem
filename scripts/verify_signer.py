#!/usr/bin/env python3
"""Fail closed unless apksigner reports one signer with the expected SHA-256."""
import re
import sys
from pathlib import Path


def verify(report: str, expected: str) -> None:
    expected = expected.strip().lower()
    if not re.fullmatch(r"[0-9a-f]{64}", expected):
        raise ValueError("Invalid expected certificate SHA-256")
    counts = re.findall(r"^Number of signers:\s*(\d+)\s*$", report, re.MULTILINE)
    if counts != ["1"]:
        raise ValueError("APK must report exactly one signer")
    if not re.search(r"^Verifies\s*$", report, re.MULTILINE):
        raise ValueError("APK verification did not succeed")
    digests = re.findall(
        r"^(?:Signer #1|V[1-4](?:\.\d+)? Signer(?: #1)?):?"
        r" certificate SHA-256 digest:\s*([0-9a-fA-F]{64})\s*$",
        report,
        re.MULTILINE,
    )
    if not digests:
        raise ValueError("No signer certificate SHA-256 found")
    if {digest.lower() for digest in digests} != {expected}:
        raise ValueError("APK signing certificate mismatch")
    print("Verified expected APK signing certificate:", expected)


def main() -> int:
    if len(sys.argv) != 3:
        print("Usage: verify_signer.py REPORT EXPECTED_SHA256_FILE", file=sys.stderr)
        return 2
    try:
        verify(Path(sys.argv[1]).read_text(), Path(sys.argv[2]).read_text())
    except (OSError, ValueError) as exc:
        print(f"Signature verification failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
