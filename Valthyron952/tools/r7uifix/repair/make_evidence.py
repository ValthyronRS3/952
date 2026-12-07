import json, re, os, subprocess
T = r'C:\Users\developer\Desktop\950RevTest\temp\top50'
P = T + r'\out\r7-uifix-probe-src\r8'
Wk = T + r'\wiki\r7-uifix'
out = []
w = out.append
w("# r7 uifix repair (22 Sep 2026): evidence for the skybox rows and filters added in the repair pass.")
w("# Read-only: 950 cache via the probes in tools/r7uifix/repair/, the 950 WIN64 client via tools/dis950.py")
w("# (rs2client.exe sha256 fc749254...), and RS3 wiki Bucket 'coordinates' pins (runescape.wiki api.php, cached in")
w("# temp/top50/wiki/r7-uifix/pins_*.json). Every number below was printed by those tools.")
w("")
w("######## 1. What a filter is: ENVIRONMENT_OVERRIDE bits 17-19 = colour-remap slots")
w("# Client strings (shader uniforms): sColourRemapTex1 0x140b92310, sColourRemapTex2 0x140b92328, sColourRemapTex3")
w("# 0x140b92240, uColourRemapWeightings 0x140b92360; referenced only through the uniform descriptor table at")
w("# 0x140c74170..0x140c741b8 (8-byte pointers, 0x18 stride):")
table = subprocess.run(['python', 'dis950.py', 'bytes', '0x140c74168', '0x60'], cwd=r'C:\Users\developer\Desktop\950RevTest\tools',
                       capture_output=True, text=True).stdout
for l in table.splitlines(): w("#   " + l)
w("# Parser 0x1404025A0, the loop for bits 17..19 (rsi = 0..2, bit = rsi + 0x11): u16 id (big-endian, zero-extended),")
w("# then a big-endian f32 weight, stored as {id, weight} at override+0xB4 + 12*slot with a present flag:")
for l in open(P + r'\parser_b90.txt'): w("  " + l.rstrip())
w("# Applier 0x1402F2A50, from 0x1402F2F60: bit 17 -> ids[0]/weights[0], bit 18 -> [1], bit 19 -> [2] of the arrays")
w("# whose pointers live at environment+0x218 (ids) and +0x250 (weights):")
for l in open(P + r'\applier_f60.txt'): w("  " + l.rstrip())
w("# The map decoder writes the same arrays: 0x1402F26C8 lea rcx,[r14+0x210] ; 0x1402F26F7 call 0x1403FE650, which")
w("# fills ids with -1, zeroes weights, then reads u16 id -> [[rcx+8]] (= env+0x218 slot 0), f32 -> [[rcx+0x40]]")
w("# (= env+0x250 slot 0), and a second u16/f32 pair into the SAME slot 0 (see reports/r7-uifix-environment-")
w("# disassembly.txt, envsub_0x1403fe650). So a map square's effective remap is its second pair (file 6 bytes")
w("# 205..210); bit 17 of the override replaces exactly that slot.")
w("")
w("######## 2. The remap id is an index-8 sprite: a 256x16 RGB 16^3 LUT")
w("# Sprite format (index 8, file 0): u8 0, u8 0, u16 width, u16 height, width*height*3 RGB, u16 0x8001 (checked on")
w("# sprite 2000: 8x8 -> 200 bytes; sprite 100: 964x296 -> 856040 bytes). LUT layout x = 16*b + r, y = g; identity")
w("# (17r, 17g, 17b) - sprites 16901 and 20829 are exactly that (idDev 0.0 below).")
envs = [l for l in open(P + r'\envgrid.txt')]
luts = {}
for l in open(P + r'\luts.tsv'):
    f = l.rstrip('\n').split('\t')
    if f[0].isdigit(): luts[int(f[0])] = f
eff = set(); first = set()
for l in envs:
    m = re.search(r'lut=(-?\d+)/[\d.]+ (-?\d+)/', l); a, b = int(m.group(1)), int(m.group(2))
    if a != -1: first.add(a & 0xffff)
    if b != -1: eff.add(b & 0xffff)
w("# Census: %d map squares with file 6; %d distinct effective remap ids, %d missing from the LUT sprites; %d distinct"
  % (len(envs), len(eff), len(eff - set(luts)), len(first)))
