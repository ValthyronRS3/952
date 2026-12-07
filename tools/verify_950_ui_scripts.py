#!/usr/bin/env python3
"""REDIRECT (r6 systemsui, 2026-09-22) - install as 950RevTest/tools/verify_950_ui_scripts.py.

The complete 950 CS2 decoder is Valthyron952/tools/verify_950_ui_scripts.py (round 3: 21,098 / 21,098
950 scripts, the client's own operand-width registration, exact + positional 947->950 maps). This
project-root copy used to be the 10 Sep version (20,918 decoded, 180 silently skipped). Importing or
running this file now loads the complete module and re-exports every public name, so existing
callers (`decode(data, inverse)`, `normalize`, `lines`, `NAMES`, `cache`, ...) keep working and gain
the complete decoder; `decode` additionally accepts the optional `widths950` argument.
Use the map in protocol-analysis/ui-scripts-950-evidence.json (now the round-3 file) for `inverse`.
"""
import importlib.util, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
_PROJECT = Path(os.environ.get("REV950_PROJECT", r"C:\Users\developer\Desktop\950RevTest"))
_REAL = _PROJECT / "Valthyron952" / "tools" / "verify_950_ui_scripts.py"
_spec = importlib.util.spec_from_file_location("verify_950_ui_scripts_complete", str(_REAL))
_complete = importlib.util.module_from_spec(_spec)
sys.modules["verify_950_ui_scripts_complete"] = _complete
_spec.loader.exec_module(_complete)
globals().update({k: v for k, v in vars(_complete).items() if not k.startswith("__")})

if __name__ == "__main__":
    _complete.main()
