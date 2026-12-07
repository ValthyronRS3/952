// Dump league dbtable content to TSV/MD files. Read-only.
const L = require('./lib'), fs = require('fs'), path = require('path');
const OUT = __dirname;
const rows = {};
const byId = {};
for (const line of fs.readFileSync(path.join(OUT, 'dbrows-all.jsonl'), 'utf8').split('\n')) { const d = JSON.parse(line); (rows[d.table] = rows[d.table] || []).push(d); byId[d.id] = d; }
const col = (r, c, d) => (r && r.cols[c]) ? r.cols[c].values : d;
const one = (r, c, d) => { const v = col(r, c); return v ? v[0][0] : d; };

// ---- achievements (index 57; id = group*128 + file)
class AR extends L.R { vs() { if (this.u8() !== 0) throw new Error('vstr'); return this.str(); } sm() { return this.b[this.p] >= 128 ? this.u16() - 32768 : this.u8(); } }
function ach(id) {
  const b = L.file(57, id >> 7, id & 127); if (!b) return null;
  const r = new AR(b), a = { id };
  try {
    for (;;) {
      const op = r.u8();
      if (op === 0) return a;
      if (op === 1) a.name = r.vs();
      else if (op === 4) a.sprite = r.bigsmart();
      else if ([3, 6, 16, 26].includes(op)) a['op' + op] = r.u16();
      else if (op === 5) a.op5 = r.u8();
      else if ([17, 19, 27].includes(op)) a['op' + op] = true;
      else if ([18, 29, 31, 37, 38].includes(op)) a['op' + op] = r.u8();
      else if (op === 32) a.op32 = r.u24();
      else if (op === 28 || op === 30) { const n = r.u8(); a['op' + op] = []; for (let i = 0; i < n; i++) a['op' + op].push(op === 30 ? r.sm() : r.u8()); }
      else if ([11, 15, 20, 21].includes(op)) { const n = r.sm(); a['op' + op] = []; for (let i = 0; i < n; i++) a['op' + op].push(r.u24()); }
      else if (op === 8 || op === 12) { const n = r.sm(); a['op' + op] = []; for (let i = 0; i < n; i++) { const e = { mode: r.u8(), target: r.u8(), text: r.vs(), ids: [] }; const m = r.sm(); for (let k = 0; k < m; k++) e.ids.push(r.u16()); a['op' + op].push(e); } }
      else if ([9, 10, 13, 14, 33, 35].includes(op)) { const n = r.sm(); a['op' + op] = []; for (let i = 0; i < n; i++) { const e = { mode: r.u8(), target: r.bigsmart(), text: r.vs(), ids: [] }; const m = r.sm(); for (let k = 0; k < m; k++) e.ids.push((op === 33 || op === 35) ? r.u24() : r.u16()); a['op' + op].push(e); } }
      else if ([23, 25, 34, 36].includes(op)) { const n = r.sm(); a['op' + op] = []; for (let i = 0; i < n; i++) a['op' + op].push({ mode: r.u8(), id: (op === 34 || op === 36) ? r.u24() : r.u16(), width: r.u8(), text: r.vs(), bit: r.u8() }); }
      else if (op === 2) { const n = r.u8(); a.desc = []; for (let i = 0; i < n; i++) a.desc.push([r.u8(), r.vs()]); }
      else if (op === 7) a.reward = r.vs();
      else { a.unknownOp = op; return a; }
    }
  } catch (e) { a.err = e.message; return a; }
}

// ---- var helpers
function v209(x) {
  if (x === undefined || x === null) return '';
  if (x >>> 24 === 1) { const id = x & 0xffffff, d = L.varbitDef(id); return `varbit ${id}` + (d ? ` (${['varp', 'varn', 'varc', 'varworld'][d.domain] || 'dom' + d.domain} ${d.base} bits ${d.lo}-${d.hi})` : ''); }
  if (x >>> 24 === 0) return `varp ${x}`;
  return `var? ${x}`;
}