w("# first-pair ids, %d missing. %d LUT sprites exist in index 8; %d are used by no map square."
  % (len(first - set(luts)), len(luts), len(set(luts) - eff - first)))
w("# LutSurveyProbe (idDev = mean |out - identity|; greyChroma = mean max-min channel; invDev = mean |out - (255 -")
w("# identity)|; dR/dG/dB = mean shift; satRatio/lumaGain vs identity; black/white = entries for (0,0,0)/(15,15,15)):")
for l in open(P + r'\luts.tsv'): w("  " + l.rstrip())
w("# Unique by content: 16902 is the only LUT with invDev 0.0 (every entry = 255 - identity) -> 'Colour Invert'")
w("# (wiki: 'All colours inverted.'); 16903 is the only LUT with greyChroma 0.0 (R = G = B in all 4096 entries) ->")
w("# 'Greyscale' (wiki: 'All colours changed to shades of grey.'). Both are verified entry by entry at startup.")
w("# 28655 is used by exactly six squares, all Goshima island (section 3): satRatio 0.49, lumaGain 0.94, black 00202b,")
w("# white e8e8e8 -> 'Goshima' filter (wiki: 'Darkened and slightly desaturated, like a dreary day.'), weight 0.70 as")
w("# the island uses it. No other filter row is identified: the 169xx family (16901 identity, 16902, 16903, 16904-16914)")
w("# probably holds more of the 2017 set, but naming Warm/Cool/Sepia/... from statistics alone would be a guess.")
w("")
w("######## 3. Goshima (skybox row 7, filter row 5)")
w("# Wiki pins for Goshima are on mapid 28 (not game coordinates):")
for n in ["Jiangshi", "Dead_moai", "Goshima_teleport", "Mushroom_cluster"]:
    d = json.load(open(Wk + r'\pins_%s.json' % n))
    for r in d['bucket']: w("#   %s mapid %s: %s" % (r['page_name'], r.get('mapid'), list(zip(r['x'], r['y']))))
w("# Cache world map 28 ('main', 'RuneScape Surface', index 23 group 0) sections (u8 plane, src x0 y0 x1 y1, dst x0 y0")
w("# x1 y1; 34 sections consume the record exactly):")
h = [l for l in open(P + r'\worldmaps.txt') if l.startswith('28\t')][0].rstrip('\n').split('\t')[5]
b = bytes.fromhex(h); p = 8
for i in range(b[7]):
    s = b[p:p + 17]; p += 17; v = [int.from_bytes(s[1 + 2 * k:3 + 2 * k], 'big') for k in range(8)]
    w("#   %2d plane %d src %s dst %s" % (i, s[0], v[0:4], v[4:8]))
w("# Section 0 is the only one whose dst holds the pins: game = mapid28 + (-1984, +9664). Jiangshi 4479,1926 -> 2495,11590")
w("# = square 38,181; Goshima teleport 4446,1882 -> 2462,11546 = 38,180; every Dead moai/mushroom pin at x>=4435 lands")
w("# in 38..39,180..181. Squares 35..41 x 178..184 (EnvGridProbe):")
def sq(l):
    x, y = l.split()[0].split(','); return int(x), int(y)
for l in envs:
    x, y = sq(l)
    if 35 <= x <= 41 and 178 <= y <= 184: w("   " + l.rstrip())
w("# -> skybox 93, sky texture 13812, remap 28655 @ 0.70 on the island block 38..40,180..181; the sea around it is 53/13813.")
w("")
w("######## 4. Throne (skybox row 4)")
w("# Wiki: 'Swirling purple clouds with little light, also encountered in The Empty Throne Room during Children of Mah'.")
w("# Pins in 2560..2815,12608..12735 (bucket 'coordinates'):")
d = json.load(open(Wk + r'\pins_throne_area.json'))
for r in d['bucket']: w("#   %s plane %s %s" % (r['page_name'], r.get('plane'), list(zip(r['x'], r['y']))))
w("# -> the Children of Mah throne room is square 41,197 (skybox -1 itself). Every square that uses skybox 98:")
for l in envs:
    if ' skybox=98 ' in l: w("   " + l.rstrip())
