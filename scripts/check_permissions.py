#!/usr/bin/env python3
"""Fail if the APK requests any permission outside the reviewed list."""
import re
import sys

ALLOWED = {
    "com.archimede.drivevideo.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
    # Opt-in GPS movement detection (owner decision 2027-01-02).
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
}
text = open(sys.argv[1], encoding="utf-8").read()
if "com.archimede.drivevideo" not in text:
    sys.exit("Unexpected aapt output: package not found")
found = set(re.findall(r"^uses-permission(?:-sdk-23)?: name='([^']+)'", text, re.M))
extra = sorted(found - ALLOWED)
if extra:
    sys.exit("Forbidden permissions: " + ", ".join(extra))
print("Permission check passed")
