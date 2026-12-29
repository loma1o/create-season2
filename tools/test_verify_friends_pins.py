"""Run from the repository root with python -m unittest tools.test_verify_friends_pins."""
import unittest

from tools.verify_friends_pins import accepts


class PinRangeTests(unittest.TestCase):
    def test_platform_versions(self):
        self.assertTrue(accepts("21.1.268", "[21.1.256,21.2)"))
        self.assertTrue(accepts("21.1.256", "[21.1.256, 21.2)"))
        self.assertFalse(accepts("21.1.255", "[21.1.256,21.2)"))
        self.assertFalse(accepts("21.2.0", "[21.1.256,21.2)"))
        self.assertTrue(accepts("1.21.1", "[1.21.1]"))
        self.assertFalse(accepts("1.21.2", "[1.21.1,1.21.2)"))

    def test_bad_field_guide_range(self):
        for spec in ("[21.2.056,21.2)", "[21.2.0,21.2)", "[21.1,21.2"):
            with self.subTest(spec=spec), self.assertRaises(ValueError):
                accepts("21.1.268", spec)

    def test_internal_versions(self):
        self.assertTrue(accepts("1.4.1", "[1.4.1]"))
        self.assertFalse(accepts("1.4.0", "[1.4.1]"))
        self.assertTrue(accepts("1.4.1", "(1.4,)"))
        self.assertFalse(accepts("1.4.0", "(1.4,)"))