w("# -> the seven squares ringing the throne room, and nowhere else. Row 4 = skybox 98, texture 13813 (six of seven).")
w("# The current Empty Throne Room (world map 709, centre 2847,12637 = square 44,197) has skybox -1 / 13800.")
w("")
w("######## 5. Shattered Worlds (skybox row 11)")
d = json.load(open(Wk + r'\pins_Bank_chest__Shattered_Worlds_.json'))
w("# Wiki 'Bank chest (Shattered Worlds)' pins: %s" % [(r['x'][0], r['y'][0], r.get('plane')) for r in d['bucket']])
w("# -> the seven world templates, squares 47..53 x 103 (one chest each). Squares 47..53 x 100..103:")
for l in envs:
    x, y = sq(l)
    if 47 <= x <= 53 and 100 <= y <= 103: w("   " + l.rstrip())
w("# All seven worlds: skybox 104, each with its own sky texture and lighting. Other squares with 104:")
for l in envs:
    x, y = sq(l)
    if ' skybox=104 ' in l and not (47 <= x <= 53 and 100 <= y <= 103): w("   " + l.rstrip())
w("# Row 11 = skybox 104 alone (bit 16); no texture is sent because the worlds disagree on it.")
w("")
w("######## 6. Paterdomus (skybox row 12)")
for s in ["53,54", "48,50", "48,51", "48,52", "49,50"]:
    for l in envs:
        if l.startswith(s + ' '): w("   " + l.rstrip())
w("# Paterdomus 3411,3492 (wiki infobox) = square 53,54: skybox 163 / 13810. Squares using 163: %d; using 174 (Draynor"
  % sum(' skybox=163 ' in l for l in envs))
w("# Manor and Village): %d. Wiki row text: 'Sky that was formerly active when you are near Paterdomus. Later replaced by"
  % sum(' skybox=174 ' in l for l in envs))
w("# the same skybox active in or near Draynor Manor, but can still be accessed by default through customisation.' The")
w("# 950 cache still gives Paterdomus its own config 163 (a different model from 174, see section 7). Both recorded;")
w("# the row sends the cache's Paterdomus sky.")
w("")
w("######## 7. Skybox configs (index 2 archive 29): opcodes 1 (u16), 4 (u8), 5 (int, model id), 6 (u16), 0 end")
for l in open(P + r'\skycfg.txt'):
    i = l.split()[0]
    if i in ('53', '86', '87', '88', '89', '90', '91', '92', '93', '96', '97', '98', '104', '105', '106', '148', '163', '174'):
        w("   " + l.rstrip())
w("# Model ids follow release order: Arc chapter 2 skies 86-93 (0x1bc90-0x1bc97), Children of Mah 96/97/98")
w("# (0x1c571/0x1c572/0x1c574), Shattered Worlds 104 (0x1caba), Menaphos 105-110 (0x1d2a5..0x1d2c2).")
w("")
w("######## 8. Rows left unshown, and why")
w("# Dusk / Dawn ('found on Uncharted Isles'): the isles are generated; the wiki has no pins for them (Tormented soul,")
w("#   Treasure chest, Telescope, Tortle portal ... (Uncharted Isles): 0 rows). Arc-family configs 87 (sun fdffc2, fog")
w("#   b3aa81) and 89 (sun e8cbff, fog 40477a) occur in unidentified squares 14..32 x 105..119, whose only pins are")
w("#   Cyclosis, Sinkholes and Tarddiad/Arhat; which of them, if any, is dawn or dusk is not established.")
w("# Eclipse: Sliske's Endgame page - an eclipse 'appeared' on 17 December 2016 before the quest (a world event); no map")
w("#   square carries it.")
w("# DotD: no pins for Dimension of the Damned pages.")
w("# Filters 1-4, 6-13: no place or content identifies them (in the Arc the only other remaps are 19288, 26162,")
w("#   27693/27694/27696, 28654, 16904, 25686; none is a desaturating LUT for Aminishi's spirit realm).")
open(T + r'\wt\r7-uifix\reports\r7-uifix-skybox-filter-derivation.txt', 'w', newline='\n').write('\n'.join(out) + '\n')
print(len(out))