const LEAGUES = rows[326].map(r => ({ row: r.id, id: one(r, 0), name: one(r, 1) }));
const TIERS = { 1: 'Easy', 2: 'Medium', 3: 'Hard', 4: 'Elite', 5: 'Master' };
const POINTS = L.enumDef(9332).values;
const CAT2 = col(byId[19887], 0).map(x => x[0]); // league 2 category list (index 0 = All)
const CAT1 = col(byId[17050], 0).map(x => x[0]);
const LOC2 = {}; for (const [k, , n, pos] of col(byId[19889], 1)) LOC2[pos] = { key: k, name: n };
const LOC1 = {}; for (const [k, , n, pos] of col(byId[17055], 1)) LOC1[pos] = { key: k, name: n };
const LOC2REGION = L.enumDef(9278).values;
const REGION_ROW = L.enumDef(9321).values;
const regionName = id => { const r = byId[REGION_ROW[id]]; if (!r) return ''; const d = byId[one(r, 2)]; const t = one(d, 2, ''); const m = /^The (.+?) region/.exec(t); return m ? m[1] : '?'; };

// ---- tasks
const tasks = rows[334].slice().sort((a, b) => one(a, 0) - one(b, 0));
const th = ['taskId', 'dbrow', 'inL1Catalyst', 'inL2Equilibrium', 'tier', 'tierName', 'points', 'category', 'categoryNameL2(guess)', 'locality', 'localityNameL2', 'regionId(enum9278)', 'regionName', 'col8', 'achievementId', 'name', 'description', 'completionVar', 'achievementCriteria'];
const tl = [th.join('\t')];
const taskJson = [];
for (const t of tasks) {
  const a = ach(one(t, 3)) || {};
  const tier = one(t, 7), loc = one(t, 6), reg = LOC2REGION[loc];
  const crit = ['op9', 'op10', 'op13', 'op14', 'op33', 'op35', 'op23', 'op25', 'op34', 'op36', 'op8', 'op12'].filter(k => a[k]).map(k => k + ':' + a[k].map(e => (e.text ? e.text + ' ' : '') + (e.ids ? '[' + e.ids.join(',') + ']' : '') + (e.id !== undefined ? 'v' + e.id + ' bit' + e.bit + ' w' + e.width : '') + (e.target !== undefined ? ' x' + e.target : '')).join('; ')).join(' | ');
  const rec = { taskId: one(t, 0), dbrow: t.id, l1: one(t, 1, 0), l2: one(t, 2, 0), tier, points: POINTS[tier], category: one(t, 5), locality: loc, region: reg, col8: one(t, 8, 0), achievement: one(t, 3), name: a.name, description: a.desc ? a.desc.map(d => d[1]).join(' / ') : '', completionVarRaw: one(t, 4), completionVar: v209(one(t, 4)), criteria: crit };
  taskJson.push(rec);
  tl.push([rec.taskId, t.id, rec.l1, rec.l2, tier, TIERS[tier], rec.points, rec.category, CAT2[rec.category] || '', loc, (LOC2[loc] || {}).name || '', reg === undefined ? '' : reg, reg === undefined ? 'Global' : regionName(reg), rec.col8, rec.achievement, a.name || '', rec.description, rec.completionVar, crit].map(x => String(x).replace(/[\t\n]/g, ' ')).join('\t'));
}
fs.writeFileSync(path.join(OUT, 'tasks.tsv'), tl.join('\n'));
fs.writeFileSync(path.join(OUT, 'tasks.json'), JSON.stringify(taskJson, null, 1));

