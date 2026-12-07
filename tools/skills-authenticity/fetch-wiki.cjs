const fs = require('fs');
const path = require('path');
const output = path.resolve(__dirname, '../../protocol-analysis/skills-authenticity-validation-20260929/wiki');
fs.mkdirSync(output, {recursive: true});
async function read(title) {
  const url = 'https://runescape.wiki/api.php?' + new URLSearchParams({action:'parse', page:title, prop:'wikitext|revid', format:'json'});
  const response = await fetch(url, {headers:{'User-Agent':'950RevTest skilling authenticity audit (local development)'}, signal:AbortSignal.timeout(45000)});
  if (!response.ok) throw new Error(title + ': HTTP ' + response.status);
  const body = await response.json();
  if (!body.parse) throw new Error(title + ': ' + JSON.stringify(body.error));
  const filename = title.replace(/[^a-z0-9-]/gi, '_');
  fs.writeFileSync(path.join(output, filename + '.json'), JSON.stringify({source:'https://runescape.wiki/w/' + encodeURIComponent(title.replace(/ /g,'_')), fetchedAt:new Date().toISOString(), ...body}, null, 2));
  fs.writeFileSync(path.join(output, filename + '.wiki'), body.parse.wikitext['*']);
  console.log(title + ': revision ' + body.parse.revid + ', ' + body.parse.wikitext['*'].length + ' characters');
}
(async () => { for (const title of process.argv.slice(2)) await read(title); })().catch(error => { console.error(error.message); process.exitCode=1; });
