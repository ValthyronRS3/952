# 950 opcode -> 952 opcode from option-ordered structures in both clients (see report)
pairs = {}
def add(a, b, why):
    for x, y in zip(a, b): pairs[x] = (y, why)
add([18,122,89,100,81,126,49,66,31,59], [8,15,18,48,59,130,127,21,42,64], 'IF_BUTTON1-10 pointer table')
add([20,46,71,39,37,94,51,63,117,58], [49,86,117,71,11,116,51,61,102,97], 'player option blocks (2 sites)')
add([127,103,22,56,52,113], [125,83,26,92,70,29], 'ground item option block')
add([60,92,27,107,13,36], [119,57,33,56,46,115], 'npc option block')
add([34,48,24,41,73,79], [38,105,62,9,90,88], 'object option block')
add([19], [41], 'item-on-npc slot in option block')
add([90], [43], 'item-on-object slot in option block')