// ---- relics and blessings
function tierRows(listRow) { return col(byId[listRow], 0, []).map(x => byId[x[0]]); }
const rl = [['league', 'kind', 'tierIndex', 'tierRow', 'threshold', 'thresholdUnit', 'membersTier(col3)', 'xpMultiplier(col4)', 'col11', 'tierPassives(var=value: text)', 'tierExtraRewards', 'optionRow', 'optionName', 'path(col3: 1=Order/Saradomin 2=Balance/Guthix 3=Chaos/Zamorak)', 'col2', 'col4', 'item(col5)', 'counterVar(col9)', 'description', 'effects(var=value [primary]: text)', 'extraText(col13)'].join('\t')];
const PATH = { 1: 'Order', 2: 'Balance', 3: 'Chaos' };
for (const lg of rows[326]) {
  const lname = one(lg, 2);
  for (const [kind, c, unit] of [['relic', 9, 'league points (col28 var)'], ['blessing', 10, 'blessing tasks (col29 var)']]) {
    const list = one(lg, c); if (!list) continue;
    tierRows(list).forEach((tr, ti) => {
      const passives = col(tr, 5, []).map(([v, n, s]) => `${v209(v)}=${n}: ${s}`).join(' ; ');
      const extra = col(tr, 10, []).map(x => x[0]).join(' ; ');
      for (const [o] of col(tr, 1, [])) {
        const r = byId[o];
        const eff = col(r, 10, []).map(([v, n, p, s]) => `${v209(v)}=${n}${p ? ' [primary]' : ''}: ${s}`).join(' ; ');
        rl.push([lname, kind, ti + 1, tr.id, one(tr, 2), unit, one(tr, 3, 0), one(tr, 4, ''), one(tr, 11, ''), passives, extra, o, one(r, 0, ''), kind === 'blessing' ? (PATH[one(r, 3)] || one(r, 3)) : '', one(r, 2, 0), one(r, 4, 0), one(r, 5, ''), col(r, 9, []).map(([v, n]) => v209(v) + '+=' + n).join(';'), one(r, 1, ''), eff, col(r, 13, []).map(x => x[0]).join(' ; ')].map(x => String(x).replace(/[\t\n]/g, ' ')).join('\t'));
      }
    });
  }
}
fs.writeFileSync(path.join(OUT, 'relics-and-blessings.tsv'), rl.join('\n'));

// ---- regions
const rg = [['regionId', 'row382', 'name', 'membersOrFlag(col3)', 'localityEnum(col1)', 'localityPositions', 'localityNames', 'row383', 'mapComponent(col0)', 'overlayComponents(col1)', 'description(col2)', 'col3', 'col4', 'col5'].join('\t')];
for (const [id, rowId] of Object.entries(REGION_ROW)) {
  const r = byId[rowId], e = L.enumDef(one(r, 1)), d = byId[one(r, 2)];
  const pos = Object.values(e.values);
  const comp = x => `${x >>> 16}:${x & 0xffff}`;
  rg.push([id, rowId, regionName(id), one(r, 3, 0), one(r, 1), pos.join(','), pos.map(p => (LOC2[p] || {}).name || '?' + p).join('; '), d.id, col(d, 0, []).map(x => comp(x[0]) + ' spr ' + x.slice(1).join('/')).join(';'), col(d, 1, []).map(x => comp(x[0]) + ' spr ' + x.slice(1).join('/')).join(';'), one(d, 2, ''), one(d, 3, ''), one(d, 4, ''), one(d, 5, '')].map(x => String(x).replace(/[\t\n]/g, ' ')).join('\t'));
}
fs.writeFileSync(path.join(OUT, 'regions.tsv'), rg.join('\n'));

// ---- league rows
const md = ['# dbtable 326 (leagues) rows', ''];
for (const lg of rows[326]) {
  md.push(`## row ${lg.id}: league id ${one(lg, 0)} "${one(lg, 1)}"`);
  for (const [c, v] of Object.entries(lg.cols)) md.push(`- col ${c} (types ${v.types.join('/')}): ${JSON.stringify(v.values)}${v.types[0] === 209 ? '  -> ' + v.values.map(x => v209(x[0])).join(', ') : ''}`);
  md.push('');
}
fs.writeFileSync(path.join(OUT, 'leagues-table.md'), md.join('\n'));

// ---- summaries
const sum = {};
for (const t of taskJson) for (const lg of ['l1', 'l2']) if (t[lg]) { const k = `${lg} tier${t.tier}`; sum[k] = (sum[k] || 0) + 1; const k2 = `${lg} cat${t.category}`; sum[k2] = (sum[k2] || 0) + 1; }
console.log(JSON.stringify(sum));
console.log('tasks', taskJson.length, 'L1', taskJson.filter(t => t.l1).length, 'L2', taskJson.filter(t => t.l2).length, 'L2only', taskJson.filter(t => t.l2 && !t.l1).length, 'noName', taskJson.filter(t => !t.name).length);
const l2pts = taskJson.filter(t => t.l2).reduce((s, t) => s + (t.points || 0), 0); console.log('L2 total points', l2pts);
const vb = {}; for (const t of taskJson) { const m = /varp (\d+) bits/.exec(t.completionVar); if (m) vb[m[1]] = (vb[m[1]] || 0) + 1; } console.log('completion varps', JSON.stringify(vb));
