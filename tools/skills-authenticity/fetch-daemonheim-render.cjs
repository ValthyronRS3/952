const fs=require('fs');const path=require('path');
const dest=path.resolve(__dirname,'../../protocol-analysis/skills-authenticity-validation-20260929/wiki');
(async()=>{for(const title of ['Easy Daemonheim achievements','Medium Daemonheim achievements','Hard Daemonheim achievements','Elite Daemonheim achievements']){
 const url='https://runescape.wiki/api.php?'+new URLSearchParams({action:'parse',page:title,prop:'text|revid',format:'json'});
 const r=await fetch(url,{headers:{'User-Agent':'950RevTest local authenticity audit'},signal:AbortSignal.timeout(45000)});const b=await r.json();if(!r.ok||!b.parse)throw Error(JSON.stringify(b));
 fs.writeFileSync(path.join(dest,title.replaceAll(' ','_')+'.html'),b.parse.text['*']);
 const tables=[...b.parse.text['*'].matchAll(/<tr[\s\S]*?<\/tr>/g)].map(m=>m[0].replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim());
 console.log(title+' revision'+b.parse.revid+'\n'+tables.join('\n'));
}})().catch(e=>{console.error(e.message);process.exitCode=1;});
