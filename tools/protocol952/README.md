# 952 protocol extraction tools

Static analysis of the original WIN64 clients with GNU objdump (Linux/WSL; not run by the Windows launchers).

1. prot_extract.py  <client.exe> 0x22000 <out.json>   opcode/size registrar tables (reproduces all 352 sizes of the 950 tables)
2. prot_align.py / prot_server.py / client_order.py    evidence: handler code similarity, handler-binding order, code layout order
3. runs.py + overrides.py                              option-ordered structures (IF_BUTTON table, OPPLAYER/OPLOC/OPNPC/OPOBJ blocks)
4. assemble.py -> mapping_950_to_952.json; layout.py -> per-packet layout similarity; report.py -> ENGINE-PACKETS-952.md

## Field-layout decoding (emu.py, probe.py, remap2.py)

emu.py is a small x86-64 interpreter for packet parser functions. probe.py runs a parser on test bytes and
flips each byte to find which output field it feeds, at which bit position, and with which per-byte
transform (plain, +128, 128-, neg; bit-fields too). remap2.py compares the 950 and 952 parsers of each
fixed-size server packet and writes remap_server_fixed.json: for every 952 wire byte, the 950 wire byte it
comes from and the transform change. Validated against the engine's 950 encoders for IF_SETHIDE,
IF_CLOSESUB, VARP_LARGE, VARP_SMALL, VARBIT_LARGE, IF_SETEVENTS and OBJ_ADD (every field, byte for byte).
