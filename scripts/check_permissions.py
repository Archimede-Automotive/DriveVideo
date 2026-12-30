#!/usr/bin/env python3
"""Fail if the APK requests anything but its own AndroidX receiver-guard permission."""
import re
import sys

ALLOWED = {"com.archimede.drivevideo.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}
text = open(sys.argv[1], encoding="utf-8").read()
if "com.archimede.drivevideo" not in text:
    sys.exit("Unexpected aapt output: package not found")
found = set(re.findall(r"^uses-permission(?:-sdk-23)?: name='([^']+)'", text, re.M))
extra = sorted(found - ALLOWED)
if extra:
    sys.exit("Forbidden permissions: " + ", ".join(extra))
print("Permission check passed")
