#!/usr/bin/env python3
import unittest
from verify_signer import verify

EXPECTED = "658185609177f85889fb2e82fe79362f3ec9459d8fa8746e7165db72df812983"
HEADER = "Verifies\nNumber of signers: 1\n"


class SignatureReportTests(unittest.TestCase):
    def test_current_build_tools(self):
        verify(HEADER + "V2 Signer: certificate SHA-256 digest: " + EXPECTED, EXPECTED)

    def test_legacy_build_tools(self):
        verify(HEADER + "Signer #1 certificate SHA-256 digest: " + EXPECTED.upper(), EXPECTED)

    def test_duplicate_schemes(self):
        verify(HEADER + "V2 Signer: certificate SHA-256 digest: " + EXPECTED +
               "\nV3 Signer: certificate SHA-256 digest: " + EXPECTED, EXPECTED)

    def test_mismatch(self):
        with self.assertRaises(ValueError):
            verify(HEADER + "V2 Signer: certificate SHA-256 digest: " + "0" * 64, EXPECTED)

    def test_missing_signer(self):
        with self.assertRaises(ValueError):
            verify(HEADER, EXPECTED)

    def test_multiple_signers(self):
        with self.assertRaises(ValueError):
            verify("Verifies\nNumber of signers: 2\nV2 Signer: certificate SHA-256 digest: " + EXPECTED, EXPECTED)

    def test_verification_failure(self):
        with self.assertRaises(ValueError):
            verify("DOES NOT VERIFY\nNumber of signers: 1\nV2 Signer: certificate SHA-256 digest: " + EXPECTED, EXPECTED)


if __name__ == "__main__":
    unittest.main()
